package com.example.homebudget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

private val OPERATOR_CHARS = setOf('+', '-', 'x', '÷', '%')

private class CalcErrorException : Exception()
private class DivByZeroException : Exception()

private sealed interface CalcNode {
    data class Number(val value: Double) : CalcNode
    data class Binary(val op: Char, val left: CalcNode, val right: CalcNode) : CalcNode
}

private class CalcParser(private val input: String) {
    private var index = 0

    fun parse(): CalcNode {
        val result = parseExpression()
        if (index != input.length) throw CalcErrorException()
        return result
    }

    private fun parseExpression(): CalcNode {
        var node = parseTerm()
        while (index < input.length && (input[index] == '+' || input[index] == '-')) {
            val op = input[index]
            index++
            node = CalcNode.Binary(op, node, parseTerm())
        }
        return node
    }

    private fun parseTerm(): CalcNode {
        var node = parseFactor()
        while (index < input.length && (input[index] == 'x' || input[index] == '÷' || input[index] == '/')) {
            val op = if (input[index] == 'x') '*' else '/'
            index++
            node = CalcNode.Binary(op, node, parseFactor())
        }
        return node
    }

    private fun parseFactor(): CalcNode {
        if (index < input.length && input[index] == '(') {
            index++
            val node = parseExpression()
            if (index >= input.length || input[index] != ')') throw CalcErrorException()
            index++
            return node
        }
        val start = index
        while (index < input.length && (input[index].isDigit() || input[index] == '.')) index++
        if (start == index) throw CalcErrorException()
        val value = input.substring(start, index).toDoubleOrNull() ?: throw CalcErrorException()
        return CalcNode.Number(value)
    }
}

private fun evaluate(node: CalcNode): Double = when (node) {
    is CalcNode.Number -> node.value
    is CalcNode.Binary -> when (node.op) {
        '+' -> evaluate(node.left) + evaluate(node.right)
        '-' -> evaluate(node.left) - evaluate(node.right)
        '*' -> evaluate(node.left) * evaluate(node.right)
        '/' -> {
            val right = evaluate(node.right)
            if (right == 0.0) throw DivByZeroException()
            evaluate(node.left) / right
        }
        else -> throw CalcErrorException()
    }
}

