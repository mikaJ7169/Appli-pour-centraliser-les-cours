package com.mistral.studentcompanion.data

interface Backend {
    suspend fun list(kind: Kind): List<Map<String, Any?>>
    suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>)
    suspend fun delete(kind: Kind, id: Long)
    suspend fun uploadFile(name: String, bytes: ByteArray): String

    suspend fun nextId(): Long = System.currentTimeMillis() + nextIdOffset.incrementAndGet()
}

private val nextIdOffset = java.util.concurrent.atomic.AtomicLong(1)

fun Backend.collectionName(kind: Kind): String = when (kind) {
    Kind.COURSE -> "courses"
    Kind.DOCUMENT -> "documents"
    Kind.SLOT -> "slots"
    Kind.EVENT -> "events"
    Kind.EXAM -> "exams"
    Kind.REMINDER -> "reminders"
    Kind.WORK_PERIOD -> "work_periods"
    Kind.WORK_ITEM -> "work_items"
    Kind.WORK_TASK -> "work_tasks"
}
