package com.spendsmart.pro.data.local.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.spendsmart.pro.data.local.entity.TransactionEntity

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    // All transactions for a user, newest first
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY date DESC")
    fun getAllTransactions(userId: String): LiveData<List<TransactionEntity>>

    // Transactions filtered by month+year
    @Query("""
        SELECT * FROM transactions 
        WHERE userId = :userId 
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
        ORDER BY date DESC
    """)
    fun getTransactionsByMonth(
        userId: String, month: String, year: String
    ): LiveData<List<TransactionEntity>>

    // Total income (all time)
    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'INCOME'")
    fun getTotalIncome(userId: String): LiveData<Double>

    // Total expense (all time)
    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'EXPENSE'")
    fun getTotalExpense(userId: String): LiveData<Double>

    // EXPENSES only for a specific month (for pie chart)
    @Query("""
        SELECT * FROM transactions 
        WHERE userId = :userId 
        AND type = 'EXPENSE'
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
    """)
    fun getExpensesByMonth(
        userId: String, month: String, year: String
    ): LiveData<List<TransactionEntity>>

    // INCOME only for a specific month (for income pie chart)
    @Query("""
        SELECT * FROM transactions 
        WHERE userId = :userId 
        AND type = 'INCOME'
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
    """)
    fun getIncomeByMonth(
        userId: String, month: String, year: String
    ): LiveData<List<TransactionEntity>>

    // ALL transactions for a specific month (both income + expense, for line chart)
    @Query("""
        SELECT * FROM transactions
        WHERE userId = :userId
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
    """)
    fun getAllByMonth(
        userId: String, month: String, year: String
    ): LiveData<List<TransactionEntity>>

    // Sum of expenses for a specific month — used directly for line chart totals
    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions
        WHERE userId = :userId
        AND type = 'EXPENSE'
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
    """)
    suspend fun getExpenseTotalForMonth(userId: String, month: String, year: String): Double

    // Sum of income for a specific month — used directly for line chart totals
    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions
        WHERE userId = :userId
        AND type = 'INCOME'
        AND strftime('%m', datetime(date/1000, 'unixepoch')) = :month
        AND strftime('%Y', datetime(date/1000, 'unixepoch')) = :year
    """)
    suspend fun getIncomeTotalForMonth(userId: String, month: String, year: String): Double

    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteAllTransactions(userId: String)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Int): TransactionEntity?
}