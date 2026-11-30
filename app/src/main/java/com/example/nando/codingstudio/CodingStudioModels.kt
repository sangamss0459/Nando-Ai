package com.example.nando.codingstudio

import java.util.UUID

enum class CodingLanguage(
    val id: String,
    val displayName: String,
    val extension: String,
    val starterTemplate: String
) {
    KOTLIN(
        id = "kotlin",
        displayName = "Kotlin",
        extension = "kt",
        starterTemplate = """
            package com.example.app

            fun main() {
                println("Hello from NANDO Coding Studio!")
            }
        """.trimIndent()
    ),
    PYTHON(
        id = "python",
        displayName = "Python",
        extension = "py",
        starterTemplate = """
            def greet(name: str) -> str:
                return f"Hello, {name}! Ready from NANDO Studio."

            if __name__ == "__main__":
                print(greet("Developer"))
        """.trimIndent()
    ),
    TYPESCRIPT(
        id = "typescript",
        displayName = "TypeScript",
        extension = "ts",
        starterTemplate = """
            interface Status {
              module: string;
              active: boolean;
            }

            const status: Status = { module: "NandoStudio", active: true };
            console.log(status);
        """.trimIndent()
    ),
    JAVASCRIPT("javascript", "JavaScript", "js", "console.log('Hello from NANDO JS Studio');"),
    JAVA("java", "Java", "java", "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello NANDO\");\n    }\n}"),
    RUST("rust", "Rust", "rs", "fn main() {\n    println!(\"Hello from NANDO Rust Studio\");\n}"),
    GO("go", "Go", "go", "package main\n\nimport \"fmt\"\n\nfunc main() {\n\tfmt.Println(\"Hello from NANDO Go Studio\")\n}"),
    CPP("cpp", "C++", "cpp", "#include <iostream>\nint main() {\n    std::cout << \"Hello NANDO\" << std::endl;\n    return 0;\n}"),
    C("c", "C", "c", "#include <stdio.h>\nint main(void) {\n    printf(\"Hello NANDO\\n\");\n    return 0;\n}"),
    SQL("sql", "SQL", "sql", "SELECT id, title, created_at FROM records ORDER BY created_at DESC LIMIT 20;"),
    SWIFT("swift", "Swift", "swift", "import Foundation\nprint(\"Hello from NANDO Swift Studio\")"),
    DART("dart", "Dart", "dart", "void main() {\n  print('Hello from NANDO Dart Studio');\n}"),
    BASH("bash", "Bash", "sh", "#!/usr/bin/env bash\necho \"NANDO script template\""),
    HTML_CSS("html", "HTML/CSS", "html", "<!DOCTYPE html>\n<html>\n<body><h1>NANDO Preview</h1></body>\n</html>"),
    JSON_YAML("json", "JSON/YAML", "json", "{\n  \"service\": \"nando-studio\",\n  \"phase\": 5\n}");
}

enum class CodingActionType(val label: String) {
    ARCHITECTURE_PLAN("Architecture Plan"),
    GENERATE_CODE("Generate Code"),
    REVIEW_REFACTOR("Review & Refactor"),
    DRY_RUN_TRACE("Static Dry-Run Trace")
}

data class WorkspaceCodeFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val language: CodingLanguage,
    val content: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object CodingStudioHelpers {
    fun extractPrimaryCodeBlock(markdown: String): String? {
        val startIdx = markdown.indexOf("```")
        if (startIdx < 0) return null
        val afterTicks = markdown.indexOf('\n', startIdx + 3)
        if (afterTicks < 0) return null
        val endIdx = markdown.indexOf("```", afterTicks + 1)
        if (endIdx < 0) return null
        return markdown.substring(afterTicks + 1, endIdx).trim()
    }

    fun defaultFileName(language: CodingLanguage, index: Int): String =
        "nando_module_$index.${language.extension}"
}
