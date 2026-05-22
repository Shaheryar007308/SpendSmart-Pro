package com.spendsmart.pro.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import com.spendsmart.pro.data.local.dao.TransactionDao
import com.spendsmart.pro.data.local.database.AppDatabase
import com.spendsmart.pro.data.local.entity.TransactionEntity

class TransactionRepository(context: Context) {

    private val dao: TransactionDao = AppDatabase.getDatabase(context).transactionDao()

    suspend fun insert(transaction: TransactionEntity) = dao.insertTransaction(transaction)

    suspend fun update(transaction: TransactionEntity) = dao.updateTransaction(transaction)

    suspend fun delete(transaction: TransactionEntity) = dao.deleteTransaction(transaction)

    fun getAllTransactions(userId: String): LiveData<List<TransactionEntity>> =
        dao.getAllTransactions(userId)

    fun getTransactionsByMonth(userId: String, month: String, year: String) =
        dao.getTransactionsByMonth(userId, month, year)

    fun getTotalIncome(userId: String): LiveData<Double> = dao.getTotalIncome(userId)

    fun getTotalExpense(userId: String): LiveData<Double> = dao.getTotalExpense(userId)

    // Expenses for pie chart
    fun getExpensesByMonth(userId: String, month: String, year: String): LiveData<List<TransactionEntity>> =
        dao.getExpensesByMonth(userId, month, year)

    // Income for income pie chart
    fun getIncomeByMonth(userId: String, month: String, year: String): LiveData<List<TransactionEntity>> =
        dao.getIncomeByMonth(userId, month, year)

    // All transactions for a month (income + expense)
    fun getAllByMonth(userId: String, month: String, year: String) =
        dao.getAllByMonth(userId, month, year)

    // Direct suspend queries for line chart (no LiveData needed here)
    suspend fun getExpenseTotalForMonth(userId: String, month: String, year: String): Double =
        dao.getExpenseTotalForMonth(userId, month, year)

    suspend fun getIncomeTotalForMonth(userId: String, month: String, year: String): Double =
        dao.getIncomeTotalForMonth(userId, month, year)

    suspend fun deleteAll(userId: String) = dao.deleteAllTransactions(userId)

    suspend fun getById(id: Int): TransactionEntity? = dao.getTransactionById(id)
}