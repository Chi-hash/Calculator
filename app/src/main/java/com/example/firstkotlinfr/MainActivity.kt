package com.example.firstkotlinfr

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function
import java.text.DecimalFormat
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.tan

class MainActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var solutionView: EditText  // Changed from TextView to EditText
    private lateinit var resultView: TextView
    private lateinit var historyRecyclerView: RecyclerView
    private lateinit var historyPanel: View
    private lateinit var historyAdapter: HistoryAdapter
    private val historyList = mutableListOf<Calculation>()

    private var currentExpression = ""
    private var currentResult = "0"
    private var lastInputWasOperator = false
    private var lastInputWasEquals = false
    private var isHistoryVisible = false
    private var openBracketsCount = 0
    private var cursorPosition = 0  // Track cursor position

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        solutionView = findViewById(R.id.solution_view)
        resultView = findViewById(R.id.result_view)
        historyRecyclerView = findViewById(R.id.history_recycler_view)
        historyPanel = findViewById(R.id.history_panel)

        historyAdapter = HistoryAdapter(historyList)
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyRecyclerView.adapter = historyAdapter

        // Set cursor to end when expression changes
        solutionView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                solutionView.setSelection(cursorPosition)
            }
        })

        // **BEGIN OF NECESSARY CHANGES**
        // Update the menu button's click listener to use the new toggleHistory function
        findViewById<MaterialButton>(R.id.menu_button).setOnClickListener {
            toggleHistory()
        }

        // Add close button listener for history panel
        findViewById<MaterialButton>(R.id.close_history_button).setOnClickListener {
            toggleHistory()
        }
        // **END OF NECESSARY CHANGES**

        setupButtonListeners()
    }

    private fun setupButtonListeners() {
        val buttonIds = listOf(
            // Numbers
            R.id.button_0, R.id.button_1, R.id.button_2, R.id.button_3,
            R.id.button_four, R.id.button_five, R.id.button_6, R.id.button_seven,
            R.id.button_eight, R.id.button_9, R.id.button_00,
            // Operators
            R.id.button_plus, R.id.button_minus, R.id.button_multiply, R.id.button_divide,
            // Special buttons
            R.id.button_dot, R.id.button_open_bracket, R.id.button_close_bracket,
            R.id.button_equals, R.id.button_c,
            // Scientific buttons
            R.id.button_sin, R.id.button_cos, R.id.button_tan, R.id.button_log,
            // History button - CHANGED ID to match XML
            R.id.menu_button,
            R.id.button_backspace // ADDED missing backspace button
        )

        buttonIds.forEach { id ->
            findViewById<MaterialButton>(id)?.setOnClickListener(this)
        }
    }

    override fun onClick(view: View) {
        val button = view as MaterialButton
        val buttonText = button.text.toString()

        when (view.id) {
            R.id.menu_button -> toggleHistory() // CHANGED to handle menu button click
            R.id.button_backspace -> handleBackspace() // ADDED backspace handling
            R.id.button_c -> clearAll()
            R.id.button_equals -> calculateResult()
            R.id.button_dot -> handleDecimal()
            R.id.button_open_bracket -> handleOpenBracket()
            R.id.button_close_bracket -> handleCloseBracket()
            R.id.button_sin -> handleScientificFunction("sin")
            R.id.button_cos -> handleScientificFunction("cos")
            R.id.button_tan -> handleScientificFunction("tan")
            R.id.button_log -> handleScientificFunction("log")
            else -> {
                if (isOperator(buttonText)) {
                    handleOperator(buttonText)
                } else {
                    handleNumber(buttonText)
                }
            }
        }

        updateDisplay()
    }

    private fun handleBackspace() {
        if (currentExpression.isEmpty()) return

        // Check if we're deleting a function
        val functions = listOf("sin(", "cos(", "tan(", "log(")
        for (func in functions) {
            if (currentExpression.endsWith(func)) {
                currentExpression = currentExpression.dropLast(func.length)
                openBracketsCount--
                updateDisplay()
                return
            }
        }

        // Check if we're deleting a bracket
        val lastChar = currentExpression.last()
        if (lastChar == '(') {
            openBracketsCount--
        } else if (lastChar == ')') {
            openBracketsCount++
        }

        // Regular backspace
        currentExpression = currentExpression.dropLast(1)

        // Update cursor position
        if (cursorPosition > 0) {
            cursorPosition--
        }

        // Clear result if expression is empty
        if (currentExpression.isEmpty()) {
            currentResult = "0"
        }
    }

    // **BEGIN OF NECESSARY CHANGES**
    private fun toggleHistory() {
        isHistoryVisible = !isHistoryVisible
        if (isHistoryVisible) {
            // Ensure starting state
            if (historyPanel.visibility != View.VISIBLE) {
                historyPanel.visibility = View.VISIBLE
            }
            val startWidth = historyPanel.width
                         val targetWidth = resources.displayMetrics.widthPixels

            val animator = ValueAnimator.ofInt(startWidth, targetWidth)
            animator.addUpdateListener { animation ->
                val animatedValue = animation.animatedValue as Int
                val layoutParams = historyPanel.layoutParams
                layoutParams.width = animatedValue
                historyPanel.layoutParams = layoutParams
            }
            animator.duration = 300
            animator.start()
        } else {
            val startWidth = historyPanel.width
            val animator = ValueAnimator.ofInt(startWidth, 0)
            animator.addUpdateListener { animation ->
                val animatedValue = animation.animatedValue as Int
                val layoutParams = historyPanel.layoutParams
                layoutParams.width = animatedValue
                historyPanel.layoutParams = layoutParams
            }
            animator.duration = 300
            animator.addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    historyPanel.visibility = View.GONE
                }
            })
            animator.start()
        }
    }
    // **END OF NECESSARY CHANGES**

    private fun handleNumber(number: String) {
        if (lastInputWasEquals) {
            currentExpression = ""
            lastInputWasEquals = false
            cursorPosition = 0
        }

        // Prevent leading zeros
        if (number == "0" && currentExpression.isEmpty()) return
        if (number == "00" && currentExpression.isEmpty()) return

        // Insert at cursor position
        currentExpression = currentExpression.substring(0, cursorPosition) + number +
                currentExpression.substring(cursorPosition)
        cursorPosition += number.length
        lastInputWasOperator = false
    }

    private fun handleOperator(operator: String) {
        if (lastInputWasEquals) {
            currentExpression = currentResult
            lastInputWasEquals = false
            cursorPosition = currentExpression.length
        }

        if (currentExpression.isNotEmpty() && !lastInputWasOperator) {
            val calcOperator = when (operator) {
                "×" -> "*"
                "÷" -> "/"
                else -> operator
            }

            currentExpression = currentExpression.substring(0, cursorPosition) + calcOperator +
                    currentExpression.substring(cursorPosition)
            cursorPosition += calcOperator.length
            lastInputWasOperator = true
        }
    }

    private fun handleDecimal() {
        if (lastInputWasEquals) {
            currentExpression = "0"
            lastInputWasEquals = false
            cursorPosition = 1
        }

        if (currentExpression.isEmpty()) {
            currentExpression = "0"
            cursorPosition = 1
        }

        // Check if current number already has a decimal point
        val parts = currentExpression.substring(0, cursorPosition).split("[+\\-*/()]".toRegex())
        val lastPart = parts.lastOrNull() ?: ""

        when {
            !lastPart.contains(".") && !lastInputWasOperator -> {
                currentExpression = currentExpression.substring(0, cursorPosition) + "." +
                        currentExpression.substring(cursorPosition)
                cursorPosition++
            }
            lastInputWasOperator || currentExpression.isEmpty() -> {
                currentExpression = currentExpression.substring(0, cursorPosition) + "0." +
                        currentExpression.substring(cursorPosition)
                cursorPosition += 2
            }
        }

        lastInputWasOperator = false
    }

    private fun handleOpenBracket() {
        if (lastInputWasEquals) {
            currentExpression = ""
            lastInputWasEquals = false
            cursorPosition = 0
        }

        currentExpression = currentExpression.substring(0, cursorPosition) + "(" +
                currentExpression.substring(cursorPosition)
        cursorPosition++
        openBracketsCount++
        lastInputWasOperator = true
    }

    private fun handleCloseBracket() {
        if (openBracketsCount > 0 && !lastInputWasOperator) {
            currentExpression = currentExpression.substring(0, cursorPosition) + ")" +
                    currentExpression.substring(cursorPosition)
            cursorPosition++
            openBracketsCount--
        }
    }

    private fun handleScientificFunction(function: String) {
        if (lastInputWasEquals) {
            currentExpression = ""
            lastInputWasEquals = false
            cursorPosition = 0
        }

        currentExpression = currentExpression.substring(0, cursorPosition) + "$function(" +
                currentExpression.substring(cursorPosition)
        cursorPosition += function.length + 1
        openBracketsCount++
        lastInputWasOperator = true
    }

    private fun calculateResult() {
        if (currentExpression.isEmpty()) return

        try {
            // Close all open brackets
            while (openBracketsCount > 0) {
                currentExpression += ")"
                openBracketsCount--
            }

            // Clean expression for calculation
            val cleanExpression = currentExpression
                .replace("×", "*")
                .replace("÷", "/")
                .replace(Regex("[+\\-*/]+$"), "")

            // Define scientific functions
            val sinFunction = object : Function("sin", 1) {
                override fun apply(vararg args: Double): Double {
                    return sin(Math.toRadians(args[0]))
                }
            }

            val cosFunction = object : Function("cos", 1) {
                override fun apply(vararg args: Double): Double {
                    return cos(Math.toRadians(args[0]))
                }
            }

            val tanFunction = object : Function("tan", 1) {
                override fun apply(vararg args: Double): Double {
                    val degrees = args[0]
                    // Handle tan(90), tan(270), etc.
                    return if ((degrees % 90 == 0.0) && (degrees % 180 != 0.0)) {
                        Double.NaN
                    } else {
                        tan(Math.toRadians(degrees))
                    }
                }
            }

            val logFunction = object : Function("log", 1) {
                override fun apply(vararg args: Double): Double {
                    return if (args[0] > 0) log10(args[0]) else Double.NaN
                }
            }

            // Evaluate expression
            val expression = ExpressionBuilder(cleanExpression)
                .functions(sinFunction, cosFunction, tanFunction, logFunction)
                .build()

            val result = expression.evaluate()

            // Format result
            currentResult = when {
                result.isNaN() -> "Error"
                result.isInfinite() -> "Error"
                else -> {
                    val df = DecimalFormat("#.##########")
                    val formatted = df.format(result)
                    if (formatted.endsWith(".0")) {
                        formatted.substring(0, formatted.length - 2)
                    } else {
                        formatted
                    }
                }
            }

            // Add to history
            historyList.add(Calculation(
                currentExpression.replace("*", "×").replace("/", "÷"),
                currentResult
            ))
            historyAdapter.notifyItemInserted(historyList.size - 1)
            historyRecyclerView.scrollToPosition(historyList.size - 1)

            lastInputWasEquals = true
            lastInputWasOperator = false
            cursorPosition = currentExpression.length

        } catch (e: Exception) {
            currentResult = "Error"
            currentExpression = ""
            openBracketsCount = 0
            cursorPosition = 0
        }
    }

    private fun clearAll() {
        currentExpression = ""
        currentResult = "0"
        lastInputWasOperator = false
        lastInputWasEquals = false
        openBracketsCount = 0
        cursorPosition = 0
    }

    private fun isOperator(text: String): Boolean {
        return text in listOf("+", "-", "×", "÷")
    }

    private fun updateDisplay() {
        solutionView.setText(currentExpression.replace("*", "×").replace("/", "÷"))
        resultView.text = currentResult
        solutionView.setSelection(cursorPosition)
    }
}

// Data class to represent a single calculation in the history
data class Calculation(val expression: String, val result: String)

// Adapter for the RecyclerView to display the history
class HistoryAdapter(private val calculations: MutableList<Calculation>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val expressionText: TextView = itemView.findViewById(R.id.expression_text)
        val resultText: TextView = itemView.findViewById(R.id.result_text)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.history_item, parent, false)
        return ViewHolder(view)
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val calc = calculations[position]
        holder.expressionText.text = calc.expression
        holder.resultText.text = "= ${calc.result}"
    }

    override fun getItemCount(): Int = calculations.size
}