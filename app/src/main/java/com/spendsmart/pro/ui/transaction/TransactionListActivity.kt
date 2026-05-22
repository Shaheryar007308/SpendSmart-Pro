package com.spendsmart.pro.ui.transaction

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.spendsmart.pro.adapter.TransactionAdapter
import com.spendsmart.pro.data.local.entity.TransactionEntity
import com.spendsmart.pro.databinding.ActivityTransactionListBinding
import com.spendsmart.pro.utils.CSVExporter
import com.spendsmart.pro.viewmodel.TransactionViewModel

class TransactionListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionListBinding
    private val viewModel: TransactionViewModel by viewModels()
    private lateinit var adapter: TransactionAdapter

    // Full list (for filtering)
    private var allTransactions: List<TransactionEntity> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        viewModel.setUserId(userId)

        setupUI()
        observeData()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }

        // RecyclerView setup
        adapter = TransactionAdapter { transaction ->
            val intent = Intent(this, AddTransactionActivity::class.java)
            intent.putExtra("TRANSACTION_ID", transaction.id)
            startActivity(intent)
        }
        binding.rvTransactions.layoutManager = LinearLayoutManager(this)
        binding.rvTransactions.adapter = adapter

        // Export CSV button
        binding.btnExport.setOnClickListener {
            CSVExporter.exportToCSV(this, allTransactions)
        }

        // Search filter
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterTransactions(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun observeData() {
        viewModel.allTransactions.observe(this) { transactions ->
            allTransactions = transactions
            filterTransactions(binding.etSearch.text.toString())
        }
    }

    private fun filterTransactions(query: String) {
        val filtered = if (query.isEmpty()) {
            allTransactions
        } else {
            allTransactions.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true) ||
                        it.note.contains(query, ignoreCase = true)
            }
        }

        adapter.submitList(filtered)

        if (filtered.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.rvTransactions.visibility = View.GONE
        } else {
            binding.tvEmptyState.visibility = View.GONE
            binding.rvTransactions.visibility = View.VISIBLE
        }
    }
}