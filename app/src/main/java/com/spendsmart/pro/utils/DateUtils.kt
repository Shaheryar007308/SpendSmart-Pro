package com.spendsmart.pro.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {

    // Convert timestamp to readable date: 1700000000000L → "14 Nov 2023"
    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // Get current month as "01", "02", ... "12"
    fun getCurrentMonth(): String {
        val cal = Calendar.getInstance()
        return String.format("%02d", cal.get(Calendar.MONTH) + 1)
    }

    // Get current year as "2024"
    fun getCurrentYear(): String {
        return Calendar.getInstance().get(Calendar.YEAR).toString()
    }

    // Format month+year for display: "01", "2024" → "January 2024"
    fun formatMonthYear(month: String, year: String): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.MONTH, month.toInt() - 1)
        cal.set(Calendar.YEAR, year.toInt())
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(cal.time)
    }

    // Get list of last 6 months for line chart
    fun getLast6Months(): List<Pair<String, String>> {
        val months = mutableListOf<Pair<String, String>>()
        val cal = Calendar.getInstance()
        repeat(6) {
            val month = String.format("%02d", cal.get(Calendar.MONTH) + 1)
            val year = cal.get(Calendar.YEAR).toString()
            months.add(0, Pair(month, year))
            cal.add(Calendar.MONTH, -1)
        }
        return months
    }
}