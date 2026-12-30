package com.example.core.vault

import org.json.JSONArray
import org.json.JSONObject

object PromptVariableHelper {
    private val doubleBraceRegex = Regex("""\{\{\s*([a-zA-Z_][a-zA-Z0-9_.-]{0,40})\s*\}\}""")

    fun scanVariables(body: String): List<String> {
        val found = linkedSetOf<String>()
        doubleBraceRegex.findAll(body).forEach { m ->
            val name = m.groupValues[1].trim()
            if (name.isNotEmpty()) found.add(name)
        }
        return found.toList()
    }

    fun decodeVariablesJson(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() && !contains(v)) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeVariablesJson(vars: List<String>): String {
        val arr = JSONArray()
        vars.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { arr.put(it) }
        return arr.toString()
    }

    fun renderPrompt(body: String, values: Map<String, String>): String {
        if (values.isEmpty()) return body
        return doubleBraceRegex.replace(body) { m ->
            val key = m.groupValues[1].trim()
            val replacement = values[key]
            if (!replacement.isNullOrEmpty()) replacement else m.value
        }
    }

    fun isValidJsonBody(body: String): Boolean {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed)
                trimmed.startsWith("[") -> JSONArray(trimmed)
                else -> return false
            }
            true
        }.getOrDefault(false)
    }
}
