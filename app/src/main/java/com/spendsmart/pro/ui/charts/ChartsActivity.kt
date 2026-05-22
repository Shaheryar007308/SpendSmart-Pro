package com.spendsmart.pro.ui.charts

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.firebase.auth.FirebaseAuth
import com.spendsmart.pro.adapter.ChartLegendAdapter
import com.spendsmart.pro.adapter.LegendItem
import com.spendsmart.pro.data.local.entity.TransactionEntity
import com.spendsmart.pro.data.repository.TransactionRepository
import com.spendsmart.pro.databinding.ActivityChartsBinding
import com.spendsmart.pro.utils.CurrencyFormatter
import com.spendsmart.pro.utils.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChartsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChartsBinding
    private lateinit var repository: TransactionRepository
    private lateinit var userId: String

    // Legend adapters
    private val expenseLegendAdapter = ChartLegendAdapter()
    private val incomeLegendAdapter = ChartLegendAdapter()

    // Chart colors
    private val chartColors = listOf(
        Color.parseColor("#3B82F6"),
        Color.parseColor("#EF4444"),
        Color.parseColor("#10B981"),
        Color.parseColor("#F59E0B"),
        Color.parseColor("#8B5CF6"),
        Color.parseColor("#EC4899"),
        Color.parseColor("#14B8A6"),
        Color.parseColor("#F97316"),
        Color.parseColor("#6366F1")
    )

    // Keep references to live data so we can remove observers on destroy
    private var expenseLiveData: LiveData<List<TransactionEntity>>? = null
    private var incomeLiveData: LiveData<List<TransactionEntity>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChartsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        repository = TransactionRepository(applicationContext)

        binding.btnBack.setOnClickListener { finish() }

        setupPieCharts()
        setupLineChart()
        loadCurrentMonthCharts()
        loadLineChartData()
    }

    // ─────────────────────────────────────────────────────────
    // PIE CHART SETUP (style only, no data yet)
    // ─────────────────────────────────────────────────────────
    private fun setupPieCharts() {
        // Detect dark mode for text color
        val textColor = resolveThemeColor()

        // Helper to configure any PieChart the same way
        fun configurePieChart(pieChart: com.github.mikephil.charting.charts.PieChart) {
            pieChart.apply {
                description.isEnabled = false
                isDrawHoleEnabled = true
                holeRadius = 38f
                transparentCircleRadius = 43f
                setHoleColor(Color.TRANSPARENT)
                legend.isEnabled = false          // We use our own legend RecyclerView
                setEntryLabelColor(Color.WHITE)
                setEntryLabelTextSize(11f)
                setUsePercentValues(true)
                setDrawEntryLabels(false)         // Labels shown in our RecyclerView instead
                animateY(1200, Easing.EaseInOutQuad)
            }
        }

        configurePieChart(binding.pieChartExpense)
        configurePieChart(binding.pieChartIncome)

        // RecyclerViews for legend
        binding.rvExpenseLegend.apply {
            layoutManager = LinearLayoutManager(this@ChartsActivity)
            adapter = expenseLegendAdapter
        }
        binding.rvIncomeLegend.apply {
            layoutManager = LinearLayoutManager(this@ChartsActivity)
            adapter = incomeLegendAdapter
        }
    }

    // ─────────────────────────────────────────────────────────
    // LOAD CURRENT MONTH DATA — the KEY fix is here
    // We observe LiveData PROPERLY on the main thread
    // ─────────────────────────────────────────────────────────
    private fun loadCurrentMonthCharts() {
        val month = DateUtils.getCurrentMonth()
        val year = DateUtils.getCurrentYear()

        // Update subtitle
        val monthLabel = DateUtils.formatMonthYear(month, year)
        binding.tvExpensePieMonth.text = monthLabel
        binding.tvIncomePieMonth.text = monthLabel

        // ── EXPENSE PIE CHART ──
        // Remove any previous observer first to avoid duplicate observations
        expenseLiveData?.removeObservers(this)
        expenseLiveData = repository.getExpensesByMonth(userId, month, year)
        expenseLiveData!!.observe(this, Observer { transactions ->
            // This block runs EVERY TIME the database changes — fix for "only shows 1"
            if (transactions.isNullOrEmpty()) {
                binding.pieChartExpense.visibility = View.INVISIBLE
                binding.tvExpensePieEmpty.visibility = View.VISIBLE
                expenseLegendAdapter.setData(emptyList())
            } else {
                binding.pieChartExpense.visibility = View.VISIBLE
                binding.tvExpensePieEmpty.visibility = View.GONE
                renderPieChart(
                    chart = binding.pieChartExpense,
                    legendAdapter = expenseLegendAdapter,
                    transactions = transactions,
                    colorOffset = 0
                )
            }
        })

        // ── INCOME PIE CHART ──
        incomeLiveData?.removeObservers(this)
        incomeLiveData = repository.getIncomeByMonth(userId, month, year)
        incomeLiveData!!.observe(this, Observer { transactions ->
            if (transactions.isNullOrEmpty()) {
                binding.pieChartIncome.visibility = View.INVISIBLE
                binding.tvIncomePieEmpty.visibility = View.VISIBLE
                incomeLegendAdapter.setData(emptyList())
            } else {
                binding.pieChartIncome.visibility = View.VISIBLE
                binding.tvIncomePieEmpty.visibility = View.GONE
                renderPieChart(
                    chart = binding.pieChartIncome,
                    legendAdapter = incomeLegendAdapter,
                    transactions = transactions,
                    colorOffset = 2  // Offset so income uses different colors from expense
                )
            }
        })
    }

    // ─────────────────────────────────────────────────────────
    // RENDER A PIE CHART with given transactions
    // Groups by category, calculates %, builds entries
    // ─────────────────────────────────────────────────────────
    private fun renderPieChart(
        chart: com.github.mikephil.charting.charts.PieChart,
        legendAdapter: ChartLegendAdapter,
        transactions: List<TransactionEntity>,
        colorOffset: Int
    ) {
        // 1. Group by category and sum amounts
        val categoryTotals: Map<String, Double> = transactions
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toSortedMap()

        val totalAmount = categoryTotals.values.sum()
        if (totalAmount == 0.0) return

        // 2. Build PieEntry list
        val entries = categoryTotals.map { (category, total) ->
            PieEntry(total.toFloat(), category)
        }

        // 3. Pick colors cycling through chartColors list
        val colors = entries.mapIndexed { index, _ ->
            chartColors[(index + colorOffset) % chartColors.size]
        }

        // 4. Build dataset
        val dataSet = PieDataSet(entries, "").apply {
            this.colors = colors
            valueFormatter = PercentFormatter(chart)
            valueTextSize = 11f
            valueTextColor = Color.WHITE
            sliceSpace = 2f
        }

        // 5. Apply data to chart
        chart.data = PieData(dataSet)
        chart.centerText = CurrencyFormatter.formatShort(totalAmount)
        chart.setCenterTextSize(16f)
        chart.setCenterTextColor(resolveThemeColor())
        chart.invalidate()   // ← This refreshes the chart visually

        // 6. Build legend items for RecyclerView
        val legendItems = entries.mapIndexed { index, entry ->
            LegendItem(
                label = entry.label ?: "Other",
                amount = entry.value.toDouble(),
                percent = (entry.value / totalAmount * 100).toFloat(),
                color = colors[index]
            )
        }
        legendAdapter.setData(legendItems)
    }

    // ─────────────────────────────────────────────────────────
    // LINE CHART SETUP
    // ─────────────────────────────────────────────────────────
    private fun setupLineChart() {
        val textColor = resolveThemeColor()

        binding.lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(false)
            setPinchZoom(false)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                setDrawGridLines(false)
                setTextColor(this@ChartsActivity.resolveThemeColor())
                labelRotationAngle = -30f
            }

            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.parseColor("#22888888")
                setTextColor(this@ChartsActivity.resolveThemeColor())
                axisMinimum = 0f
            }

            axisRight.isEnabled = false

            legend.apply {
                isEnabled = false  // We drew our own legend in XML
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // LOAD LINE CHART — uses suspend queries (not LiveData)
    // so ALL 6 months load at once correctly
    // ─────────────────────────────────────────────────────────
    private fun loadLineChartData() {
        binding.pbLineChart.visibility = View.VISIBLE
        binding.lineChart.visibility = View.INVISIBLE

        // Run database queries on background thread
        CoroutineScope(Dispatchers.IO).launch {
            val months = DateUtils.getLast6Months()

            // For each of the last 6 months, get expense + income total
            val expenseEntries = mutableListOf<Entry>()
            val incomeEntries = mutableListOf<Entry>()
            val labels = mutableListOf<String>()

            months.forEachIndexed { index, (month, year) ->
                val expenseTotal = repository.getExpenseTotalForMonth(userId, month, year)
                val incomeTotal = repository.getIncomeTotalForMonth(userId, month, year)

                expenseEntries.add(Entry(index.toFloat(), expenseTotal.toFloat()))
                incomeEntries.add(Entry(index.toFloat(), incomeTotal.toFloat()))
                labels.add(DateUtils.formatMonthYear(month, year).take(3))
            }

            // Switch back to main thread to update UI
            withContext(Dispatchers.Main) {
                renderLineChart(expenseEntries, incomeEntries, labels)
                binding.pbLineChart.visibility = View.GONE
                binding.lineChart.visibility = View.VISIBLE
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // RENDER LINE CHART with two lines: income + expense
    // ─────────────────────────────────────────────────────────
    private fun renderLineChart(
        expenseEntries: List<Entry>,
        incomeEntries: List<Entry>,
        labels: List<String>
    ) {
        // Expense line (red)
        val expenseDataSet = LineDataSet(expenseEntries, "Expenses").apply {
            color = Color.parseColor("#EF4444")
            setCircleColor(Color.parseColor("#EF4444"))
            lineWidth = 2.5f
            circleRadius = 5f
            setDrawCircleHole(true)
            circleHoleRadius = 2.5f
            setDrawValues(true)
            valueTextSize = 9f
            valueTextColor = resolveThemeColor()
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = Color.parseColor("#EF4444")
            fillAlpha = 30
        }

        // Income line (green)
        val incomeDataSet = LineDataSet(incomeEntries, "Income").apply {
            color = Color.parseColor("#10B981")
            setCircleColor(Color.parseColor("#10B981"))
            lineWidth = 2.5f
            circleRadius = 5f
            setDrawCircleHole(true)
            circleHoleRadius = 2.5f
            setDrawValues(true)
            valueTextSize = 9f
            valueTextColor = resolveThemeColor()
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = Color.parseColor("#10B981")
            fillAlpha = 30
        }

        // Apply x-axis labels
        binding.lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.lineChart.xAxis.labelCount = labels.size

        // Apply both datasets
        binding.lineChart.data = LineData(incomeDataSet, expenseDataSet)
        binding.lineChart.animateXY(1000, 1000)
        binding.lineChart.invalidate()
    }

    // ─────────────────────────────────────────────────────────
    // Helper: get text color that works in both light and dark mode
    // ─────────────────────────────────────────────────────────
    private fun resolveThemeColor(): Int {
        val nightMode = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return if (nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            Color.parseColor("#F1F5F9")  // Light text for dark mode
        } else {
            Color.parseColor("#1E293B")  // Dark text for light mode
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up observers to prevent memory leaks
        expenseLiveData?.removeObservers(this)
        incomeLiveData?.removeObservers(this)
    }
}