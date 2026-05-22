package com.spendsmart.pro.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.spendsmart.pro.R
import com.spendsmart.pro.data.local.entity.TransactionEntity
import com.spendsmart.pro.databinding.ItemTransactionBinding
import com.spendsmart.pro.utils.Constants
import com.spendsmart.pro.utils.CurrencyFormatter
import com.spendsmart.pro.utils.DateUtils

// ListAdapter = smart RecyclerView adapter that only updates changed items
class TransactionAdapter(
    private val onItemClick: (TransactionEntity) -> Unit  // Callback when item clicked
) : ListAdapter<TransactionEntity, TransactionAdapter.TransactionViewHolder>(DiffCallback()) {

    // DiffCallback = tells RecyclerView what changed (for efficient updates)
    class DiffCallback : DiffUtil.ItemCallback<TransactionEntity>() {
        override fun areItemsTheSame(old: TransactionEntity, new: TransactionEntity) = old.id == new.id
        override fun areContentsTheSame(old: TransactionEntity, new: TransactionEntity) = old == new
    }

    // ViewHolder = holds references to views in one row
    inner class TransactionViewHolder(
        private val binding: ItemTransactionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: TransactionEntity) {
            // Fill text views with transaction data
            binding.tvTransactionTitle.text = transaction.title
            binding.tvCategory.text = transaction.category
            binding.tvDate.text = DateUtils.formatDate(transaction.date)

            // Set amount with +/- prefix and color
            val amountText = if (transaction.type == Constants.TYPE_EXPENSE) {
                "- ${CurrencyFormatter.format(transaction.amount)}"
            } else {
                "+ ${CurrencyFormatter.format(transaction.amount)}"
            }
            binding.tvAmount.text = amountText

            val colorRes = if (transaction.type == Constants.TYPE_EXPENSE)
                R.color.expense_red else R.color.income_green
            binding.tvAmount.setTextColor(binding.root.context.getColor(colorRes))

            // Set category emoji icon
            binding.tvCategoryIcon.text = getCategoryEmoji(transaction.category)

            // Click listener
            binding.root.setOnClickListener { onItemClick(transaction) }
        }

        private fun getCategoryEmoji(category: String): String {
            return when (category.lowercase()) {
                "food" -> "🍔"
                "transport" -> "🚗"
                "shopping" -> "🛍️"
                "entertainment" -> "🎬"
                "health" -> "💊"
                "education" -> "📚"
                "bills" -> "📄"
                "rent" -> "🏠"
                "salary" -> "💰"
                "freelance" -> "💻"
                "business" -> "📈"
                "investment" -> "💹"
                "gift" -> "🎁"
                else -> "💳"
            }
        }
    }

    // Called when RecyclerView needs a new row view
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TransactionViewHolder(binding)
    }

    // Called to fill data into a row
    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}