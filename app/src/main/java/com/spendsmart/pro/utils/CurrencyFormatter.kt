package com.spendsmart.pro.utils

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    // Format number as currency: 1500.0 → "Rs. 1,500.00"
    fun format(amount: Double): String {
        val formatter = NumberFormat.getInstance(Locale.getDefault())
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        return "Rs. ${formatter.format(amount)}"
    }

    // Short format for charts: 1500.0 → "1.5K"
    fun formatShort(amount: Double): String {
        return when {
            amount >= 1_000_000 -> String.format("%.1fM", amount / 1_000_000)
            amount >= 1_000 -> String.format("%.1fK", amount / 1_000)
            else -> String.format("%.0f", amount)
        }
    }
}