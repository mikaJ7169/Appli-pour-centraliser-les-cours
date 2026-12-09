package com.mistral.studentcompanion

import com.mistral.studentcompanion.Net
import com.mistral.studentcompanion.data.Backend
import com.mistral.studentcompanion.data.DriveBackend
import com.mistral.studentcompanion.data.DriveAuth
import com.mistral.studentcompanion.data.OAuthCodes
import com.mistral.studentcompanion.data.LocalFileBackend
import com.mistral.studentcompanion.data.Course
import com.mistral.studentcompanion.data.CourseDocument
import com.mistral.studentcompanion.data.Exam
import com.mistral.studentcompanion.data.OneOffEvent
import com.mistral.studentcompanion.data.Reminder
import com.mistral.studentcompanion.data.ScheduleSlot
import com.mistral.studentcompanion.data.WorkItem
import com.mistral.studentcompanion.data.WorkPeriod
import com.mistral.studentcompanion.data.WorkTask
import com.mistral.studentcompanion.data.taskFromMap
import com.mistral.studentcompanion.data.courseFromMap
import com.mistral.studentcompanion.data.documentFromMap
import com.mistral.studentcompanion.data.entityToMap
import com.mistral.studentcompanion.data.eventFromMap
import com.mistral.studentcompanion.data.examFromMap
import com.mistral.studentcompanion.data.ics.IcsParser
import com.mistral.studentcompanion.data.kindOf
import com.mistral.studentcompanion.data.periodFromMap
import com.mistral.studentcompanion.data.reminderFromMap
import com.mistral.studentcompanion.data.slotFromMap
import com.mistral.studentcompanion.data.workItemFromMap
import com.mistral.studentcompanion.notifications.ExamPlanner
import com.mistral.studentcompanion.platform.FileGateway
import com.mistral.studentcompanion.platform.Notifier
import com.mistral.studentcompanion.platform.Ocr
import com.mistral.studentcompanion.platform.BackupSaver
import com.mistral.studentcompanion.platform.OAuthBrowser
import com.mistral.studentcompanion.platform.OAuthListener
import com.mistral.studentcompanion.platform.FileSaver
import com.mistral.studentcompanion.platform.UrlOpener
import kotlinx.coroutines.CoroutineScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppViewModel(
    val settings: AppSettings,
    private val dataDir: File,
    private val notifier: Notifier,
    val files: FileGateway,
    private val ocr: Ocr,
    private val opener: UrlOpener,
    private val saver: FileSaver,
    val backupSaver: BackupSaver,
    private val oauthBrowser: OAuthBrowser,
    private val oauthListener: OAuthListener
) {

    var backend: Backend = createBackendFromSettings()
        private set

    val theme = MutableStateFlow(settings.get("theme") ?: "orange")

    private fun createBackendFromSettings(): Backend {
        val driveRefresh = settings.get("drive_refreshToken")
        val driveClientId = settings.get("drive_clientId")
        val driveSecret = settings.get("drive_clientSecret")
        if (driveRefresh != null && driveClientId != null && driveSecret != null) {
            runCatching { DriveBackend(driveClientId, driveSecret, settings) }.getOrNull()?.let { return it }
        }
        val projectId = settings.get("cloud_projectId")
        val apiKey = settings.get("cloud_apiKey")
        if (projectId != null && apiKey != null) {
            runCatching { RestFirebaseBackend(projectId, apiKey, settings.get("cloud_bucket")) }.getOrNull()?.let { return it }
        }
        return LocalFileBackend(File(dataDir, "data.json"))
    }

    private val _isCloud = MutableStateFlow(backend !is LocalFileBackend)
    val isCloud: StateFlow<Boolean> = _isCloud

    private val _isDrive = MutableStateFlow(backend is DriveBackend)
    val isDrive: StateFlow<Boolean> = _isDrive

    private val _driveStatus = MutableStateFlow<String?>(null)
    val driveStatus: StateFlow<String?> = _driveStatus

    fun connectCloud(projectId: String, apiKey: String, bucket: String?, onResult: (Boolean, String?) -> Unit) = scope.launch {
        val candidate = try {
            RestFirebaseBackend(projectId.trim(), apiKey.trim(), bucket?.trim()?.ifBlank { null })
        } catch (t: Throwable) {
            onResult(false, "Configuration invalide : ${t.message ?: t::class.simpleName}")
            return@launch
        }
        val test = candidate.testConnection()
        if (!test.ok) {
            val hint = when (test.statusCode) {
                401, 403 -> "Accès refusé (clé API invalide, ou Firestore verrouillé : passe les règles en mode test dans la console)"
                404 -> "Projet introuvable : vérifie l'ID du projet, et crée la base Firestore Database dans la console"
                else -> test.message ?: "Erreur inconnue"
            }
            onResult(false, "Firebase (${test.statusCode}) : $hint")
            return@launch
        }
        val localFile = File(dataDir, "data.json")
        val local = LocalFileBackend(localFile)
        val cloudEmpty = com.mistral.studentcompanion.data.Kind.values().all { kind ->
            candidate.list(kind).isEmpty()
        }
        if (cloudEmpty) {
            migrateAll(local, candidate, reuploadFiles = true)
        }
        localFile.delete()
        val mirror = LocalFileBackend(localFile)
        migrateAll(candidate, mirror, reuploadFiles = false)
        settings.set("cloud_projectId", projectId.trim())
        settings.set("cloud_apiKey", apiKey.trim())
        if (bucket.isNullOrBlank()) settings.set("cloud_bucket", null) else settings.set("cloud_bucket", bucket.trim())
        backend = candidate
        _isCloud.value = true
        refresh()
        onResult(true, null)
    }

    fun connectDrive(clientId: String, clientSecret: String, onResult: (Boolean, String?) -> Unit) = scope.launch {
        OAuthCodes.pending = null
        _driveStatus.value = "Ouverture de Google…"
        val redirectUri = oauthListener.start()
        oauthBrowser.open(DriveAuth.authorizeUrl(clientId.trim(), redirectUri))
        _driveStatus.value = "Autorisation en attente… choisis ton compte dans le navigateur"
        var code: String? = null
        val deadline = System.currentTimeMillis() + 180_000
        while (System.currentTimeMillis() < deadline) {
            code = OAuthCodes.pending
            if (code != null) break
            delay(500)
        }
        oauthListener.stop()
        if (code == null) {
            _driveStatus.value = null
            onResult(false, "Connexion Google annulée ou expirée (3 min).")
            return@launch
        }
        _driveStatus.value = "Échange du code d'autorisation…"
        val token = runCatching {
            DriveAuth.exchange(clientId.trim(), clientSecret.trim(), code, redirectUri)
        }.getOrNull()
        if (token == null) {
            _driveStatus.value = null
            val detail = com.mistral.studentcompanion.data.OAuthCodes.lastError
            onResult(false, "Google a refusé la connexion : " +
                (detail ?: "vérifie l'ID client et le secret."))
            return@launch
        }
        settings.set("drive_clientId", clientId.trim())
        settings.set("drive_clientSecret", clientSecret.trim())
        settings.set("drive_refreshToken", token.refreshToken)
        settings.set("drive_accessToken", token.accessToken)
        settings.set("drive_tokenExpiry", (System.currentTimeMillis() + token.expiresInSeconds * 1000).toString())
        _driveStatus.value = "Accès à ton Drive…"
        val drive = runCatching {
            val d = DriveBackend(clientId.trim(), clientSecret.trim(), settings)
            if (!d.test()) null else d
        }.getOrNull()
        if (drive == null) {
            settings.set("drive_refreshToken", null)
            _driveStatus.value = null
            onResult(false, "Dossier ALTEGO inaccessible sur ton Drive — réessaie.")
            return@launch
        }
        val previous = backend
        _driveStatus.value = "Migration de tes données vers le Drive…"
        runCatching { migrateAll(previous, drive, reuploadFiles = previous is LocalFileBackend) }
        _driveStatus.value = null
        settings.set("cloud_projectId", null)
        settings.set("cloud_apiKey", null)
        settings.set("cloud_bucket", null)
        backend = drive
        _isCloud.value = true
        _isDrive.value = true
        refresh()
        onResult(true, null)
    }

    /**
     * Plan B de connexion Google Drive : si le navigateur n'arrive pas à joindre
     * la page de retour, l'utilisateur copie l'adresse de la page bloquée
     * (elle contient le code d'autorisation) et la colle dans l'appli.
     */
    fun provideDriveCode(link: String): Boolean {
        val code = Regex("code=([^&\\s]+)").find(link)?.groupValues?.get(1)
            ?: return false
        val decoded = java.net.URLDecoder.decode(code, Charsets.UTF_8)
        if (decoded.isBlank()) return false
        com.mistral.studentcompanion.data.OAuthCodes.pending = decoded
        return true
    }

    fun disconnectCloud() {
        scope.launch {
            settings.set("cloud_projectId", null)
            settings.set("cloud_apiKey", null)
            settings.set("cloud_bucket", null)
            settings.set("drive_clientId", null)
            settings.set("drive_clientSecret", null)
            settings.set("drive_refreshToken", null)
            settings.set("drive_accessToken", null)
            settings.set("drive_tokenExpiry", null)
            val localFile = File(dataDir, "data.json")
            localFile.delete()
            val fresh = LocalFileBackend(localFile)
            migrateAll(backend, fresh, reuploadFiles = false)
            backend = fresh
            _isCloud.value = false
            refresh()
        }
    }

    private suspend fun migrateAll(from: Backend, to: Backend, reuploadFiles: Boolean) {
        val existing = com.mistral.studentcompanion.data.Kind.values().associate { kind ->
            kind to to.list(kind).mapNotNull { it["id"] as? Long }.toMutableSet()
        }
        for (kind in com.mistral.studentcompanion.data.Kind.values()) {
            for (item in from.list(kind)) {
                val id = item["id"] as? Long ?: continue
                if (id in existing[kind]!!) continue
                var data = item
                for (key in listOf("fileUrl", "coverUrl")) {
                    val url = item[key] as? String
                    if (reuploadFiles && !url.isNullOrBlank() && url.startsWith("file:")) {
                        val bytes = runCatching { File(java.net.URI(url)).readBytes() }.getOrNull()
                        if (bytes != null) {
                            val ext = url.substringBefore('?').substringAfterLast('.', "bin")
                            val newUrl = runCatching {
                                to.uploadFile("migrate_${kind.name.lowercase()}_${id}.$ext", bytes)
                            }.getOrDefault("")
                            if (newUrl.isNotBlank()) {
                                data = data.toMutableMap().also { it[key] = newUrl }
                            }
                        }
                    }
                }
                to.put(kind, id, data)
                existing[kind]!!.add(id)
            }
        }
    }

    private fun mediaDirForBackup(): File? =
        (backend as? LocalFileBackend)?.mediaDir

    fun createBackup(onReady: (ByteArray?) -> Unit) = scope.launch {
        onReady(runCatching {
            com.mistral.studentcompanion.data.BackupCodec.create(backend, mediaDirForBackup())
        }.getOrNull())
    }

    fun restoreBackup(bytes: ByteArray?, onDone: (Int?) -> Unit) = scope.launch {
        if (bytes == null) {
            onDone(null)
            return@launch
        }
        val restored = runCatching {
            com.mistral.studentcompanion.data.BackupCodec.restore(backend, bytes, mediaDirForBackup())
        }.getOrNull()
        refresh()
        onDone(restored)
    }

    fun setTheme(name: String) {
        theme.value = name
        settings.set("theme", name)
    }

    private val _crashLog = MutableStateFlow<String?>(null)
    val crashLog: StateFlow<String?> = _crashLog

    fun loadCrashLog() {
        _crashLog.value = runCatching {
            val file = File(dataDir, "crash.txt")
            if (file.exists()) file.readText() else null
        }.getOrNull()
    }

    fun clearCrashLog() {
        runCatching { File(dataDir, "crash.txt").delete() }
        _crashLog.value = null
    }

    fun openFile(url: String) {
        if (url.isNotBlank()) opener.open(url)
    }

    private fun fetchBytes(url: String): ByteArray = if (url.startsWith("file:")) {
        File(java.net.URI(url)).readBytes()
    } else {
        val request = okhttp3.Request.Builder().url(url).build()
        Net.client.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) error("Téléchargement impossible (HTTP ${response.code})")
            bytes
        }
    }

    fun downloadFile(url: String, fileName: String) = scope.launch {
        if (url.isBlank()) return@launch
        runCatching {
            saver.save(fetchBytes(url), fileName.ifBlank { "fichier" })
        }
    }
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            kotlinx.coroutines.CoroutineExceptionHandler { _, e -> e.printStackTrace() }
    )

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses

    private val _documents = MutableStateFlow<List<CourseDocument>>(emptyList())
    val documents: StateFlow<List<CourseDocument>> = _documents

    private val _schedule = MutableStateFlow<List<ScheduleSlot>>(emptyList())
    val schedule: StateFlow<List<ScheduleSlot>> = _schedule

    private val _oneOffEvents = MutableStateFlow<List<OneOffEvent>>(emptyList())
    val oneOffEvents: StateFlow<List<OneOffEvent>> = _oneOffEvents

    private val _exams = MutableStateFlow<List<Exam>>(emptyList())
    val exams: StateFlow<List<Exam>> = _exams

    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())
    val reminders: StateFlow<List<Reminder>> = _reminders

    private val _workPeriods = MutableStateFlow<List<WorkPeriod>>(emptyList())
    val workPeriods: StateFlow<List<WorkPeriod>> = _workPeriods

    private val _workItems = MutableStateFlow<List<WorkItem>>(emptyList())
    val workItems: StateFlow<List<WorkItem>> = _workItems

    private val _workTasks = MutableStateFlow<List<WorkTask>>(emptyList())
    val workTasks: StateFlow<List<WorkTask>> = _workTasks

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning


    init {
        refresh()
        maybeImportDefaultEdt()
    }

    /**
     * Au premier lancement (ou sur un nouvel appareil sans EDT), importe
     * automatiquement l'EDT de base embarqué. Si un EDT existe déjà (local ou
     * Drive), rien ne change — l'utilisateur reste maître de ses données et peut
     * remplacer l'EDT via Vider tout l'EDT puis Importer un fichier .ics à jour.
     */
    private fun maybeImportDefaultEdt() = scope.launch {
        if (settings.get("defaultEdtImported") == "done") return@launch
        delay(2000)
        if (_schedule.value.isNotEmpty() || _oneOffEvents.value.isNotEmpty()) {
            settings.set("defaultEdtImported", "done")
            return@launch
        }
        runCatching {
            importIcs(
                com.mistral.studentcompanion.data.ics.DefaultEdt.content.encodeToByteArray()
            ) { _, _, _, _ -> }
        }
        settings.set("defaultEdtImported", "done")
    }

    fun documentsFor(courseId: Long) = _documents
    fun workItemsFor(periodId: Long) = _workItems

    fun refresh() = scope.launch {
        // distinctBy : des identifiants dupliqués dans le stockage (données héritées)
        // font planter les listes Compose (clé déjà utilisée) au défilement ou à la suppression.
        _courses.value = backend.list(com.mistral.studentcompanion.data.Kind.COURSE)
            .map { courseFromMap(it) }.distinctBy { it.id }
        _documents.value = backend.list(com.mistral.studentcompanion.data.Kind.DOCUMENT)
            .map { documentFromMap(it) }.distinctBy { it.id }
        _schedule.value = backend.list(com.mistral.studentcompanion.data.Kind.SLOT)
            .map { slotFromMap(it) }.distinctBy { it.id }
        _oneOffEvents.value = backend.list(com.mistral.studentcompanion.data.Kind.EVENT)
            .map { eventFromMap(it) }.distinctBy { it.id }
        _exams.value = backend.list(com.mistral.studentcompanion.data.Kind.EXAM)
            .map { examFromMap(it) }.distinctBy { it.id }
        _reminders.value = backend.list(com.mistral.studentcompanion.data.Kind.REMINDER)
            .map { reminderFromMap(it) }.distinctBy { it.id }
        _workPeriods.value = backend.list(com.mistral.studentcompanion.data.Kind.WORK_PERIOD)
            .map { periodFromMap(it) }.distinctBy { it.id }
        _workItems.value = backend.list(com.mistral.studentcompanion.data.Kind.WORK_ITEM)
            .map { workItemFromMap(it) }.distinctBy { it.id }
        _workTasks.value = backend.list(com.mistral.studentcompanion.data.Kind.WORK_TASK)
            .map { taskFromMap(it) }.distinctBy { it.id }
        notifier.rescheduleAll(_reminders.value.filter { it.timestamp > System.currentTimeMillis() })
    }

    private suspend fun put(entity: Any): Any {
        val kind = kindOf(entity)!!
        val id = if (entityToMap(entity)["id"] as? Long == 0L) backend.nextId() else entityToMap(entity)["id"] as Long
        val map = entityToMap(entity).toMutableMap()
        fun withId(v: Any): Any {
            return when (v) {
                is Course -> v.copy(id = id)
                is CourseDocument -> v.copy(id = id)
                is ScheduleSlot -> v.copy(id = id)
                is OneOffEvent -> v.copy(id = id)
                is Exam -> v.copy(id = id)
                is Reminder -> v.copy(id = id)
                is WorkPeriod -> v.copy(id = id)
                is WorkItem -> v.copy(id = id)
                is WorkTask -> v.copy(id = id)
                else -> v
            }
        }
        map["id"] = id
        backend.put(kind, id, map)
        return withId(entity)
    }

    private suspend fun remove(entity: Any) {
        val kind = kindOf(entity)!!
        backend.delete(kind, entityToMap(entity)["id"] as Long)
    }

    fun addCourse(course: Course) = scope.launch {
        val saved = put(course) as Course
        _courses.value = listOf(saved) + _courses.value
    }

    fun renameCourse(course: Course, newName: String) = scope.launch {
        val updated = course.copy(name = newName)
        put(updated)
        _courses.value = _courses.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteCourse(course: Course) = scope.launch {
        runCatching { remove(course) }
        runCatching {
            _documents.value.filter { it.courseId == course.id }.forEach { remove(it) }
            _schedule.value.filter { it.courseId == course.id }.forEach { remove(it) }
        }
        _courses.value = _courses.value.filter { it.id != course.id }
        _documents.value = _documents.value.filter { it.courseId != course.id }
        _schedule.value = _schedule.value.filter { it.courseId != course.id }
    }

    fun scanCourse(course: Course, folder: String, bytes: ByteArray?) = scope.launch {
        if (bytes == null) return@launch
        _scanning.value = true
        try {
            val text = runCatching { ocr.recognize(bytes) }.getOrDefault("")
            val url = uploadFileOrReport("scan_${System.currentTimeMillis()}.jpg", bytes)
            if (url.isBlank()) return@launch
            put(
                CourseDocument(
                    courseId = course.id,
                    kind = "doc",
                    folder = folder,
                    title = "Scan ${formatNowShort()}",
                    fileUrl = url,
                    ocrText = text
                )
            )
            refresh()
        } finally {
            _scanning.value = false
        }
    }

    fun attachCourseMedia(course: Course, folder: String, bytes: ByteArray?, isVideo: Boolean) = scope.launch {
        if (bytes == null) return@launch
        val kind = if (isVideo) "video" else "photo"
        val url = uploadFileOrReport("course_${System.currentTimeMillis()}.${if (isVideo) "mp4" else "jpg"}", bytes)
        if (url.isBlank()) return@launch
        val saved = put(
            CourseDocument(
                courseId = course.id,
                kind = kind,
                folder = folder,
                title = if (isVideo) "Vidéo" else "Photo",
                fileUrl = url
            )
        ) as CourseDocument
        _documents.value = listOf(saved) + _documents.value
    }

    fun attachCourseFile(course: Course, folder: String, bytes: ByteArray?, fileName: String?) = scope.launch {
        if (bytes == null) return@launch
        val ext = fileName?.substringAfterLast('.', "bin") ?: "bin"
        val url = uploadFileOrReport("course_${System.currentTimeMillis()}.$ext", bytes)
        if (url.isBlank()) return@launch
        val saved = put(
            CourseDocument(
                courseId = course.id,
                kind = "file",
                folder = folder,
                title = fileName ?: "Fichier",
                fileUrl = url
            )
        ) as CourseDocument
        _documents.value = listOf(saved) + _documents.value
    }

    fun addCourseItem(
        course: Course,
        kind: String,
        folder: String,
        title: String,
        url: String,
        text: String = ""
    ) = scope.launch {
        val saved = put(
            CourseDocument(
                courseId = course.id,
                kind = kind,
                folder = folder,
                title = title,
                fileUrl = url,
                ocrText = text
            )
        ) as CourseDocument
        _documents.value = listOf(saved) + _documents.value
    }

    fun moveCourseDocument(document: CourseDocument, folder: String) = scope.launch {
        val updated = document.copy(folder = folder)
        put(updated)
        _documents.value = _documents.value.map { if (it.id == updated.id) updated else it }
    }

    fun copyCourseDocument(document: CourseDocument, folder: String) = scope.launch {
        val saved = put(document.copy(id = 0, folder = folder)) as CourseDocument
        _documents.value = listOf(saved) + _documents.value
    }

    fun renameCourseDocument(document: CourseDocument, newTitle: String) = scope.launch {
        val updated = document.copy(title = newTitle)
        put(updated)
        _documents.value = _documents.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteCourseDocument(document: CourseDocument) = scope.launch {
        remove(document)
        _documents.value = _documents.value.filter { it.id != document.id }
    }

    fun mergeCourseFolder(courseId: Long, folder: String) = scope.launch {
        val docs = _documents.value.filter { it.courseId == courseId && it.folder == folder }
        for (doc in docs) {
            put(doc.copy(folder = "Général"))
        }
        refresh()
    }

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError

    private suspend fun uploadFileOrReport(name: String, bytes: ByteArray): String {
        val url = runCatching { backend.uploadFile(name, bytes) }.getOrDefault("")
        _uploadError.value = if (url.isBlank()) {
            "Échec d'envoi du fichier au cloud. Vérifie que Storage est activé dans la console Firebase " +
                "(menu Storage > Commencer) et que le nom du bucket est correct dans Réglages > Cloud."
        } else {
            null
        }
        return url
    }

    private val _clearing = MutableStateFlow(false)
    val clearing: StateFlow<Boolean> = _clearing

    private val _edtProgress = MutableStateFlow<Float?>(null)
    val edtProgress: StateFlow<Float?> = _edtProgress

    fun attachCourseFiles(course: Course, folder: String, files: List<Pair<ByteArray, String>>) = scope.launch {
        if (files.isEmpty()) return@launch
        var ok = 0
        val docs = mutableListOf<CourseDocument>()
        for ((bytes, fileName) in files) {
            val ext = fileName.substringAfterLast('.', "bin")
            val url = uploadFileOrReport("course_${System.currentTimeMillis()}.$ext", bytes)
            if (url.isBlank()) continue
            docs.add(
                CourseDocument(
                    courseId = course.id,
                    kind = "file",
                    folder = folder,
                    title = fileName,
                    fileUrl = url
                )
            )
            ok++
        }
        if (docs.isNotEmpty()) runCatching { backend.putBatch(com.mistral.studentcompanion.data.Kind.DOCUMENT, docs.map { com.mistral.studentcompanion.data.entityToMap(it) }) }
        refresh()
        _uploadError.value = if (ok == files.size) null
        else "${files.size - ok} fichier(s) sur ${files.size} n'ont pas pu être importés."
    }

    fun attachWorkFiles(period: WorkPeriod, folder: String, files: List<Pair<ByteArray, String>>) = scope.launch {
        if (files.isEmpty()) return@launch
        var ok = 0
        val items = mutableListOf<WorkItem>()
        for ((bytes, fileName) in files) {
            val ext = fileName.substringAfterLast('.', "bin")
            val url = uploadFileOrReport("work_${System.currentTimeMillis()}.$ext", bytes)
            if (url.isBlank()) continue
            items.add(
                WorkItem(
                    periodId = period.id,
                    kind = "file",
                    folder = folder,
                    title = fileName,
                    fileUrl = url
                )
            )
            ok++
        }
        if (items.isNotEmpty()) runCatching { backend.putBatch(com.mistral.studentcompanion.data.Kind.WORK_ITEM, items.map { com.mistral.studentcompanion.data.entityToMap(it) }) }
        refresh()
        _uploadError.value = if (ok == files.size) null
        else "${files.size - ok} fichier(s) sur ${files.size} n'ont pas pu être importés."
    }

    fun clearImportedSchedule(onDone: () -> Unit = {}) = scope.launch {
        if (!_clearing.compareAndSet(expect = false, update = true)) {
            onDone()
            return@launch
        }
        _edtProgress.value = 0f
        try {
            val kinds = listOf(
                com.mistral.studentcompanion.data.Kind.SLOT,
                com.mistral.studentcompanion.data.Kind.EXAM,
                com.mistral.studentcompanion.data.Kind.EVENT
            )
            var total = 0
            val initial = kinds.associateWith { kind ->
                val items = runCatching { backend.list(kind) }.getOrDefault(emptyList())
                total += items.size
                items
            }
            var done = 0
            for (kind in kinds) {
                var rounds = 0
                while (rounds < 6) {
                    val items = if (rounds == 0) initial.getValue(kind)
                    else runCatching { backend.list(kind) }.getOrDefault(emptyList())
                    if (items.isEmpty()) break
                    val ids = items.mapNotNull { it["id"] as? Long }
                    val ok = runCatching { backend.deleteBatch(kind, ids) }.getOrDefault(false)
                    if (!ok) ids.forEach { runCatching { backend.delete(kind, it) } }
                    done += ids.size
                    if (total > 0) _edtProgress.value = (done.toFloat() / total).coerceAtMost(1f)
                    rounds++
                }
            }
            var rounds = 0
            while (rounds < 6) {
                val reminders = runCatching {
                    backend.list(com.mistral.studentcompanion.data.Kind.REMINDER)
                }.getOrDefault(emptyList())
                val targets = reminders.filter { item ->
                    val examId = item["examId"] as? Long
                    val title = item["title"] as? String ?: ""
                    examId != null || isImportedReminderTitle(title)
                }
                if (targets.isEmpty()) break
                val ids = targets.mapNotNull { it["id"] as? Long }
                val ok = runCatching {
                    backend.deleteBatch(com.mistral.studentcompanion.data.Kind.REMINDER, ids)
                }.getOrDefault(false)
                if (!ok) ids.forEach { runCatching { backend.delete(com.mistral.studentcompanion.data.Kind.REMINDER, it) } }
                done += ids.size
                if (total > 0) _edtProgress.value = (done.toFloat() / total).coerceAtMost(1f)
                rounds++
            }
            _reminders.value.filter { it.examId != null || isImportedReminderTitle(it.title) }
                .forEach { notifier.cancel(it) }
            // Permet à l'EDT de base de se réimporter automatiquement au prochain lancement.
            settings.set("defaultEdtImported", null)
            refresh()
        } finally {
            _clearing.value = false
            _edtProgress.value = null
        }
        onDone()
    }

    private fun isImportedReminderTitle(title: String): Boolean =
        title.startsWith("RDV :", ignoreCase = true) ||
            title.startsWith("Visio :", ignoreCase = true)

    fun importIcs(bytes: ByteArray?, onDone: (slots: Int, events: Int, exams: Int, rdvs: Int) -> Unit) = scope.launch {
        if (bytes == null) {
            _importError.value = "Impossible de lire le fichier. Réessaie depuis l'écran Emploi du temps."
            return@launch
        }
        _edtProgress.value = 0f
        try {
        val result = IcsParser.parse(String(bytes))
        val importTotal = (result.weeklySlots.size + result.oneOffEvents.size).coerceAtLeast(1)
        var importDone = 0
        var writeFailures = 0
        fun bumpImport() {
            importDone++
            _edtProgress.value = (importDone.toFloat() / importTotal).coerceAtMost(1f)
        }
        // Carte des codes Rx.xx -> nom complet de matière déduit du fichier :
        // corrige et fusionne les anciennes matières nommées seulement "R3.01" etc.
        val allNames = result.weeklySlots.map { it.courseName } + result.oneOffEvents.map { it.title }
        val rCodeMap = mutableMapOf<String, String>()
        for (rawName in allNames) {
            val toks = rawName.split(Regex("[\\s/:]+")).filter { it.isNotBlank() }
            val rTok = toks.firstOrNull { Regex("^R\\d", RegexOption.IGNORE_CASE).matches(it) }?.uppercase()
                ?: continue
            val key = shortCourseName(cleanCourseName(rawName)).ifBlank { rawName }
            if (key.isNotBlank() && key != rTok) rCodeMap.putIfAbsent(rTok, key)
        }
        for (course in _courses.value.toList()) {
            val newName = rCodeMap[course.name.uppercase()] ?: continue
            val target = _courses.value.firstOrNull {
                it.id != course.id && it.name.equals(newName, ignoreCase = true)
            }
            if (target != null) {
                _documents.value.filter { it.courseId == course.id }.forEach { d ->
                    val nd = d.copy(courseId = target.id)
                    runCatching { put(nd) }
                    _documents.value = _documents.value - d + nd
                }
                _schedule.value.filter { it.courseId == course.id }.forEach { sl ->
                    val ns = sl.copy(courseId = target.id)
                    runCatching { put(ns) }
                    _schedule.value = _schedule.value - sl + ns
                }
                runCatching { remove(course) }
                _courses.value = _courses.value - course
            } else {
                renameCourse(course, newName)
            }
        }
        // Rattrapage : nettoie les titres d'évaluations hérités contenant un code Rx.xx
        _exams.value.filter { ex ->
            ex.title.split(Regex("[\\s/:]+")).any { Regex("^R\\d", RegexOption.IGNORE_CASE).matches(it) }
        }.forEach { ex ->
            val cleaned = cleanCourseName(ex.title)
            if (cleaned.isNotBlank() && cleaned != ex.title) {
                val updated = ex.copy(title = cleaned)
                runCatching { put(updated) }
                _exams.value = _exams.value - ex + updated
            }
        }
        val byName = _courses.value.associate {
            shortCourseName(cleanCourseName(it.name)) to it.id
        }.toMutableMap()
        var examCount = 0
        // Import 100 % par lots : on prépare tout en mémoire, puis on écrit chaque
        // collection en une seule requête (rapide même sur Google Drive).
        val newCourses = mutableListOf<Course>()
        fun courseIdFor(name: String): Long {
            val toks = name.split(Regex("[\\s/:]+"))
            val rTok = toks.firstOrNull { Regex("^R\\d", RegexOption.IGNORE_CASE).matches(it) }?.uppercase()
            var key = shortCourseName(cleanCourseName(name)).ifBlank { name }
            if (rTok != null && rCodeMap[rTok] != null) key = rCodeMap[rTok]!!
            return byName.getOrPut(key) {
                val id = runCatching { backend.nextId() }.getOrDefault(System.currentTimeMillis() + newCourses.size)
                val course = Course(id = id, name = key)
                newCourses.add(course)
                id
            }
        }
        fun nextIdSafe(offset: Int): Long =
            runCatching { backend.nextId() }.getOrDefault(System.currentTimeMillis() + offset)
        var slotCount = 0
        val slotEntities = mutableListOf<ScheduleSlot>()
        val examEntities = mutableListOf<Exam>()
        val reminderEntities = mutableListOf<Reminder>()
        val eventEntities = mutableListOf<OneOffEvent>()
        for (slot in result.weeklySlots) {
            val courseId = courseIdFor(slot.courseName)
            val slotId = nextIdSafe(slotEntities.size)
            slotEntities.add(
                ScheduleSlot(
                    id = slotId,
                    courseId = courseId,
                    dayOfWeek = slot.dayOfWeek,
                    startMinutes = slot.startMinutes,
                    endMinutes = slot.endMinutes,
                    room = slot.room
                )
            )
            bumpImport()
            slotCount++
            val detected = detectKeywords(slot.courseName)
            if (detected.isExam && slot.firstStart > System.currentTimeMillis()) {
                val courseName = detected.cleaned.ifBlank { "Évaluations" }
                val examCourseId = courseIdFor(courseName)
                val exam = Exam(
                    id = nextIdSafe(examEntities.size),
                    courseId = examCourseId,
                    title = cleanCourseName(slot.courseName),
                    timestamp = slot.firstStart,
                    room = slot.room,
                    endTimestamp = slot.firstStart + (slot.endMinutes - slot.startMinutes) * 60000L
                )
                examEntities.add(exam)
                ExamPlanner.revisionRemindersFor(exam, courseName).forEach { base ->
                    reminderEntities.add(base.copy(id = nextIdSafe(reminderEntities.size + 1000)))
                }
                examCount++
            }
        }
        var rdvCount = 0
        for (event in result.oneOffEvents) {
            val detected = detectKeywords(event.title)
            when {
                detected.isExam -> {
                    val courseName = detected.cleaned.ifBlank { "Évaluations" }
                    val courseId = courseIdFor(courseName)
                    val exam = Exam(
                        id = nextIdSafe(examEntities.size + 500),
                        courseId = courseId,
                        title = cleanCourseName(event.title),
                        timestamp = event.timestamp,
                        room = event.room,
                        endTimestamp = event.endTimestamp
                    )
                    examEntities.add(exam)
                    ExamPlanner.revisionRemindersFor(exam, courseName).forEach { base ->
                        reminderEntities.add(base.copy(id = nextIdSafe(reminderEntities.size + 2000)))
                    }
                    bumpImport()
                    examCount++
                }
                detected.isRdv -> {
                    eventEntities.add(event.copy(id = nextIdSafe(eventEntities.size + 100)))
                    bumpImport()
                    reminderEntities.add(
                        Reminder(
                            id = nextIdSafe(reminderEntities.size + 3000),
                            title = "RDV : ${detected.cleaned.ifBlank { event.title }}",
                            message = "Rendez-vous le ${formatTimestamp(event.timestamp)}" +
                                if (event.room.isNotBlank()) " (${event.room})" else "",
                            timestamp = (event.timestamp - 60 * 60 * 1000L).coerceAtLeast(System.currentTimeMillis() + 60000L)
                        )
                    )
                    bumpImport()
                    rdvCount++
                }
                detected.isVisio -> {
                    eventEntities.add(event.copy(id = nextIdSafe(eventEntities.size + 200)))
                    bumpImport()
                    reminderEntities.add(
                        Reminder(
                            id = nextIdSafe(reminderEntities.size + 4000),
                            title = "Visio : ${detected.cleaned.ifBlank { event.title }}",
                            message = "Visioconférence à ${formatTimestamp(event.timestamp)}" +
                                if (event.room.isNotBlank()) " (${event.room})" else "",
                            timestamp = (event.timestamp - 10 * 60 * 1000L).coerceAtLeast(System.currentTimeMillis() + 60000L)
                        )
                    )
                }
                else -> {
                    eventEntities.add(event.copy(id = nextIdSafe(eventEntities.size + 300)))
                    bumpImport()
                }
            }
        }
        val kindsToBatch = listOf(
            com.mistral.studentcompanion.data.Kind.COURSE to newCourses,
            com.mistral.studentcompanion.data.Kind.SLOT to slotEntities,
            com.mistral.studentcompanion.data.Kind.EXAM to examEntities,
            com.mistral.studentcompanion.data.Kind.EVENT to eventEntities,
            com.mistral.studentcompanion.data.Kind.REMINDER to reminderEntities
        )
        for ((kind, entities) in kindsToBatch) {
            if (entities.isEmpty()) continue
            val ok = runCatching {
                backend.putBatch(kind, entities.map { com.mistral.studentcompanion.data.entityToMap(it) })
            }.getOrDefault(false)
            if (!ok) writeFailures += entities.size
        }
        if (newCourses.isNotEmpty()) {
            _courses.value = newCourses + _courses.value
        }
        reminderEntities.forEach { notifier.schedule(it) }
        _edtProgress.value = null
        refresh()
        val total = result.weeklySlots.size + result.oneOffEvents.size
        if (total == 0) {
            _importError.value = "Aucun événement trouvé dans ce fichier — vérifie que c'est un export .ics (iCalendar)."
        } else {
            _importError.value = null
        }
        if (result.droppedEvents > 0) {
            _importError.value = "${result.droppedEvents} événement(s) du fichier n'ont pas pu être lus."
        }
        if (writeFailures > 0) {
            _importError.value = (if (_importError.value != null) _importError.value + " " else "") +
                "$writeFailures écriture(s) ont échoué (réseau) — vérifie ta connexion puis relance l'import."
        }
        onDone(slotCount, result.oneOffEvents.size - examCount - rdvCount, examCount, rdvCount)
        } catch (e: Exception) {
            _importError.value = "Erreur d'import : " + (e.message ?: e::class.simpleName)
            e.printStackTrace()
        } finally {
            _edtProgress.value = null
        }
    }

    data class Detected(val isExam: Boolean, val isRdv: Boolean, val isVisio: Boolean, val cleaned: String)

    private fun detectKeywords(title: String): Detected {
        val norm = java.text.Normalizer.normalize(title, java.text.Normalizer.Form.NFD)
            .replace("\\p{M}+".toRegex(), "")
            .lowercase()
        val tokens = norm.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }.toMutableSet()
        val examTokens = setOf("ie", "ds", "cc", "partiel", "examen", "controle", "interrogation", "interro", "evaluation", "eval", "qcm", "devoir")
        fun isNumberedKeyword(t: String, prefix: String): Boolean {
            if (!t.startsWith(prefix)) return false
            val rest = t.removePrefix(prefix)
            return rest.isNotEmpty() && rest.all { ch -> ch.isDigit() }
        }
        val isExam = tokens.any { it in examTokens } ||
            tokens.any { isNumberedKeyword(it, "ie") || isNumberedKeyword(it, "ds") || isNumberedKeyword(it, "cc") } ||
            norm.contains("devoir surveille") || norm.contains("controle continu")
        val isRdv = "rdv" in tokens || norm.replace("[^a-z ]".toRegex(), " ").contains("rendez vous") || norm.contains("rendezvous")
        val cleaned = title.split(Regex("\\bIE\\b", RegexOption.IGNORE_CASE)).joinToString(" ")
            .replace(Regex("[-–:;,]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val isVisio = listOf("visio", "teams", "zoom", "meet", "discord", "bbb").any { it in tokens } ||
            norm.contains("visioconference")
        return Detected(isExam, isRdv, isVisio, cleaned)
    }

    fun deleteEvent(event: OneOffEvent) = scope.launch {
        remove(event)
        _oneOffEvents.value = _oneOffEvents.value.filter { it.id != event.id }
    }

    fun addScheduleSlot(slot: ScheduleSlot) = scope.launch {
        put(slot)
        refresh()
    }

    fun deleteScheduleSlot(slot: ScheduleSlot) = scope.launch {
        remove(slot)
        refresh()
    }

    fun addExam(exam: Exam, courseName: String) = scope.launch {
        val saved = put(exam) as Exam
        _exams.value = (_exams.value + saved).sortedBy { it.timestamp }
        ExamPlanner.revisionRemindersFor(saved, courseName).forEach { addReminderInternal(it) }
    }

    fun updateExam(updated: Exam) = scope.launch {
        remove(updated)
        put(updated)
        _exams.value = _exams.value.filter { it.id != updated.id } + updated
        _exams.value = _exams.value.sortedBy { it.timestamp }
        _reminders.value.filter { it.examId == updated.id }.forEach { notifier.cancel(it) }
        _reminders.value = _reminders.value.filter { it.examId != updated.id }
        ExamPlanner.revisionRemindersFor(
            updated,
            _courses.value.firstOrNull { it.id == updated.courseId }?.name ?: ""
        ).forEach { addReminderInternal(it) }
    }

    fun deleteExam(exam: Exam) = scope.launch {
        runCatching { remove(exam) }
        _reminders.value.filter { it.examId == exam.id }.forEach {
            runCatching { remove(it) }
            notifier.cancel(it)
        }
        _exams.value = _exams.value.filter { it.id != exam.id }
        _reminders.value = _reminders.value.filter { it.examId != exam.id }
    }

    fun addReminder(reminder: Reminder) = scope.launch {
        addReminderInternal(reminder)
    }

    fun updateReminder(updated: Reminder) = scope.launch {
        remove(updated)
        notifier.cancel(updated)
        addReminderInternal(updated)
    }

    private suspend fun addReminderInternal(reminder: Reminder) {
        val saved = put(reminder) as Reminder
        _reminders.value = (_reminders.value + saved).sortedBy { it.timestamp }
        notifier.schedule(saved)
    }

    fun deleteReminder(reminder: Reminder) = scope.launch {
        remove(reminder)
        _reminders.value = _reminders.value.filter { it.id != reminder.id }
        notifier.cancel(reminder)
    }

    fun addWorkPeriod(period: WorkPeriod) = scope.launch {
        val saved = put(period) as WorkPeriod
        _workPeriods.value = listOf(saved) + _workPeriods.value
    }

    fun setPeriodCover(period: WorkPeriod, bytes: ByteArray?) = scope.launch {
        if (bytes == null) return@launch
        val url = uploadFileOrReport("cover_${System.currentTimeMillis()}.jpg", bytes)
        if (url.isBlank()) return@launch
        val updated = period.copy(coverUrl = url)
        put(updated)
        _workPeriods.value = _workPeriods.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteWorkPeriod(period: WorkPeriod) = scope.launch {
        remove(period)
        _workPeriods.value = _workPeriods.value.filter { it.id != period.id }
        _workItems.value = _workItems.value.filter { it.periodId != period.id }
    }

    fun addWorkItem(item: WorkItem) = scope.launch {
        val saved = put(item) as WorkItem
        _workItems.value = listOf(saved) + _workItems.value
    }

    fun addTask(periodId: Long, title: String) = scope.launch {
        val saved = put(WorkTask(periodId = periodId, title = title)) as WorkTask
        _workTasks.value = listOf(saved) + _workTasks.value
    }

    fun toggleTask(task: WorkTask) = scope.launch {
        val updated = task.copy(done = !task.done)
        put(updated)
        _workTasks.value = _workTasks.value.map { if (it.id == updated.id) updated else it }
    }

    fun renameTask(task: WorkTask, newTitle: String) = scope.launch {
        val updated = task.copy(title = newTitle)
        put(updated)
        _workTasks.value = _workTasks.value.map { if (it.id == updated.id) updated else it }
    }

    fun updatePeriod(updated: WorkPeriod) = scope.launch {
        put(updated)
        _workPeriods.value = _workPeriods.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteTask(task: WorkTask) = scope.launch {
        remove(task)
        _workTasks.value = _workTasks.value.filter { it.id != task.id }
    }

    fun mergeWorkFolder(periodId: Long, folder: String) = scope.launch {
        val items = _workItems.value.filter { it.periodId == periodId && it.folder == folder }
        for (item in items) {
            put(item.copy(folder = "Général"))
        }
        refresh()
    }

    fun moveWorkItem(item: WorkItem, folder: String) = scope.launch {
        val updated = item.copy(folder = folder)
        put(updated)
        _workItems.value = _workItems.value.map { if (it.id == updated.id) updated else it }
    }

    fun copyWorkItem(item: WorkItem, folder: String) = scope.launch {
        val saved = put(item.copy(id = 0, folder = folder)) as WorkItem
        _workItems.value = listOf(saved) + _workItems.value
    }

    fun renameWorkItem(item: WorkItem, newTitle: String) = scope.launch {
        val updated = item.copy(title = newTitle)
        put(updated)
        _workItems.value = _workItems.value.map { if (it.id == updated.id) updated else it }
    }

    fun deleteWorkItem(item: WorkItem) = scope.launch {
        remove(item)
        _workItems.value = _workItems.value.filter { it.id != item.id }
    }

    fun attachWorkMedia(period: WorkPeriod, folder: String, bytes: ByteArray?, isVideo: Boolean) = scope.launch {
        if (bytes == null) return@launch
        val ext = if (isVideo) "mp4" else "jpg"
        val kind = if (isVideo) "video" else "photo"
        val url = uploadFileOrReport("work_${System.currentTimeMillis()}.$ext", bytes)
        if (url.isBlank()) return@launch
        val saved = put(
            WorkItem(
                periodId = period.id,
                kind = kind,
                folder = folder,
                title = if (isVideo) "Vidéo" else "Photo",
                fileUrl = url
            )
        ) as WorkItem
        _workItems.value = listOf(saved) + _workItems.value
    }

    fun attachWorkScan(period: WorkPeriod, folder: String, bytes: ByteArray?) = scope.launch {
        if (bytes == null) return@launch
        _scanning.value = true
        try {
            val text = runCatching { ocr.recognize(bytes) }.getOrDefault("")
            val url = uploadFileOrReport("work_scan_${System.currentTimeMillis()}.jpg", bytes)
            if (url.isBlank()) return@launch
            val saved = put(
                WorkItem(
                    periodId = period.id,
                    kind = "doc",
                    folder = folder,
                    title = "Scan ${formatNowShort()}",
                    fileUrl = url,
                    text = text
                )
            ) as WorkItem
            _workItems.value = listOf(saved) + _workItems.value
        } finally {
            _scanning.value = false
        }
    }

    fun attachWorkFile(period: WorkPeriod, folder: String, bytes: ByteArray?, fileName: String?) = scope.launch {
        if (bytes == null) return@launch
        val ext = fileName?.substringAfterLast('.', "bin") ?: "bin"
        val url = uploadFileOrReport("work_${System.currentTimeMillis()}.$ext", bytes)
        if (url.isBlank()) return@launch
        val saved = put(
            WorkItem(
                periodId = period.id,
                kind = "file",
                folder = folder,
                title = fileName ?: "Fichier",
                fileUrl = url
            )
        ) as WorkItem
        _workItems.value = listOf(saved) + _workItems.value
    }
}
