package org.catrobat.aitutor.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

class PromptStrategyTest {
    private val genericTemplate =
        "\$systemContextSection\nQ: \$userQuestion\n\$codeContextSection\n\$outputContextSection"

    private val spriteTemplate =
        "\$systemContextSection\nQ: \$userQuestion\n\$spriteXmlSection\n\$outputContextSection"

    @Test
    fun `V1 and V2 format code, output, and system sections with expected headers`() {
        listOf(V1PromptStrategy(), V2PromptStrategy()).forEach { strategy ->
            val result =
                strategy.createPrompt(
                    template = genericTemplate,
                    userQuestion = "Why does it crash?",
                    isCodeContextIncluded = true,
                    codeContext = "val x = 1",
                    isOutputContextIncluded = true,
                    outputContext = "NPE",
                    systemContext = "Kotlin",
                )

            assertEquals(
                """
                **System Context:**
                Kotlin

                Q: Why does it crash?
                **User Code:**
                ```
                val x = 1
                ```
                **Code Output:**
                ```
                NPE
                ```
                """.trimIndent(),
                result,
            )
        }
    }

    @Test
    fun `V3 formats headers as Code Context and Last Code Output`() {
        val result =
            V3PromptStrategy().createPrompt(
                template = genericTemplate,
                userQuestion = "Help",
                isCodeContextIncluded = true,
                codeContext = "println()",
                isOutputContextIncluded = true,
                outputContext = "ok",
                systemContext = "JVM",
            )

        assertEquals(
            """
            **System Context:**
            JVM

            Q: Help
            **Code Context:**
            ```
            println()
            ```
            **Last Code Output:**
            ```
            ok
            ```
            """.trimIndent(),
            result,
        )
    }

    @Test
    fun `V4 formats headers as Existing Codebase and Output Context`() {
        val result =
            V4PromptStrategy().createPrompt(
                template = genericTemplate,
                userQuestion = "Refactor?",
                isCodeContextIncluded = true,
                codeContext = "fun f() {}",
                isOutputContextIncluded = true,
                outputContext = "done",
                systemContext = "KMP",
            )

        assertEquals(
            """
            **System Context:**
            KMP

            Q: Refactor?
            **Existing Codebase:**
            ```
            fun f() {}
            ```
            **Output Context:**
            ```
            done
            ```
            """.trimIndent(),
            result,
        )
    }

    @Test
    fun `sprite strategies format spriteXmlSection with xml fence and project headers`() {
        val strategies =
            listOf(
                PocketCodeSpriteEditorPromptStrategy(),
                EmbroideryDesignerSpriteEditorPromptStrategy(),
                EmbroideryDesignerTutorPromptStrategy(),
            )

        strategies.forEach { strategy ->
            val result =
                strategy.createPrompt(
                    template = spriteTemplate,
                    userQuestion = "Fix brick",
                    isCodeContextIncluded = true,
                    codeContext = "<sprite/>",
                    isOutputContextIncluded = true,
                    outputContext = "err",
                    systemContext = "Scene 1",
                )

            assertEquals(
                """
                **Project / Scene Context:**
                Scene 1

                Q: Fix brick
                **Current Sprite XML:**
                ```xml
                <sprite/>
                ```
                **Runtime Output / Error:**
                ```
                err
                ```
                """.trimIndent(),
                result,
            )
        }
    }

    @Test
    fun `excluded or blank contexts omit their sections`() {
        val result =
            V1PromptStrategy().createPrompt(
                template = genericTemplate,
                userQuestion = "Just a question",
                isCodeContextIncluded = false,
                codeContext = "val ignored = true",
                isOutputContextIncluded = true,
                outputContext = "   ",
                systemContext = "",
            )

        assertEquals("Q: Just a question", result)
    }
}
