package com.spendsmart.pro.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.spendsmart.pro.adapter.TransactionAdapter
import com.spendsmart.pro.databinding.ActivityDashboardBinding
import com.spendsmart.pro.ui.auth.LoginActivity
import com.spendsmart.pro.ui.charts.ChartsActivity
import com.spendsmart.pro.ui.transaction.AddTransactionActivity
import com.spendsmart.pro.ui.transaction.TransactionListActivity
import com.spendsmart.pro.utils.CurrencyFormatter
import com.spendsmart.pro.utils.DateUtils
import com.spendsmart.pro.utils.ThemeManager
import com.spendsmart.pro.viewmodel.TransactionViewModel
import java.util.Calendar
import java.util.Locale
import com.spendsmart.pro.R
import kotlin.math.abs

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: TransactionViewModel by viewModels()
    private lateinit var adapter: TransactionAdapter

    // Track current month navigation
    private var currentCalendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get current user's ID
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        viewModel.setUserId(userId)

        setupUI()
        setupRecyclerView()
        observeData()
    }

    private fun setupUI() {
        val user = FirebaseAuth.getInstance().currentUser

        // Set greeting based on time of day
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good Morning! ☀️"
            hour < 17 -> "Good Afternoon! 🌤️"
            else -> "Good Evening! 🌙"
        }
        binding.tvGreeting.text = greeting
        
        // Show Display Name if available, otherwise fallback to email prefix
        val displayName = user?.displayName
        binding.tvUserName.text = if (!displayName.isNullOrEmpty()) displayName else user?.email?.substringBefore("@") ?: "User"

        // Update month display
        updateMonthDisplay()

        // Month navigation buttons
        binding.btnPrevMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, -1)
            updateMonthDisplay()
        }

        binding.btnNextMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, 1)
            updateMonthDisplay()
        }

        // FAB: Add new transaction
        binding.fabAddTransaction.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
        }

        // Card buttons
        binding.cardTransactions.setOnClickListener {
            startActivity(Intent(this, TransactionListActivity::class.java))
        }

        binding.cardCharts.setOnClickListener {
            startActivity(Intent(this, ChartsActivity::class.java))
        }

        // See All
        binding.tvSeeAll.setOnClickListener {
            startActivity(Intent(this, TransactionListActivity::class.java))
        }

        // ─── Dark Mode Toggle ───
        updateThemeIcon()
        binding.btnToggleTheme.setOnClickListener {
            val currentMode = ThemeManager.getCurrentMode(this)
            val newMode = when (currentMode) {
                ThemeManager.MODE_LIGHT -> ThemeManager.MODE_DARK
                ThemeManager.MODE_DARK -> ThemeManager.MODE_SYSTEM
                else -> ThemeManager.MODE_LIGHT
            }
            ThemeManager.saveTheme(this, newMode)
            updateThemeIcon()
            recreate()   // Apply theme immediately
        }

        // Logout button
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun updateMonthDisplay() {
        val month = String.format(Locale.getDefault(), "%02d", currentCalendar.get(Calendar.MONTH) + 1)
        val year = currentCalendar.get(Calendar.YEAR).toString()
        val label = DateUtils.formatMonthYear(month, year)
        binding.tvCurrentMonth.text = label
        binding.tvCardMonth.text = label
        viewModel.setMonth(month, year)
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter { transaction ->
            // When a transaction is clicked, open edit screen
            val intent = Intent(this, AddTransactionActivity::class.java)
            intent.putExtra("TRANSACTION_ID", transaction.id)
            startActivity(intent)
        }
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(this)
        binding.rvRecentTransactions.adapter = adapter
    }

    private fun observeData() {
        viewModel.totalIncome.observe(this) { _ ->
            updateBalance()
        }
        viewModel.totalExpense.observe(this) { _ ->
            updateBalance()
        }

        viewModel.allTransactions.observe(this) { transactions ->
            adapter.submitList(transactions.take(5))
            binding.tvEmptyState.visibility =
                if (transactions.isEmpty()) View.VISIBLE else View.GONE
            binding.rvRecentTransactions.visibility =
                if (transactions.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun updateBalance() {
        val income  = viewModel.totalIncome.value  ?: 0.0
        val expense = viewModel.totalExpense.value ?: 0.0
        val net     = income - expense

        // Income — always shown as positive (it IS positive by definition)
        binding.tvTotalIncome.text = CurrencyFormatter.format(income)

        // Expense — always shown as positive (it IS positive, just money going out)
        binding.tvTotalExpense.text = CurrencyFormatter.format(expense)

        // Net balance row at the bottom of the card
        // If positive → white text, show normally
        // If negative → show as "- Rs. X" in red so user knows they overspent
        if (net >= 0) {
            binding.tvBalance.text = CurrencyFormatter.format(net)
            binding.tvBalance.setTextColor(getColor(R.color.white))
        } else {
            // Show the deficit as positive number with a minus prefix
            val formattedAbsNet = CurrencyFormatter.format(abs(net))
            binding.tvBalance.text = getString(R.string.negative_balance_format, formattedAbsNet)
            binding.tvBalance.setTextColor(getColor(R.color.expense_red))
        }

        // Update the month label inside the card
        binding.tvCardMonth.text = binding.tvCurrentMonth.text
    }

    // ─── Helper Function for Theme Icon ───
    private fun updateThemeIcon() {
        val mode = ThemeManager.getCurrentMode(this)
        val icon = when (mode) {
            ThemeManager.MODE_LIGHT -> android.R.drawable.ic_menu_day
            ThemeManager.MODE_DARK -> android.R.drawable.ic_menu_month
            else -> android.R.drawable.ic_menu_compass
        }
        binding.btnToggleTheme.setImageResource(icon)
    }
}