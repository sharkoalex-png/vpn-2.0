package tech.sharko.vpn.ui

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.data.db.LogDao
import tech.sharko.vpn.data.db.LogEntity
import tech.sharko.vpn.data.repo.LogRepository
import tech.sharko.vpn.domain.model.LogLevel

class LogRepositoryTest {

    private class RecordingLogDao : LogDao {
        val entries = MutableStateFlow<List<LogEntity>>(emptyList())

        override fun observeAll(): Flow<List<LogEntity>> = entries

        override suspend fun snapshot(): List<LogEntity> = entries.value

        override suspend fun insert(log: LogEntity): Long {
            entries.value = entries.value + log.copy(id = entries.value.size.toLong() + 1)
            return entries.value.size.toLong()
        }

        override suspend fun clear() {
            entries.value = emptyList()
        }

        override suspend fun deleteOlderThan(threshold: Long) {
            entries.value = entries.value.filter { it.timestamp >= threshold }
        }
    }

    @Test
    fun `masks secrets before persisting`() = runTest {
        val dao = RecordingLogDao()
        val repository = LogRepository(dao)

        repository.log(
            LogLevel.WARN,
            "IMPORT_REJECTED",
            "uuid=11111111-2222-3333-4444-555555555555 password=hunter2"
        )

        val stored = dao.entries.value.single().message
        assertFalse(stored.contains("11111111-2222-3333-4444-555555555555"))
        assertFalse(stored.contains("hunter2"))
    }

    @Test
    fun `export snapshot contains header and masked entries`() = runTest {
        val dao = RecordingLogDao()
        val repository = LogRepository(dao)
        repository.log(LogLevel.INFO, "SESSION_ACTIVE", "mode=vpn")

        val export = repository.exportSnapshot()
        assertTrue(export.contains("SHARKO TECH // LOCAL EVENT JOURNAL"))
        assertTrue(export.contains("SESSION_ACTIVE"))
        assertTrue(export.contains("mode=vpn"))
    }

    @Test
    fun `clear removes every record`() = runTest {
        val dao = RecordingLogDao()
        val repository = LogRepository(dao)
        repository.log(LogLevel.INFO, "APP_STARTED", "started")
        repository.clear()

        assertTrue(dao.entries.value.isEmpty())
    }
}
