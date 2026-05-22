package com.spendsmart.pro.ui.transaction

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.FirebaseAuth
import com.spendsmart.pro.data.local.entity.TransactionEntity
import com.spendsmart.pro.databinding.ActivityAddTransactionBinding
import com.spendsmart.pro.utils.Constants
import com.spendsmart.pro.utils.DateUtils
import com.spendsmart.pro.viewmodel.TransactionViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class AddTransactionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddTransactionBinding
    private val viewModel: TransactionViewModel by viewModels()

    // Tracks whether user selected EXPENSE or INCOME
    private var selectedType = Constants.TYPE_EXPENSE

    // Stores the selected date as timestamp
    private var selectedDateTimestamp = System.currentTimeMillis()

    // If editing, this holds the transaction ID
    private var editTransactionId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddTransactionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if we're editing an existing transaction
        editTransactionId = intent.getIntExtra("TRANSACTION_ID", -1)

        setupUI()

        // If editing, load existing data
        if (editTransactionId != -1) {
            loadTransactionForEdit()
        }
    }

    private fun setupUI() {
        // Back button
        binding.btnBack.setOnClickListener { finish() }

        // Update title based on add/edit mode
        binding.tvTitle.text = if (editTransactionId != -1) "Edit Transaction" else "Add Transaction"

        // Show delete button only in edit mode
        if (editTransactionId != -1) {
            binding.btnDelete.visibility = android.view.View.VISIBLE
        }

        // Type toggle (EXPENSE / INCOME tab)
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                selectedType = when (tab?.position) {
                    1 -> Constants.TYPE_INCOME
                    else -> Constants.TYPE_EXPENSE
                }
                updateCategoryDropdown()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        // Set initial categories
        updateCategoryDropdown()

        // Set today's date as default
        updateDateDisplay()

        // Date picker
        binding.etDate.setOnClickListener { showDatePicker() }
        binding.tilDate.setEndIconOnClickListener { showDatePicker() }

        // Save button
        binding.btnSave.setOnClickListener { saveTransaction() }

        // Delete button
        binding.btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun updateCategoryDropdown() {
        val categories = if (selectedType == Constants.TYPE_EXPENSE)
            Constants.EXPENSE_CATEGORIES
        else
            Constants.INCOME_CATEGORIES

        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setText("", false)  // Clear selection when type changes
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        cal.timeInMillis = selectedDateTimestamp

        DatePickerDialog(
            this,
            { _, year, month, day ->
                cal.set(year, month, day)
                selectedDateTimestamp = cal.timeInMillis
                updateDateDisplay()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateDisplay() {
        binding.etDate.setText(DateUtils.formatDate(selectedDateTimestamp))
    }

    private fun saveTransaction() {
        // Read values from form
        val title = binding.etTitle.text.toString().trim()
        val amountStr = binding.etAmount.text.toString().trim()
        val category = binding.actvCategory.text.toString().trim()
        val note = binding.etNote.text.toString().trim()

        // Validate
        if (title.isEmpty()) {
            binding.tilTitle.error = "Title is required"
            return
        }
        if (amountStr.isEmpty()) {
            binding.tilAmount.error = "Amount is required"
            return
        }
        if (category.isEmpty()) {
            binding.tilCategory.error = "Please select a category"
            return
        }

        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            binding.tilAmount.error = "Enter a valid amount"
            return
        }

        // Clear errors
        binding.tilTitle.error = null
        binding.tilAmount.error = null
        binding.tilCategory.error = null

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        val transaction = TransactionEntity(
            id = if (editTransactionId != -1) editTransactionId else 0,
            title = title,
            amount = amount,
            category = category,
            type = selectedType,
            date = selectedDateTimestamp,
            note = note,
            userId = userId
        )

        if (editTransactionId != -1) {
            viewModel.updateTransaction(transaction)
            Toast.makeText(this, "Transaction updated! ✅", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.addTransaction(transaction)
            Toast.makeText(this, "Transaction added! ✅", Toast.LENGTH_SHORT).show()
        }

        finish()
    }

    private fun loadTransactionForEdit() {
        // Load transaction data in background
        lifecycleScope.launch {
            val transaction = viewModel.run {
                // We need direct DB access here
                val repo = com.spendsmart.pro.data.repository.TransactionRepository(applicationContext)
                repo.getById(editTransactionId)
            }

            transaction?.let {
                // Fill form with existing data
                binding.etTitle.setText(it.title)
                binding.etAmount.setText(it.amount.toString())
                binding.actvCategory.setText(it.category, false)
                binding.etNote.setText(it.note)
                selectedDateTimestamp = it.date
                updateDateDisplay()

                // Set correct tab
                if (it.type == Constants.TYPE_INCOME) {
                    binding.tabLayout.getTabAt(1)?.select()
                }
            }
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete this transaction?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    val repo = com.spendsmart.pro.data.repository.TransactionRepository(applicationContext)
                    val t = repo.getById(editTransactionId)
                    t?.let { viewModel.deleteTransaction(it) }
                    finish()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}