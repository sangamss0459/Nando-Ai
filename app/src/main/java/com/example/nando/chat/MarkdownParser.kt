package com.example.nando.chat

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class BulletItem(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

object MarkdownParser {

    fun parse(raw: String): List<MarkdownBlock> {
        if (raw.isBlank()) return emptyList()
        val blocks = mutableListOf<MarkdownBlock>()
        val lines = raw.replace("\r\n", "\n").split("\n")

        var inCodeBlock = false
        var codeLang = ""
        val codeBuf = StringBuilder()
        val paraBuf = StringBuilder()

        fun flushParagraph() {
            val text = paraBuf.toString().trim()
            if (text.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(text))
            }
            paraBuf.clear()
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                if (!inCodeBlock) {
                    flushParagraph()
                    inCodeBlock = true
                    codeLang = trimmed.removePrefix("```").trim().ifEmpty { "code" }
                    codeBuf.clear()
                } else {
                    blocks.add(
                        MarkdownBlock.CodeBlock(
                            language = codeLang,
                            code = codeBuf.toString().trimEnd('\n')
                        )
                    )
                    inCodeBlock = false
                    codeLang = ""
                    codeBuf.clear()
                }
                continue
            }

            if (inCodeBlock) {
                codeBuf.append(line).append('\n')
                continue
            }

            when {
                trimmed.isEmpty() -> flushParagraph()
                trimmed.startsWith("### ") -> {
                    flushParagraph()
                    blocks.add(MarkdownBlock.Heading(3, trimmed.removePrefix("### ").trim()))
                }
                trimmed.startsWith("## ") -> {
                    flushParagraph()
                    blocks.add(MarkdownBlock.Heading(2, trimmed.removePrefix("## ").trim()))
                }
                trimmed.startsWith("# ") -> {
                    flushParagraph()
                    blocks.add(MarkdownBlock.Heading(1, trimmed.removePrefix("# ").trim()))
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    flushParagraph()
                    blocks.add(MarkdownBlock.BulletItem(trimmed.drop(2).trim()))
                }
                else -> {
                    if (paraBuf.isNotEmpty()) paraBuf.append('\n')
                    paraBuf.append(line)
                }
            }
        }

        if (inCodeBlock && codeBuf.isNotEmpty()) {
            blocks.add(MarkdownBlock.CodeBlock(codeLang, codeBuf.toString().trimEnd('\n')))
        }
        flushParagraph()

        return blocks
    }
}
