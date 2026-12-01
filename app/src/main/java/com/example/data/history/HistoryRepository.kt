package com.example.data.history

import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val historyDao: HistoryDao) {

    val history: Flow<List<HistoryEntity>> = historyDao.getAllHistory()

    suspend fun saveCalculation(expression: String, result: String, maxEntries: Int?) {
        historyDao.insert(
            HistoryEntity(
                expression = expression,
                result = result,
                timestamp = System.currentTimeMillis()
            )
        )
        if (maxEntries != null && maxEntries > 0) {
            historyDao.trimToLimit(maxEntries)
        }
    }

    suspend fun enforceLimit(maxEntries: Int?) {
        if (maxEntries != null && maxEntries > 0) {
            historyDao.trimToLimit(maxEntries)
        }
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }
}
