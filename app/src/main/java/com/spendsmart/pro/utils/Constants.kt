package com.spendsmart.pro.utils

object Constants {
    // Transaction types
    const val TYPE_INCOME = "INCOME"
    const val TYPE_EXPENSE = "EXPENSE"

    // Categories
    val EXPENSE_CATEGORIES = listOf(
        "Food", "Transport", "Shopping", "Entertainment",
        "Health", "Education", "Bills", "Rent", "Other"
    )

    val INCOME_CATEGORIES = listOf(
        "Salary", "Freelance", "Business", "Investment",
        "Gift", "Other"
    )

    // Date format
    const val DATE_FORMAT = "dd MMM yyyy"
    const val MONTH_YEAR_FORMAT = "MMMM yyyy"
}