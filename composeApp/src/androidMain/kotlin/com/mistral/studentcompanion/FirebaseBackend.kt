package com.mistral.studentcompanion

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import com.mistral.studentcompanion.data.Backend
import com.mistral.studentcompanion.data.Kind
import com.mistral.studentcompanion.data.collectionName
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseBackend : Backend {

    private val db = FirebaseFirestore.getInstance()
    private val storage = Firebase.storage

    override suspend fun list(kind: Kind): List<Map<String, Any?>> =
        suspendCancellableCoroutine { cont ->
            db.collection(collectionName(kind)).get()
                .addOnSuccessListener { snapshot ->
                    cont.resume(snapshot.documents.mapNotNull { it.data })
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

    override suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>) {
        suspendCancellableCoroutine<Unit> { cont ->
            db.collection(collectionName(kind)).document(id.toString()).set(data)
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }

    override suspend fun delete(kind: Kind, id: Long) {
        suspendCancellableCoroutine<Unit> { cont ->
            db.collection(collectionName(kind)).document(id.toString()).delete()
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }

    override suspend fun uploadFile(name: String, bytes: ByteArray): String =
        suspendCancellableCoroutine { cont ->
            val ref = storage.reference.child("scans/$name")
            ref.putBytes(bytes)
                .addOnSuccessListener { ref.downloadUrl.addOnSuccessListener { cont.resume(it.toString()) } }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
}
