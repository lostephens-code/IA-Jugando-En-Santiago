package com.ejemplos.bars.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ejemplos.bars.ui.theme.BarsTheme

/** Dibuja un QR L para códigos SCL cortos creados por el administrador. */
@Composable
fun QrCodeView(code: String, modifier: Modifier = Modifier) {
    val modules = remember(code) { encodeQr(code) }
    Box(modifier.aspectRatio(1f).background(Color.White, RoundedCornerShape(10.dp)).padding(8.dp)) {
        Canvas(Modifier.matchParentSize()) {
            val cell = size.width / modules.size
            modules.forEachIndexed { y, row ->
                row.forEachIndexed { x, dark ->
                    if (dark) drawRect(Color.Black, Offset(x * cell, y * cell), androidx.compose.ui.geometry.Size(cell, cell))
                }
            }
        }
    }
}

/** Codificador QR byte-mode versión 1-L o 2-L con máscara 0. */
private fun encodeQr(text: String): List<List<Boolean>> {
    val bytes = text.toByteArray(Charsets.UTF_8)
    require(bytes.size <= 32) { "El código QR admite hasta 32 bytes." }
    val version = if (bytes.size <= 17) 1 else 2
    val cantidadDatos = if (version == 1) 19 else 34
    val cantidadEcc = if (version == 1) 7 else 10
    val data = mutableListOf<Int>()
    fun appendBits(value: Int, length: Int) { for (bit in length - 1 downTo 0) data += (value shr bit) and 1 }
    appendBits(0b0100, 4) // Modo byte.
    appendBits(bytes.size, 8)
    bytes.forEach { appendBits(it.toInt() and 0xFF, 8) }
    repeat(minOf(4, cantidadDatos * 8 - data.size)) { data += 0 }
    while (data.size % 8 != 0) data += 0
    val codewords = data.chunked(8).map { bits -> bits.fold(0) { acc, bit -> (acc shl 1) or bit } }.toMutableList()
    var pad = 0
    while (codewords.size < cantidadDatos) codewords += if (pad++ % 2 == 0) 0xEC else 0x11
    val ecc = reedSolomon(codewords, cantidadEcc)
    val stream = (codewords + ecc).flatMap { value -> (7 downTo 0).map { (value shr it) and 1 } }

    val size = 17 + 4 * version
    val matrix = Array(size) { BooleanArray(size) }
    val reserved = Array(size) { BooleanArray(size) }
    fun setFunction(x: Int, y: Int, dark: Boolean) {
        if (x in 0 until size && y in 0 until size) {
            matrix[y][x] = dark
            reserved[y][x] = true
        }
    }
    fun finder(left: Int, top: Int) {
        for (dy in -1..7) for (dx in -1..7) {
            val x = left + dx
            val y = top + dy
            if (x in 0 until size && y in 0 until size) {
                val inside = dx in 0..6 && dy in 0..6
                val dark = inside && (dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx in 2..4 && dy in 2..4))
                setFunction(x, y, dark)
            }
        }
    }
    finder(0, 0); finder(size - 7, 0); finder(0, size - 7)
    for (i in 8 until size - 8) {
        setFunction(i, 6, i % 2 == 0)
        setFunction(6, i, i % 2 == 0)
    }
    if (version == 2) {
        // El segundo tamaño de QR usa un patrón de alineación central.
        for (dy in -2..2) for (dx in -2..2) {
            val dark = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1
            setFunction(18 + dx, 18 + dy, dark)
        }
    }

    var streamIndex = 0
    var right = size - 1
    while (right >= 1) {
        if (right == 6) right--
        val upward = ((right + 1) and 2) == 0
        for (vertical in 0 until size) {
            val y = if (upward) size - 1 - vertical else vertical
            for (offset in 0..1) {
                val x = right - offset
                if (!reserved[y][x]) {
                    val source = if (streamIndex < stream.size) stream[streamIndex++] == 1 else false
                    matrix[y][x] = source xor ((x + y) % 2 == 0)
                }
            }
        }
        right -= 2
    }
    placeFormatBits(matrix, reserved)
    return matrix.map { it.toList() }
}

/** Calcula los siete bytes Reed-Solomon que protegen el contenido del código. */
private fun reedSolomon(message: List<Int>, degree: Int): List<Int> {
    fun multiply(aValue: Int, bValue: Int): Int {
        var a = aValue
        var b = bValue
        var result = 0
        repeat(8) {
            if (b and 1 != 0) result = result xor a
            val high = a and 0x80
            a = (a shl 1) and 0xFF
            if (high != 0) a = a xor 0x1D
            b = b shr 1
        }
        return result
    }
    var generator = listOf(1)
    var root = 1
    repeat(degree) {
        val next = MutableList(generator.size + 1) { 0 }
        generator.forEachIndexed { index, coefficient ->
            next[index] = next[index] xor coefficient
            next[index + 1] = next[index + 1] xor multiply(coefficient, root)
        }
        generator = next
        root = multiply(root, 2)
    }
    val remainder = (message + List(degree) { 0 }).toMutableList()
    message.indices.forEach { index ->
        val factor = remainder[index]
        generator.forEachIndexed { offset, coefficient -> remainder[index + offset] = remainder[index + offset] xor multiply(coefficient, factor) }
    }
    return remainder.takeLast(degree)
}

/** Coloca ambos campos de formato para nivel L y máscara 0. */
private fun placeFormatBits(matrix: Array<BooleanArray>, reserved: Array<BooleanArray>) {
    val size = matrix.size
    val data = 0b01000 // L = 01; máscara 0.
    var remainder = data
    repeat(10) { remainder = (remainder shl 1) xor if (remainder and 0x400 != 0) 0x537 else 0 }
    val bits = ((data shl 10) or remainder) xor 0x5412
    fun put(x: Int, y: Int, bit: Int) {
        matrix[y][x] = ((bits shr bit) and 1) != 0
        reserved[y][x] = true
    }
    for (i in 0..5) put(8, i, i)
    put(8, 7, 6); put(8, 8, 7); put(7, 8, 8)
    for (i in 9..14) put(14 - i, 8, i)
    for (i in 0..7) put(size - 1 - i, 8, i)
    for (i in 8..14) put(8, size - 15 + i, i)
    matrix[size - 8][8] = true // Módulo oscuro fijo.
}

@Preview(showBackground = true, name = "Código QR generado")
@Composable private fun QrCodePreview() = BarsTheme { QrCodeView("SCL-AB12CD34", Modifier.padding(20.dp)) }

