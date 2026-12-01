package com.example.data.currency

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currency_rates")
data class CurrencyRateEntity(
    @PrimaryKey val code: String,
    val rateFromUsd: String,
    val updatedAtMillis: Long
)
