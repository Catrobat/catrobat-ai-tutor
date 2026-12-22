package org.catrobat.aitutor.domain.prompt

interface PromptStrategy {
    val templateFileName: String

    fun createPrompt(
        template: String,
        userQuestion: String,
        isCodeContextIncluded: Boolean,
        codeContext: String?,
        isOutputContextIncluded: Boolean? = null,
        outputContext: String? = null,
        systemContext: String? = null,
    ): String
}

/**
 * Shared placeholder-substitution implementation for markdown-backed prompt strategies.
 */
internal open class TemplatePromptStrategy(
    override val templateFileName: String,
    private val codeHeader: String,
    private val outputHeader: String,
    private val systemHeader: String,
    private val codePlaceholder: String = "\$codeContextSection",
    private val codeFenceLanguage: String = "",
) : PromptStrategy {
    override fun createPrompt(
        template: String,
        userQuestion: String,
        isCodeContextIncluded: Boolean,
        codeContext: String?,
        isOutputContextIncluded: Boolean?,
        outputContext: String?,
        systemContext: String?,
    ): String {
        val codeContextSection =
            if (isCodeContextIncluded && !codeContext.isNullOrBlank()) {
                "$codeHeader\n```$codeFenceLanguage\n$codeContext\n```"
            } else {
                ""
            }

        val outputContextSection =
            if (isOutputContextIncluded == true && !outputContext.isNullOrBlank()) {
                "$outputHeader\n```\n$outputContext\n```"
            } else {
                ""
            }

        val systemContextSection =
            if (!systemContext.isNullOrBlank()) {
                "$systemHeader\n$systemContext\n"
            } else {
                ""
            }

        return template
            .replace("\$systemContextSection", systemContextSection)
            .replace("\$userQuestion", userQuestion)
            .replace(codePlaceholder, codeContextSection)
            .replace("\$outputContextSection", outputContextSection)
            .trimIndent()
    }
}

internal class V1PromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "v1-prompt.md",
        codeHeader = "**User Code:**",
        outputHeader = "**Code Output:**",
        systemHeader = "**System Context:**",
    )

internal class V2PromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "v2-prompt.md",
        codeHeader = "**User Code:**",
        outputHeader = "**Code Output:**",
        systemHeader = "**System Context:**",
    )

internal class V3PromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "v3-prompt.md",
        codeHeader = "**Code Context:**",
        outputHeader = "**Last Code Output:**",
        systemHeader = "**System Context:**",
    )

internal class V4PromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "v4-prompt.md",
        codeHeader = "**Existing Codebase:**",
        outputHeader = "**Output Context:**",
        systemHeader = "**System Context:**",
    )

internal class PocketCodeSpriteEditorPromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "pocketcode-sprite-editor-prompt.md",
        codeHeader = "**Current Sprite XML:**",
        outputHeader = "**Runtime Output / Error:**",
        systemHeader = "**Project / Scene Context:**",
        codePlaceholder = "\$spriteXmlSection",
        codeFenceLanguage = "xml",
    )

internal class EmbroideryDesignerSpriteEditorPromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "embroidery-designer-sprite-editor-prompt.md",
        codeHeader = "**Current Sprite XML:**",
        outputHeader = "**Runtime Output / Error:**",
        systemHeader = "**Project / Scene Context:**",
        codePlaceholder = "\$spriteXmlSection",
        codeFenceLanguage = "xml",
    )

internal class EmbroideryDesignerTutorPromptStrategy :
    TemplatePromptStrategy(
        templateFileName = "embroidery-designer-tutor-prompt.md",
        codeHeader = "**Current Sprite XML:**",
        outputHeader = "**Runtime Output / Error:**",
        systemHeader = "**Project / Scene Context:**",
        codePlaceholder = "\$spriteXmlSection",
        codeFenceLanguage = "xml",
    )
