package com.example.calculator

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.math.*

class MainActivity : AppCompatActivity() {

    private lateinit var tvFormula: TextView
    private lateinit var tvResult: TextView
    private var formulaText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvFormula = findViewById(R.id.tvFormula)
        tvResult = findViewById(R.id.tvResult)

        // Core inputs list configuration (Replaced btnE with btnMatrix mapping)
        val inputButtons = listOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2", R.id.btn3 to "3",
            R.id.btn4 to "4", R.id.btn5 to "5", R.id.btn6 to "6", R.id.btn7 to "7",
            R.id.btn8 to "8", R.id.btn9 to "9", R.id.btnDot to ".", R.id.btnAdd to "+",
            R.id.btnSub to "-", R.id.btnMul to "*", R.id.btnDiv to "/", R.id.btnExp to "^",
            R.id.btnOpenBrac to "(", R.id.btnCloseBrac to ")", R.id.btnPi to "π"
        )
        for ((id, token) in inputButtons) {
            findViewById<Button>(id).setOnClickListener {
                formulaText += token
                tvFormula.text = formulaText
            }
        }

        // Functional parameters configurations
        val functionalButtons = listOf(
            R.id.btnSin to "sin(", R.id.btnCos to "cos(", R.id.btnTan to "tan(",
            R.id.btnLog to "log(", R.id.btnLn to "ln(", R.id.btnRoot to "✓("
        )
        for ((id, token) in functionalButtons) {
            findViewById<Button>(id).setOnClickListener {
                formulaText += token
                tvFormula.text = formulaText
            }
        }

        // Initialize Matrix Mode window interface
        findViewById<Button>(R.id.btnMatrix).setOnClickListener {
            showMatrixDialog()
        }

        // Clear controls
        findViewById<Button>(R.id.btnAC).setOnClickListener {
            formulaText = ""
            tvFormula.text = ""
            tvResult.text = "0"
        }

        findViewById<Button>(R.id.btnDel).setOnClickListener {
            if (formulaText.isNotEmpty()) {
                formulaText = when {
                    formulaText.endsWith("sin(") -> formulaText.dropLast(4)
                    formulaText.endsWith("cos(") -> formulaText.dropLast(4)
                    formulaText.endsWith("tan(") -> formulaText.dropLast(4)
                    formulaText.endsWith("log(") -> formulaText.dropLast(4)
                    formulaText.endsWith("✓(")   -> formulaText.dropLast(2)
                    formulaText.endsWith("ln(")  -> formulaText.dropLast(3)
                    else -> formulaText.dropLast(1)
                }
                tvFormula.text = formulaText
            }
        }

        findViewById<Button>(R.id.btnEqual).setOnClickListener {
            if (formulaText.isNotEmpty()) {
                try {
                    val result = evaluateExpression(formulaText)
                    tvResult.text = formatResult(result)
                } catch (e: Exception) {
                    tvResult.text = "Error"
                }
            }
        }
    }

    // Opens up the 2x2 Matrix interface over your active dashboard layout
    private fun showMatrixDialog() {
        val builder = AlertDialog.Builder(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_matrix, null)
        builder.setView(view)

        val matA = view.findViewById<EditText>(R.id.matA)
        val matB = view.findViewById<EditText>(R.id.matB)
        val matC = view.findViewById<EditText>(R.id.matC)
        val matD = view.findViewById<EditText>(R.id.matD)
        val tvMatrixResult = view.findViewById<TextView>(R.id.tvMatrixResult)

        // Helper function to read safe inputs from inputs grid
        fun getMatrixValues(): DoubleArray? {
            val a = matA.text.toString().toDoubleOrNull() ?: 0.0
            val b = matB.text.toString().toDoubleOrNull() ?: 0.0
            val c = matC.text.toString().toDoubleOrNull() ?: 0.0
            val d = matD.text.toString().toDoubleOrNull() ?: 0.0
            return doubleArrayOf(a, b, c, d)
        }

        // Determinant Processing logic: det = (ad - bc)
        view.findViewById<Button>(R.id.btnDet).setOnClickListener {
            val vals = getMatrixValues() ?: return@setOnClickListener
            val det = (vals[0] * vals[3]) - (vals[1] * vals[2])
            tvMatrixResult.text = "Determinant = ${formatResult(det)}"
        }

        // Inverse Processing logic: swap (a,d), negate (b,c), divide by determinant
        view.findViewById<Button>(R.id.btnInverse).setOnClickListener {
            val vals = getMatrixValues() ?: return@setOnClickListener
            val det = (vals[0] * vals[3]) - (vals[1] * vals[2])
            if (det == 0.0) {
                tvMatrixResult.text = "No Inverse (Det = 0)"
            } else {
                val invA = vals[3] / det
                val invB = -vals[1] / det
                val invC = -vals[2] / det
                val invD = vals[0] / det
                tvMatrixResult.text = String.format(
                    Locale.US,
                    "Inverse Matrix:\n[ %s , %s ]\n[ %s , %s ]",
                    formatResult(invA), formatResult(invB), formatResult(invC), formatResult(invD)
                )
            }
        }

        builder.setPositiveButton("Close", null)
        builder.show()
    }

    // Mathematical String Parser Engine
    private fun evaluateExpression(str: String): Double {
        val sanitized = str.replace("π", PI.toString())
            .replace("÷", "/")
            .replace("×", "*")

        return object {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < sanitized.length) sanitized[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < sanitized.length) throw RuntimeException("Unexpected character")
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm()
                    else if (eat('-'.code)) x -= parseTerm()
                    else return x
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor()
                    else if (eat('/'.code)) x /= parseFactor()
                    else return x
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return +parseFactor()
                if (eat('-'.code)) return -parseFactor()

                var x: Double
                val startPos = this.pos
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                    while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                    x = sanitized.substring(startPos, this.pos).toDouble()
                } else if (ch >= 'a'.code && ch <= 'z'.code || ch == '✓'.code) {
                    while (ch >= 'a'.code && ch <= 'z'.code || ch == '✓'.code) nextChar()
                    val func = sanitized.substring(startPos, this.pos)
                    x = parseFactor()
                    x = when (func) {
                        "sin" -> sin(Math.toRadians(x))
                        "cos" -> cos(Math.toRadians(x))
                        "tan" -> tan(Math.toRadians(x))
                        "log" -> log10(x)
                        "ln" -> ln(x)
                        "✓" -> sqrt(x)
                        else -> throw RuntimeException("Unknown function")
                    }
                } else {
                    throw RuntimeException("Unexpected character")
                }

                if (eat('^'.code)) x = x.pow(parseFactor())
                return x
            }
        }.parse()
    }

    private fun formatResult(result: Double): String {
        return if (result.isNaN() || result.isInfinite()) {
            "Error"
        } else if (result % 1 == 0.0) {
            result.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        }
    }
}