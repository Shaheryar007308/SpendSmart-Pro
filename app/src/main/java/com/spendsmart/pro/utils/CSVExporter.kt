package com.spendsmart.pro.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.spendsmart.pro.data.local.entity.TransactionEntity
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

object CSVExporter {

    // Export list of transactions to a CSV file and share it
    fun exportToCSV(context: Context, transactions: List<TransactionEntity>) {
        try {
            // Create file in app's cache directory
            val fileName = "SpendSmart_Export_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)
            val writer = FileWriter(file)

            // Write CSV header row
            writer.append("ID,Title,Amount,Type,Category,Date,Note\n")

            // Write each transaction as a row
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            for (t in transactions) {
                writer.append("${t.id},")
                writer.append("\"${t.title}\",")       // Quotes handle commas in titles
                writer.append("${t.amount},")
                writer.append("${t.type},")
                writer.append("${t.category},")
                writer.append("${sdf.format(Date(t.date))},")
                writer.append("\"${t.note}\"\n")
            }

            writer.flush()
            writer.close()

            // Share the file using FileProvider (required for Android 7+)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SpendSmart Pro - Transaction Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Export CSV via..."))

        } catch (e: Exception) {
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}