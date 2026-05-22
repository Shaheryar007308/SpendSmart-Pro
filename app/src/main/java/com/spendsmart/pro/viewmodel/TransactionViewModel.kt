package com.spendsmart.pro.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.spendsmart.pro.data.local.entity.TransactionEntity
import com.spendsmart.pro.data.repository.TransactionRepository
import kotlinx.coroutines.launch
import java.util.Calendar

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TransactionRepository(application)

    // Holds the current logged-in user's ID
    private val _userId = MutableLiveData<String>()

    // Holds selected month and year as a Pair("01","2024")
    private val _selectedMonth = MutableLiveData<Pair<String, String>>()

    init {
        // Default: load current month on startup
        val cal = Calendar.getInstance()
        val month = String.format("%02d", cal.get(Calendar.MONTH) + 1)
        val year = cal.get(Calendar.YEAR).toString()
        _selectedMonth.value = Pair(month, year)
    }

    fun setUserId(uid: String) {
        _userId.value = uid
    }

    fun setMonth(month: String, year: String) {
        _selectedMonth.value = Pair(month, year)
    }

    fun getCurrentMonth(): Pair<String, String> {
        return _selectedMonth.value ?: Pair("01", "2024")
    }

    // ─── LiveData that auto-updates when userId changes ───

    // ALL transactions for this user (newest first)
    val allTransactions: LiveData<List<TransactionEntity>> = _userId.switchMap { uid ->
        repository.getAllTransactions(uid)
    }

    // TOTAL income across all time
    val totalIncome: LiveData<Double> = _userId.switchMap { uid ->
        repository.getTotalIncome(uid)
    }

    // TOTAL expense across all time
    val totalExpense: LiveData<Double> = _userId.switchMap { uid ->
        repository.getTotalExpense(uid)
    }

    // ─── UI actions ───

    fun addTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.insert(transaction)
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.update(transaction)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.delete(transaction)
        }
    }

    fun getBalance(income: Double, expense: Double): Double = income - expense

    // ─── Direct repository access for charts ───
    // These return LiveData directly so ChartsActivity can observe them freshly

    fun getExpensesForMonth(userId: String, month: String, year: String): LiveData<List<TransactionEntity>> {
        return repository.getExpensesByMonth(userId, month, year)
    }

    fun getAllTransactionsForUser(userId: String): LiveData<List<TransactionEntity>> {
        return repository.getAllTransactions(userId)
    }
}