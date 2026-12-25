package com.example.scientificcalculator

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    private lateinit var tvMode: TextView
    private lateinit var tvExpression: TextView
    private lateinit var tvResult: TextView

    private var expression = StringBuilder()
    private var isDegreeMode = true
    private val formatter = DecimalFormat("#.##########")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvMode = findViewById(R.id.tvMode)
        tvExpression = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)

        findViewById<TextView>(R.id.btnToggleMode).setOnClickListener {
            isDegreeMode = !isDegreeMode
            tvMode.text = if (isDegreeMode) "DEG" else "RAD"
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
                expression.append(token)
                tvExpression.text = expression.toString()
            }
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            expression.clear()
            tvExpression.text = ""
            tvResult.text = "0"
        }

        findViewById<Button>(R.id.btnBackspace).setOnClickListener {
            if (expression.isNotEmpty()) {
                expression.deleteCharAt(expression.length - 1)
                tvExpression.text = expression.toString()
            }
        }

        findViewById<Button>(R.id.btnEquals).setOnClickListener {
            val expr = expression.toString()
            if (expr.isBlank()) return@setOnClickListener
            try {
                val result = ScientificCalculatorEngine.evaluate(expr, isDegreeMode)
                tvResult.text = if (result.isNaN() || result.isInfinite()) {
                    "Error"
                } else {
                    formatter.format(result)
                }
            } catch (e: Exception) {
                tvResult.text = "Error"
            }
        }
    }
}
