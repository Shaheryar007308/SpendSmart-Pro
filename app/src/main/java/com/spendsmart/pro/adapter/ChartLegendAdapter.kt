package com.spendsmart.pro.adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.spendsmart.pro.databinding.ItemChartLegendBinding
import com.spendsmart.pro.utils.CurrencyFormatter
import java.util.Locale

data class LegendItem(
    val label: String,
    val amount: Double,
    val percent: Float,
    val color: Int
)

class ChartLegendAdapter : RecyclerView.Adapter<ChartLegendAdapter.LegendViewHolder>() {

    private val items = mutableListOf<LegendItem>()

    fun setData(newItems: List<LegendItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    class LegendViewHolder(
        private val binding: ItemChartLegendBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LegendItem) {
            binding.tvLegendLabel.text = item.label
            binding.tvLegendAmount.text = CurrencyFormatter.format(item.amount)
            binding.tvLegendPercent.text = String.format(Locale.getDefault(), "%.1f%%", item.percent)

            // Set circle color dynamically
            val drawable = GradientDrawable()
            drawable.shape = GradientDrawable.OVAL
            drawable.setColor(item.color)
            binding.tvDot.background = drawable
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LegendViewHolder {
        val binding = ItemChartLegendBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return LegendViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LegendViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size
}
