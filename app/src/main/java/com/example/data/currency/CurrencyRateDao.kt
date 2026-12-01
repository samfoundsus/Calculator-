package com.example.data.currency

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyRateDao {
    @Query("SELECT * FROM currency_rates ORDER BY code ASC")
    fun observeAllRates(): Flow<List<CurrencyRateEntity>>

    @Query("SELECT MAX(updatedAtMillis) FROM currency_rates")
    suspend fun getLatestUpdatedTimestamp(): Long?

    @Query("SELECT COUNT(*) FROM currency_rates")
    suspend fun getRatesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rates: List<CurrencyRateEntity>)

    @Query("DELETE FROM currency_rates")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAllRates(rates: List<CurrencyRateEntity>) {
        clearAll()
        insertAll(rates)
    }
}