private fun formatResult(value: Double): String {
    val result = BigDecimal.valueOf(value).setScale(8, BigDecimal.ROUND_HALF_UP).toPlainString()
    return if (result.contains('.')) result.trimEnd('0').trimEnd('.') else result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(onBack: () -> Unit) {
    val expression = remember { mutableStateOf("") }
    val entry = remember { mutableStateOf("") }
    val errorMsg = remember { mutableStateOf<String?>(null) }
    val justEvaluated = remember { mutableStateOf(false) }

    // "10." -> "10"
    fun cleanEntry(text: String): String =
        if (text.length > 1 && text.endsWith(".")) text.dropLast(1) else text

    fun startFreshIfNeeded() {
        if (justEvaluated.value) {
            expression.value = ""
            entry.value = ""
            justEvaluated.value = false
        }
    }

    fun onDigit(d: Char) {
        startFreshIfNeeded()
        val current = entry.value
        entry.value = if (current == "0") d.toString() else current + d
        errorMsg.value = null
    }

    fun onDot() {
        startFreshIfNeeded()
        val current = entry.value
        entry.value = when {
            current.isEmpty() -> "0."
            current.contains('.') -> current
            else -> current + "."
        }
        errorMsg.value = null
    }

    fun onOperator(op: Char) {
        if (justEvaluated.value) justEvaluated.value = false
        val expr = expression.value
        val current = entry.value
        if (current.isNotEmpty()) {
            val committed = cleanEntry(current)
            expression.value = if (expr.isEmpty()) "$committed $op" else "$expr $committed $op"
            entry.value = ""
            errorMsg.value = null
            return
        }
        if (expr.isEmpty()) return
        val last = expr.substringAfterLast(' ')
        expression.value = if (last.length == 1 && last[0] in OPERATOR_CHARS) {
            expr.substringBeforeLast(' ') + " $op"
        } else {
            "$expr $op"
        }
        errorMsg.value = null
    }

    fun onPercent() {
        val current = entry.value
        if (current.isEmpty()) return
        val value = current.toDoubleOrNull() ?: return
        val tokens = expression.value.trim().split(' ').filter { it.isNotEmpty() }
        val operatorIndex = tokens.indexOfLast { it.length == 1 && it[0] in OPERATOR_CHARS }
        val operator = if (operatorIndex >= 0) tokens[operatorIndex][0] else null
        val base = if (operatorIndex > 0) tokens[operatorIndex - 1].toDoubleOrNull() else null
        val percentValue = if (base != null && (operator == '+' || operator == '-')) {
            base * value / 100.0
        } else {
            value / 100.0
        }
        entry.value = formatResult(percentValue)
        errorMsg.value = null
    }

    fun onBackspace() {
        errorMsg.value = null
        if (justEvaluated.value) {
            expression.value = ""
            entry.value = ""
            justEvaluated.value = false
            return
        }
        val current = entry.value
        if (current.isNotEmpty()) {
            entry.value = current.dropLast(1)
            return
        }
        val expr = expression.value
        if (expr.isNotEmpty()) {
            val index = expr.lastIndexOf(' ')
            expression.value = if (index < 0) "" else expr.substring(0, index)
        }
    }

    fun onClear() {
        expression.value = ""
        entry.value = ""
        errorMsg.value = null
        justEvaluated.value = false
    }

    fun onEquals() {
        var expr = expression.value
        val current = entry.value
        if (current.isNotEmpty()) {
            val committed = cleanEntry(current)
            expr = if (expr.isEmpty()) committed else "$expr $committed"
        }
        val tokens = expr.trim().split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return
        val lastToken = tokens.last()
        val toEvaluate = if (lastToken.length == 1 && lastToken[0] in OPERATOR_CHARS) {
            tokens.dropLast(1)
        } else {
            tokens
        }
        if (toEvaluate.isEmpty()) return
        val input = toEvaluate.joinToString("").replace("%", "/100")
        try {
            val value = evaluate(CalcParser(input).parse())
            expression.value = formatResult(value)
            entry.value = ""
            justEvaluated.value = true
            errorMsg.value = null
        } catch (e: DivByZeroException) {
            errorMsg.value = "Cannot divide by zero"
        } catch (e: Exception) {
            errorMsg.value = "Wrong format"
        }
    }

    val bigText = when {
        expression.value.isBlank() && entry.value.isBlank() -> "0"
        expression.value.isBlank() -> entry.value
        entry.value.isBlank() -> expression.value
        else -> "${expression.value} ${entry.value}"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calculator", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Display: the whole input on one line
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = bigText,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg.value?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }

            // Keypad
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left part: 3 columns, 5 rows
                Column(
                    modifier = Modifier
                        .weight(3f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcButton("C", Modifier.weight(1f)) { onClear() }
                        CalcButton("÷", Modifier.weight(1f), fontSize = 28.sp) { onOperator('÷') }
                        CalcButton("×", Modifier.weight(1f), fontSize = 28.sp) { onOperator('x') }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcButton("7", Modifier.weight(1f)) { onDigit('7') }
                        CalcButton("8", Modifier.weight(1f)) { onDigit('8') }
                        CalcButton("9", Modifier.weight(1f)) { onDigit('9') }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcButton("4", Modifier.weight(1f)) { onDigit('4') }
                        CalcButton("5", Modifier.weight(1f)) { onDigit('5') }
                        CalcButton("6", Modifier.weight(1f)) { onDigit('6') }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcButton("1", Modifier.weight(1f)) { onDigit('1') }
                        CalcButton("2", Modifier.weight(1f)) { onDigit('2') }
                        CalcButton("3", Modifier.weight(1f)) { onDigit('3') }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcButton("%", Modifier.weight(1f), fontSize = 28.sp) { onPercent() }
                        CalcButton("0", Modifier.weight(1f)) { onDigit('0') }
                        CalcButton(".", Modifier.weight(1f)) { onDot() }
                    }
                }

                // Right part: 1 column, tall equals button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalcButton("⌫", Modifier.fillMaxWidth().weight(1f), fontSize = 22.sp) { onBackspace() }
                    CalcButton("−", Modifier.fillMaxWidth().weight(1f), fontSize = 28.sp) { onOperator('-') }
                    CalcButton("+", Modifier.fillMaxWidth().weight(1f), fontSize = 28.sp) { onOperator('+') }
                    CalcButton(
                        "=",
                        Modifier.fillMaxWidth().weight(2f),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    ) { onEquals() }
                }
            }
        }
    }
}

@Composable
private fun CalcButton(
    label: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 26.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = null,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(label, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1)
    }
}
