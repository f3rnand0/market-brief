package com.marketbrief.adapters.llm

import com.marketbrief.domain.ClaimCompleteness
import com.marketbrief.domain.ClaimRelevance
import com.marketbrief.domain.ClaimSupport
import com.marketbrief.domain.ClaimSupportContext
import com.marketbrief.domain.ClaimSupportJudge
import com.marketbrief.domain.ClaimSupportJudgment
import com.marketbrief.domain.NewsItem
import dev.langchain4j.data.message.SystemMessage
import dev.langchain4j.data.message.UserMessage
import dev.langchain4j.exception.LangChain4jException
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.request.ChatRequest
import dev.langchain4j.model.chat.request.ResponseFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.future.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class LangChain4jClaimSupportJudge(
    private val chatModel: ChatModel,
    private val inputCostPerMillionUsd: Double? = null,
    private val outputCostPerMillionUsd: Double? = null,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ClaimSupportJudge {
    override suspend fun judge(item: NewsItem, context: ClaimSupportContext): ClaimSupportJudgment {
        val modelResponse = try {
            chatModel.chatAsync(request(item, context)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: LangChain4jException) {
            throw e
        }
        val usage = modelResponse.tokenUsage()?.toExtractionUsage(inputCostPerMillionUsd, outputCostPerMillionUsd)
        val content = modelResponse.aiMessage().text()
        if (content.isNullOrBlank()) return ClaimSupportJudgment(ClaimSupport.INDETERMINATE, usage)

        val judgeResponse = try {
            json.decodeFromString<JudgeResponse>(content)
        } catch (e: Exception) {
            return ClaimSupportJudgment(ClaimSupport.INDETERMINATE, usage)
        }
        return ClaimSupportJudgment(
            support = judgeResponse.verdict.toEnumOrIndeterminate(ClaimSupport.INDETERMINATE),
            usage = usage,
            relevance = judgeResponse.relevance.toEnumOrIndeterminate(ClaimRelevance.INDETERMINATE),
            completeness = judgeResponse.completeness.toEnumOrIndeterminate(ClaimCompleteness.INDETERMINATE),
        )
    }

    private fun request(item: NewsItem, context: ClaimSupportContext): ChatRequest = ChatRequest.builder()
        .messages(
            SystemMessage.from(SYSTEM_PROMPT),
            UserMessage.from(
                buildString {
                    appendLine("Assertion: ${item.assertion}")
                    appendLine("Article headline: ${context.headline}")
                    appendLine("Relevant Article text:")
                    appendLine(context.articleText)
                    appendLine("Cited quote spans:")
                    item.source.quotes.forEach { appendLine("- $it") }
                },
            ),
        )
        .responseFormat(ResponseFormat.JSON)
        .build()

    companion object {
        fun fromConfig(config: OpenAiCompatibleConfig): LangChain4jClaimSupportJudge {
            val chatModel = OpenAiChatModelFactory.create(config)
            return LangChain4jClaimSupportJudge(
                chatModel = chatModel,
                inputCostPerMillionUsd = config.inputCostPerMillionUsd,
                outputCostPerMillionUsd = config.outputCostPerMillionUsd,
            )
        }

        private val SYSTEM_PROMPT = """
            Evaluate the assertion against the Article and its cited quote spans.
            Treat each cited quote as the evidence under review.
            Use the cited quote spans and surrounding Article text to decide whether the assertion is supported,
            relevant to an investor-focused market report, and complete enough to preserve material qualifiers.
            The surrounding text is context only; do not infer facts that the Article does not state.
            Return only a JSON object: {"verdict":"SUPPORTED|UNSUPPORTED|INDETERMINATE",
            "relevance":"RELEVANT|LOW_RELEVANCE|INDETERMINATE",
            "completeness":"COMPLETE|INCOMPLETE|INDETERMINATE"}.
            Use SUPPORTED only when the cited quotes support the full assertion. Use UNSUPPORTED when it adds a fact,
            overstates or contradicts the Article. Use INDETERMINATE when evidence is insufficient or ambiguous.
            Use RELEVANT for a material company, market, sector, economic, or policy development. Use LOW_RELEVANCE
            for supported background or tangents that add little to an investor-focused daily Report.
            Use INCOMPLETE when the assertion omits a material qualifier, number, time frame, attribution, direction,
            or uncertainty stated in the Article. Use INDETERMINATE if the Article does not make completeness clear.
        """.trimIndent()
    }
}

@Serializable
private data class JudgeResponse(
    val verdict: String? = null,
    val relevance: String? = null,
    val completeness: String? = null,
)

private inline fun <reified T : Enum<T>> String?.toEnumOrIndeterminate(fallback: T): T =
    this?.let { runCatching { enumValueOf<T>(it.trim().uppercase()) }.getOrNull() } ?: fallback
