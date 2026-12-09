package com.example.core

/**
 * Lightweight, zero-dependency RFC 8259 JSON parser and serializer that works identically
 * on Android runtime and local JVM unit tests (without depending on `android.jar` stubbed
 * `org.json.*` classes or requiring Robolectric downloads).
 */
class MiniJsonObject(
    private val map: MutableMap<String, Any?> = LinkedHashMap()
) {
    constructor(jsonString: String) : this(
        (MiniJsonParser(jsonString).parseValue() as? MiniJsonObject)?.map?.toMutableMap()
            ?: LinkedHashMap()
    )

    fun has(key: String): Boolean = map.containsKey(key) && map[key] != null

    fun put(key: String, value: Any?): MiniJsonObject {
        map[key] = value
        return this
    }

    fun optString(key: String, fallback: String = ""): String {
        val v = map[key] ?: return fallback
        return when (v) {
            is String -> v
            is Number, is Boolean -> v.toString()
            else -> fallback
        }
    }

    fun optInt(key: String, fallback: Int = 0): Int {
        val v = map[key] ?: return fallback
        return when (v) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optLong(key: String, fallback: Long = 0L): Long {
        val v = map[key] ?: return fallback
        return when (v) {
            is Number -> v.toLong()
            is String -> v.trim().toLongOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optDouble(key: String, fallback: Double = Double.NaN): Double {
        val v = map[key] ?: return fallback
        return when (v) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optBoolean(key: String, fallback: Boolean = false): Boolean {
        val v = map[key] ?: return fallback
        return when (v) {
            is Boolean -> v
            is String -> v.trim().lowercase().toBooleanStrictOrNull() ?: fallback
            else -> fallback
        }
    }

    fun optJSONObject(key: String): MiniJsonObject? = map[key] as? MiniJsonObject

    fun optJSONArray(key: String): MiniJsonArray? = map[key] as? MiniJsonArray

    override fun toString(): String = buildString {
        append('{')
        var first = true
        for ((k, v) in map) {
            if (!first) append(',')
            first = false
            append(MiniJsonParser.quote(k))
            append(':')
            append(MiniJsonParser.stringifyValue(v))
        }
        append('}')
    }
}

class MiniJsonArray(
    private val list: MutableList<Any?> = mutableListOf()
) {
    fun length(): Int = list.size

    fun put(value: Any?): MiniJsonArray {
        list.add(value)
        return this
    }

    fun optJSONObject(index: Int): MiniJsonObject? =
        list.getOrNull(index) as? MiniJsonObject

    fun optString(index: Int, fallback: String = ""): String {
        val v = list.getOrNull(index) ?: return fallback
        return when (v) {
            is String -> v
            is Number, is Boolean -> v.toString()
            else -> fallback
        }
    }

    override fun toString(): String = buildString {
        append('[')
        list.forEachIndexed { idx, v ->
            if (idx > 0) append(',')
            append(MiniJsonParser.stringifyValue(v))
        }
        append(']')
    }
}

internal class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) return null
        return when (src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            else -> parseNumber()
        }
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) {
            pos++
        }
    }

    private fun parseObject(): MiniJsonObject {
        val map = LinkedHashMap<String, Any?>()
        pos++ // skip '{'
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return MiniJsonObject(map)
        }
        while (pos < src.length) {
            skipWhitespace()
            val key = if (pos < src.length && src[pos] == '"') parseString() else break
            skipWhitespace()
            if (pos < src.length && src[pos] == ':') pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == '}') {
                pos++
                break
            } else {
                break
            }
        }
        return MiniJsonObject(map)
    }

    private fun parseArray(): MiniJsonArray {
        val list = mutableListOf<Any?>()
        pos++ // skip '['
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return MiniJsonArray(list)
        }
        while (pos < src.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == ']') {
                pos++
                break
            } else {
                break
            }
        }
        return MiniJsonArray(list)
    }

    private fun parseString(): String {
        if (src[pos] == '"') pos++
        val sb = StringBuilder()
        while (pos < src.length) {
            val c = src[pos++]
            if (c == '"') break
            if (c == '\\' && pos < src.length) {
                when (val esc = src[pos++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (pos + 4 <= src.length) {
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                            pos += 4
                        }
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else if (src.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            pos++
            false
        }
    }

    private fun parseNull(): Any? {
        if (src.startsWith("null", pos)) {
            pos += 4
        } else {
            pos++
        }
        return null
    }

    private fun parseNumber(): Number {
        val start = pos
        while (pos < src.length && (src[pos].isDigit() || src[pos] in listOf('-', '+', '.', 'e', 'E'))) {
            pos++
        }
        val token = src.substring(start, pos).trim()
        return if (token.contains('.') || token.contains('e', ignoreCase = true)) {
            token.toDoubleOrNull() ?: 0.0
        } else {
            token.toLongOrNull() ?: 0L
        }
    }

    companion object {
        fun quote(s: String): String = buildString {
            append('"')
            for (c in s) {
                when (c) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(c)
                }
            }
            append('"')
        }

        fun stringifyValue(v: Any?): String = when (v) {
            null -> "null"
            is String -> quote(v)
            is Number, is Boolean -> v.toString()
            is MiniJsonObject -> v.toString()
            is MiniJsonArray -> v.toString()
            else -> quote(v.toString())
        }
    }
}
