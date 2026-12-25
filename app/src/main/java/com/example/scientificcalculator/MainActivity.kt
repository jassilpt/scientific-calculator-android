package com.example.scientificcalculator

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    private data class CalcState(
        val expression: String,
        val justEvaluated: Boolean,
        val history: List<String>
    )

    private lateinit var rootLayout: LinearLayout
    private lateinit var tvMode: TextView
    private lateinit var tvExpression: TextView
    private lateinit var historyScroll: ScrollView
    private lateinit var historyContainer: LinearLayout
    private lateinit var displayDivider: View
    private lateinit var sciPanel: LinearLayout

    private lateinit var btnUndo: Button
    private lateinit var btnClearHistory: Button
    private lateinit var btnBackspace: Button
    private lateinit var switchSci: Button
    private lateinit var switchAngle: Button
    private lateinit var switchTheme: Button

    private val numberButtons = mutableListOf<Button>()
    private val utilButtons = mutableListOf<Button>()
    private val sciButtons = mutableListOf<Button>()

    private var expression = StringBuilder()
    private val historyItems = mutableListOf<String>()
    private val undoStack = ArrayDeque<CalcState>()

    private var isDegreeMode = true
    private var isLightTheme = false
    private var isSciVisible = true
    private var justEvaluated = false
    private var confirmClearHistory = false

    private val formatter = DecimalFormat("#.##########")
    private val operators = setOf("+", "−", "×", "÷", "%", "^", "!")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootLayout = findViewById(R.id.rootLayout)
        tvMode = findViewById(R.id.tvMode)
        tvExpression = findViewById(R.id.tvExpression)
        historyScroll = findViewById(R.id.historyScroll)
        historyContainer = findViewById(R.id.historyContainer)
        displayDivider = findViewById(R.id.displayDivider)
        sciPanel = findViewById(R.id.sciPanel)

        btnUndo = findViewById(R.id.btnUndo)
        btnClearHistory = findViewById(R.id.btnClearHistory)
        btnBackspace = findViewById(R.id.btnBackspace)
        switchSci = findViewById(R.id.switchSci)
        switchAngle = findViewById(R.id.switchAngle)
        switchTheme = findViewById(R.id.switchTheme)

        listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9, R.id.btnDot
        ).forEach { numberButtons.add(findViewById(it)) }

        listOf(R.id.btnBackspace, R.id.btnPercent).forEach { utilButtons.add(findViewById(it)) }

        val allMainButtons = listOf(
            R.id.btnClear, R.id.btnBackspace, R.id.btnPercent, R.id.btnDivide,
            R.id.btn7, R.id.btn8, R.id.btn9, R.id.btnMultiply,
            R.id.btn4, R.id.btn5, R.id.btn6, R.id.btnSubtract,
            R.id.btn1, R.id.btn2, R.id.btn3, R.id.btnAdd,
            R.id.btn0, R.id.btnDot, R.id.btnEquals
        ).map { findViewById<Button>(it) }

        listOf(
            R.id.btnSin, R.id.btnCos, R.id.btnTan, R.id.btnLog, R.id.btnLn,
            R.id.btnOpenParen, R.id.btnCloseParen, R.id.btnSqrt, R.id.btnPower, R.id.btnFactorial,
            R.id.btnPi, R.id.btnE, R.id.btnAsin, R.id.btnAcos, R.id.btnAtan
        ).forEach { sciButtons.add(findViewById(it)) }

        switchSci.setOnClickListener {
            if (confirmClearHistory) setConfirmClear(false)
            isSciVisible = !isSciVisible
            sciPanel.visibility = if (isSciVisible) View.VISIBLE else View.GONE
            switchSci.text = if (isSciVisible) "SCI: ON" else "SCI: OFF"
            val heightDp = if (isSciVisible) 56 else 74
            val textSp = if (isSciVisible) 18f else 22f
            val heightPx = (heightDp * resources.displayMetrics.density).toInt()
            allMainButtons.forEach { btn ->
                btn.layoutParams = btn.layoutParams.apply { height = heightPx }
                btn.textSize = textSp
            }
        }

        switchAngle.setOnClickListener {
            if (confirmClearHistory) setConfirmClear(false)
            isDegreeMode = !isDegreeMode
            val label = if (isDegreeMode) "DEG" else "RAD"
            tvMode.text = label
            switchAngle.text = label
        }

        switchTheme.setOnClickListener {
            if (confirmClearHistory) setConfirmClear(false)
            isLightTheme = !isLightTheme
            switchTheme.text = if (isLightTheme) "Light" else "Dark"
            applyTheme()
        }

        btnUndo.setOnClickListener {
            if (confirmClearHistory) {
                setConfirmClear(false)
                return@setOnClickListener
            }
            if (undoStack.isEmpty()) return@setOnClickListener
            val prev = undoStack.removeLast()
            expression = StringBuilder(prev.expression)
            justEvaluated = prev.justEvaluated
            historyItems.clear()
            historyItems.addAll(prev.history)
            renderHistory()
            updateDisplay()
        }

        btnClearHistory.setOnClickListener {
            if (historyItems.isEmpty()) return@setOnClickListener
            setConfirmClear(!confirmClearHistory)
        }

        val appendMap = mapOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2",
            R.id.btn3 to "3", R.id.btn4 to "4", R.id.btn5 to "5",
            R.id.btn6 to "6", R.id.btn7 to "7", R.id.btn8 to "8",
            R.id.btn9 to "9", R.id.btnDot to ".",
            R.id.btnAdd to "+", R.id.btnSubtract to "−",
            R.id.btnMultiply to "×", R.id.btnDivide to "÷",
            R.id.btnPercent to "%", R.id.btnPower to "^",
            R.id.btnFactorial to "!", R.id.btnOpenParen to "(",
            R.id.btnCloseParen to ")", R.id.btnPi to "π", R.id.btnE to "e",
            R.id.btnSin to "sin(", R.id.btnCos to "cos(", R.id.btnTan to "tan(",
            R.id.btnAsin to "asin(", R.id.btnAcos to "acos(", R.id.btnAtan to "atan(",
            R.id.btnLog to "log(", R.id.btnLn to "ln(", R.id.btnSqrt to "√("
        )

        appendMap.forEach { (id, token) ->
            findViewById<Button>(id).setOnClickListener {
                if (confirmClearHistory) setConfirmClear(false)
                if (token == "." && !justEvaluated) {
                    val lastNum = expression.toString().split(Regex("[^0-9.]")).lastOrNull().orEmpty()
                    if (lastNum.contains(".")) return@setOnClickListener
                }
                saveState()
                if (justEvaluated) {
                    if (!operators.contains(token)) {
                        expression.clear()
                    }
                    justEvaluated = false
                }
                expression.append(token)
                updateDisplay()
            }
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            if (confirmClearHistory) {
                setConfirmClear(false)
                return@setOnClickListener
            }
            if (expression.isEmpty() && !justEvaluated) return@setOnClickListener
            saveState()
            expression.clear()
            justEvaluated = false
            updateDisplay()
        }

        btnBackspace.setOnClickListener {
            if (confirmClearHistory) {
                saveState()
                historyItems.clear()
                renderHistory()
                setConfirmClear(false)
                return@setOnClickListener
            }
            if (expression.isEmpty()) return@setOnClickListener
            saveState()
            expression.deleteCharAt(expression.length - 1)
            updateDisplay()
        }

        findViewById<Button>(R.id.btnEquals).setOnClickListener {
            if (confirmClearHistory) setConfirmClear(false)
            val expr = expression.toString()
            if (expr.isBlank()) return@setOnClickListener
            saveState()
            try {
                val result = ScientificCalculatorEngine.evaluate(expr, isDegreeMode)
                val formatted = if (result.isNaN() || result.isInfinite()) {
                    "Error"
                } else {
                    formatter.format(result)
                }
                historyItems.add("$expr = $formatted")
                renderHistory()
                if (formatted == "Error") {
                    expression.clear()
                    justEvaluated = false
                } else {
                    expression = StringBuilder(formatted)
                    justEvaluated = true
                }
                updateDisplay()
            } catch (e: Exception) {
                historyItems.add("$expr = Error")
                renderHistory()
                expression.clear()
                justEvaluated = false
                updateDisplay()
            }
        }
    }

    private fun saveState() {
        undoStack.addLast(CalcState(expression.toString(), justEvaluated, historyItems.toList()))
        if (undoStack.size > 50) undoStack.removeFirst()
    }

    private fun updateDisplay() {
        tvExpression.text = if (expression.isEmpty()) "0" else expression.toString()
    }

    private fun renderHistory() {
        historyContainer.removeAllViews()
        val textColor = ContextCompat.getColor(
            this,
            if (isLightTheme) R.color.text_secondary_light else R.color.text_secondary
        )
        historyItems.forEach { entry ->
            val tv = TextView(this).apply {
                text = entry
                textSize = 14f
                setTextColor(textColor)
                gravity = Gravity.END
                setPadding(0, 2, 0, 2)
            }
            historyContainer.addView(tv)
        }
        historyScroll.post { historyScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun setConfirmClear(active: Boolean) {
        confirmClearHistory = active
        btnClearHistory.text = if (active) "Tap ⌫" else "Clear History"
        val bgColor = when {
            active -> ContextCompat.getColor(this, R.color.confirm_red)
            isLightTheme -> ContextCompat.getColor(this, R.color.btn_util_light)
            else -> ContextCompat.getColor(this, R.color.surface_dark)
        }
        val textColor = when {
            active -> ContextCompat.getColor(this, R.color.white)
            isLightTheme -> ContextCompat.getColor(this, R.color.text_primary_light)
            else -> ContextCompat.getColor(this, R.color.text_primary)
        }
        btnBackspace.backgroundTintList = ColorStateList.valueOf(bgColor)
        btnBackspace.setTextColor(textColor)
    }

    private fun applyTheme() {
        val bg = ContextCompat.getColor(this, if (isLightTheme) R.color.bg_light else R.color.bg_dark)
        val surface = ContextCompat.getColor(this, if (isLightTheme) R.color.surface_light else R.color.surface_dark)
        val numBg = ContextCompat.getColor(this, if (isLightTheme) R.color.btn_number_light else R.color.btn_number)
        val utilBg = ContextCompat.getColor(this, if (isLightTheme) R.color.btn_util_light else R.color.surface_dark)
        val primaryText = ContextCompat.getColor(this, if (isLightTheme) R.color.text_primary_light else R.color.text_primary)
        val secondaryText = ContextCompat.getColor(this, if (isLightTheme) R.color.text_secondary_light else R.color.text_secondary)
        val divider = ContextCompat.getColor(this, if (isLightTheme) R.color.divider_light else R.color.divider_dark)

        rootLayout.setBackgroundColor(bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        displayDivider.setBackgroundColor(divider)
        tvExpression.setTextColor(primaryText)

        listOf(btnUndo, btnClearHistory, switchSci, switchAngle, switchTheme).forEach {
            it.backgroundTintList = ColorStateList.valueOf(surface)
        }
        btnUndo.setTextColor(primaryText)
        btnClearHistory.setTextColor(primaryText)
        switchTheme.setTextColor(primaryText)

        numberButtons.forEach {
            it.backgroundTintList = ColorStateList.valueOf(numBg)
            it.setTextColor(primaryText)
        }
        utilButtons.forEach {
            it.backgroundTintList = ColorStateList.valueOf(utilBg)
            it.setTextColor(primaryText)
        }
        sciButtons.forEach {
            it.backgroundTintList = ColorStateList.valueOf(surface)
            it.setTextColor(secondaryText)
        }

        if (confirmClearHistory) setConfirmClear(true)
        renderHistory()
    }
}
