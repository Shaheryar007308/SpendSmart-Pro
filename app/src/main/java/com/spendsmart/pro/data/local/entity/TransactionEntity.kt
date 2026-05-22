package com.spendsmart.pro.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// @Entity tells Room: "This class = one table in the database"
@Entity(tableName = "transactions")
data class TransactionEntity(

    // @PrimaryKey = unique ID for each transaction (auto-generated)
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val title: String,          // e.g., "Lunch at KFC"
    val amount: Double,         // e.g., 450.0
    val category: String,       // e.g., "Food"
    val type: String,           // "INCOME" or "EXPENSE"
    val date: Long,             // Stored as timestamp (number)
    val note: String = "",      // Optional note
    val userId: String = ""     // Firebase user ID (to separate users' data)
)