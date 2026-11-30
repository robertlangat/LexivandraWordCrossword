package com.mobitech.lexivandrawordcrossword.core

/**
 * A tiny, dependency-free JSON reader/writer. Puzzle content and save files are
 * small, so this keeps the core module free of Android or library dependencies
 * and lets the same code run in unit tests and on device.
 *
 * Values map to: Map<String, Any?>, List<Any?>, String, Long, Double, Boolean, null.
 */
object Json {
    fun parse(text: String): Any? = Parser(text).parseDocument()

    fun write(value: Any?, indent: Boolean = false): String =
        StringBuilder().also { writeValue(it, value, if (indent) 0 else -1) }.toString()

    private fun writeValue(sb: StringBuilder, value: Any?, depth: Int) {
        when (value) {
            null -> sb.append("null")
            is String -> writeString(sb, value)
            is Boolean -> sb.append(value)
            is Int, is Long, is Short, is Byte -> sb.append(value.toString())
            is Double, is Float -> {
                val d = (value as Number).toDouble()
                require(d.isFinite()) { "Cannot encode non-finite number" }
                sb.append(if (d == Math.floor(d) && Math.abs(d) < 1e15) d.toLong().toString() else d.toString())
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    newline(sb, depth + 1)
                    writeString(sb, k.toString())
                    sb.append(':')
                    if (depth >= 0) sb.append(' ')
                    writeValue(sb, v, if (depth >= 0) depth + 1 else -1)
                }
                if (!first) newline(sb, depth)
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (v in value) {
                    if (!first) sb.append(',')
                    first = false
                    newline(sb, depth + 1)
                    writeValue(sb, v, if (depth >= 0) depth + 1 else -1)
                }
                if (!first) newline(sb, depth)
                sb.append(']')
            }
            else -> throw IllegalArgumentException("Unsupported JSON value: ${value::class}")
        }
    }

    private fun newline(sb: StringBuilder, depth: Int) {
        if (depth < 0) return
        sb.append('\n')
        repeat(depth) { sb.append("  ") }
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch < ' ') sb.append(String.format("\\u%04x", ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
    }

    private class Parser(private val s: String) {
        private var i = 0

        fun parseDocument(): Any? {
            val v = parseValue()
            skipWs()
            if (i != s.length) fail("Unexpected trailing content")
            return v
        }

        private fun fail(msg: String): Nothing = throw JsonException("$msg at offset $i")

        private fun skipWs() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        private fun parseValue(): Any? {
            skipWs()
            if (i >= s.length) fail("Unexpected end of input")
            return when (val c = s[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c.isDigit()) parseNumber() else fail("Unexpected character '$c'")
            }
        }

        private fun literal(word: String, value: Any?): Any? {
            if (!s.startsWith(word, i)) fail("Expected $word")
            i += word.length
            return value
        }

        private fun parseObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            i++
            skipWs()
            if (i < s.length && s[i] == '}') { i++; return map }
            while (true) {
                skipWs()
                if (i >= s.length || s[i] != '"') fail("Expected object key")
                val key = parseString()
                skipWs()
                if (i >= s.length || s[i] != ':') fail("Expected ':'")
                i++
                map[key] = parseValue()
                skipWs()
                if (i >= s.length) fail("Unterminated object")
                when (s[i]) {
                    ',' -> i++
                    '}' -> { i++; return map }
                    else -> fail("Expected ',' or '}'")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            val list = ArrayList<Any?>()
            i++
            skipWs()
            if (i < s.length && s[i] == ']') { i++; return list }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (i >= s.length) fail("Unterminated array")
                when (s[i]) {
                    ',' -> i++
                    ']' -> { i++; return list }
                    else -> fail("Expected ',' or ']'")
                }
            }
        }

        private fun parseString(): String {
            val sb = StringBuilder()
            i++
            while (true) {
                if (i >= s.length) fail("Unterminated string")
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= s.length) fail("Bad escape")
                        when (val e = s[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) fail("Bad unicode escape")
                                sb.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> fail("Bad escape '\\$e'")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun parseNumber(): Any {
            val start = i
            if (s[i] == '-') i++
            while (i < s.length && (s[i].isDigit() || s[i] in ".eE+-")) i++
            val text = s.substring(start, i)
            return text.toLongOrNull() ?: text.toDoubleOrNull() ?: fail("Bad number '$text'")
        }
    }
}

class JsonException(message: String) : RuntimeException(message)

/** Small typed accessors used by the content and save parsers. */
@Suppress("UNCHECKED_CAST")
internal fun Any?.asObj(what: String): Map<String, Any?> =
    this as? Map<String, Any?> ?: throw JsonException("Expected object for $what")

internal fun Any?.asList(what: String): List<Any?> =
    this as? List<Any?> ?: throw JsonException("Expected array for $what")

internal fun Map<String, Any?>.str(key: String): String =
    this[key] as? String ?: throw JsonException("Missing string '$key'")

internal fun Map<String, Any?>.strOrNull(key: String): String? = this[key] as? String

internal fun Map<String, Any?>.int(key: String): Int =
    (this[key] as? Number)?.toInt() ?: throw JsonException("Missing number '$key'")

internal fun Map<String, Any?>.intOr(key: String, default: Int): Int = (this[key] as? Number)?.toInt() ?: default

internal fun Map<String, Any?>.boolOr(key: String, default: Boolean): Boolean = this[key] as? Boolean ?: default
