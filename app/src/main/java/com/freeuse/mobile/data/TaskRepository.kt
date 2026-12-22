package com.freeuse.mobile.data
import com.freeuse.mobile.domain.TaskStatus
import kotlinx.coroutines.flow.Flow
class TaskRepository(private val dao: TaskDao) {
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeAll()
    suspend fun createTask(title: String, description: String = ""): String {
        require(title.isNotBlank()) { "Task title must not be blank" }
        val now = System.currentTimeMillis()
        val id = java.util.UUID.randomUUID().toString()
        dao.upsert(TaskEntity(
            id = id, title = title.trim(), description = description.trim(),
            status = TaskStatus.CREATED, createdAtEpochMillis = now, updatedAtEpochMillis = now
        ))
        return id
    }
    suspend fun updateStatus(id: String, status: TaskStatus) =
        dao.updateStatus(id, status, System.currentTimeMillis())
    suspend fun deleteTask(id: String) = dao.deleteById(id)
}
