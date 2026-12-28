package com.mra7091.imagetotext

object PostProcess {
    private const val NO_TEXT_TOKEN = "[NO_TEXT]"

    private fun stripCodeFence(text: String): String {
        val stripped = text.trim()
        if (!stripped.startsWith("```")) return stripped
        val firstNewline = stripped.indexOf('\n')
        if (firstNewline == -1) return stripped.replace("`", "").trim()
        var body = stripped.substring(firstNewline + 1).trimEnd()
        if (body.endsWith("```")) body = body.dropLast(3)
        return body.trim()
    }

    fun cleanOutput(raw: String?, normalizePersian: Boolean = true): String {
        if (raw.isNullOrEmpty()) return ""
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = stripCodeFence(text)
        text = text.split('\n').joinToString("\n") { it.trimEnd() }.trim()
        if (text.isEmpty()) return ""
        val collapsed = text.replace("[", "").replace("]", "").replace(" ", "").uppercase()
        if (text == NO_TEXT_TOKEN || collapsed == "NO_TEXT") return ""
        if (normalizePersian) {
            text = text
                .replace('\u064a', '\u06cc') // Arabic yeh -> Persian yeh
                .replace('\u0643', '\u06a9') // Arabic kaf -> Persian kaf
                .replace('\u0649', '\u06cc') // alef maksura -> Persian yeh
        }
        return text
    }
}
