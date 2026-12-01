package com.example.tools

enum class NumberBase(val radix: Int, val label: String) {
    HEX(16, "HEX"),
    DEC(10, "DEC"),
    OCT(8, "OCT"),
    BIN(2, "BIN");

    fun isDigitAllowed(digit: Char): Boolean {
        val value = Character.digit(digit, radix)
        return value in 0 until radix
    }
}

enum class ProgrammerOp(val symbol: String) {
    AND("AND"),
    OR("OR"),
    XOR("XOR"),
    SHL("<<"),
    SHR(">>"),
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷")
}

object ProgrammerEngine {

    /**
     * Parses a raw string in the active [base] into a 64-bit signed Long.
     * Supports unsigned 64-bit hex/oct/bin bit patterns (e.g. from bitwise NOT)
     * as well as signed decimal values.
     */
    fun parse(raw: String, base: NumberBase): Long? {
        val cleaned = raw.trim().replace(" ", "").replace(",", "").replace('−', '-')
        if (cleaned.isEmpty() || cleaned == "-") return 0L
        return if (base == NumberBase.DEC) {
            cleaned.toLongOrNull(10)
        } else {
            val unsignedPart = cleaned.removePrefix("-")
            val parsed = unsignedPart.toULongOrNull(base.radix)?.toLong() ?: return null
            if (cleaned.startsWith("-")) -parsed else parsed
        }
    }

    /**
     * Raw ungrouped string for editing in [base].
     */
    fun formatRaw(value: Long, base: NumberBase): String {
        return when (base) {
            NumberBase.DEC -> value.toString(10)
            NumberBase.HEX -> value.toULong().toString(16).uppercase()
            NumberBase.OCT -> value.toULong().toString(8)
            NumberBase.BIN -> value.toULong().toString(2)
        }
    }

    /**
     * Human-readable grouped representation for display rows:
     * - DEC: thousands commas
     * - HEX: 4-character groups
     * - OCT: 3-character groups
     * - BIN: 4-bit nibble groups
     */
    fun formatGrouped(value: Long, base: NumberBase): String {
        val raw = formatRaw(value, base)
        return when (base) {
            NumberBase.DEC -> {
                val negative = raw.startsWith("-")
                val digits = if (negative) raw.substring(1) else raw
                val grouped = groupRightToLeft(digits, 3, ",")
                if (negative) "−$grouped" else grouped
            }
            NumberBase.HEX -> groupRightToLeft(raw, 4, " ")
            NumberBase.OCT -> groupRightToLeft(raw, 3, " ")
            NumberBase.BIN -> groupRightToLeft(raw, 4, " ")
        }
    }

    fun applyNot(value: Long): Long = value.inv()

    /**
     * Applies a binary bitwise or integer arithmetic operation.
     * Returns null on division by zero.
     */
    fun applyBinary(left: Long, op: ProgrammerOp, right: Long): Long? {
        return when (op) {
            ProgrammerOp.AND -> left and right
            ProgrammerOp.OR -> left or right
            ProgrammerOp.XOR -> left xor right
            ProgrammerOp.SHL -> {
                val shift = right.coerceIn(0L, 63L).toInt()
                left shl shift
            }
            ProgrammerOp.SHR -> {
                val shift = right.coerceIn(0L, 63L).toInt()
                left shr shift
            }
            ProgrammerOp.ADD -> left + right
            ProgrammerOp.SUB -> left - right
            ProgrammerOp.MUL -> left * right
            ProgrammerOp.DIV -> if (right == 0L) null else left / right
        }
    }

    private fun groupRightToLeft(text: String, groupSize: Int, separator: String): String {
        if (text.length <= groupSize) return text
        val sb = StringBuilder()
        val firstChunk = text.length % groupSize
        var index = 0
        if (firstChunk > 0) {
            sb.append(text.substring(0, firstChunk))
            index = firstChunk
        }
        while (index < text.length) {
            if (sb.isNotEmpty()) sb.append(separator)
            sb.append(text.substring(index, (index + groupSize).coerceAtMost(text.length)))
            index += groupSize
        }
        return sb.toString()
    }
}
