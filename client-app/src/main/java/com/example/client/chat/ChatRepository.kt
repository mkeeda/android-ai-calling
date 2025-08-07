package com.example.client.chat

import android.util.Log
import com.example.client.BuildConfig
import com.example.common.ITodoService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import okhttp3.logging.HttpLoggingInterceptor

class ChatRepository(
    private val apiKey: String = BuildConfig.OPENAI_API_KEY,
    private val apiUrl: String = BuildConfig.OPENAI_API_URL
) {
    private var todoService: ITodoService? = null
    private val conversationHistory = mutableListOf<Message>()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true  // デフォルト値も出力する
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    fun setTodoService(service: ITodoService?) {
        todoService = service
    }

    suspend fun sendMessage(userMessage: String): ChatResult = withContext(Dispatchers.IO) {
        try {
            if (apiKey.isEmpty()) {
                return@withContext ChatResult.Error("APIキーが設定されていません。local.propertiesに openai.api.key を設定してください。")
            }

            // ユーザーメッセージを履歴に追加
            conversationHistory.add(Message(role = "user", content = userMessage))

            // システムメッセージを最初に追加（まだなければ）
            if (conversationHistory.none { it.role == "system" }) {
                conversationHistory.add(0, Message(
                    role = "system",
                    content = """
                        あなたはTODO管理アシスタントです。ユーザーのTODO管理をサポートします。
                        
                        利用可能な機能:
                        - TODO一覧の表示
                        - TODO項目の追加
                        - TODO項目の完了状態の切り替え
                        - TODO項目の削除
                        - TODO統計の表示
                        
                        ユーザーの要求を理解し、適切なツールを使用してTODO操作を実行してください。
                        日本語で自然に応答してください。
                    """.trimIndent()
                ))
            }

            // OpenAI APIリクエスト作成
            val request = ChatCompletionRequest(
                model = "azure/gpt4-1",
                messages = conversationHistory.takeLast(10), // 最新10メッセージのみ送信
                tools = TodoTools.getToolDefinitions(),
                temperature = 0.7,
                max_tokens = 1024
            )

            val httpRequest = Request.Builder()
                .url("$apiUrl/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(
                    json.encodeToString(request)
                        .toRequestBody("application/json".toMediaType())
                )
                .build()

            val response = client.newCall(httpRequest).execute()

            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "Unknown error"
                Log.e("ChatRepository", "API Error: ${response.code} - $errorBody")
                return@withContext ChatResult.Error("APIエラー: ${response.code}")
            }

            val responseBody = response.body?.string()
                ?: return@withContext ChatResult.Error("空のレスポンス")

            val chatResponse = json.decodeFromString<ChatCompletionResponse>(responseBody)
            val assistantMessage = chatResponse.choices.firstOrNull()?.message
                ?: return@withContext ChatResult.Error("応答がありません")

            // ツール呼び出しがある場合は処理
            if (!assistantMessage.tool_calls.isNullOrEmpty()) {
                // アシスタントメッセージ（tool_callsを含む）を履歴に追加
                conversationHistory.add(assistantMessage)
                
                val toolResults = mutableListOf<String>()

                for (toolCall in assistantMessage.tool_calls) {
                    val result = TodoTools.executeTool(
                        toolCall.function.name,
                        toolCall.function.arguments,
                        todoService
                    )
                    toolResults.add(result)

                    // ツール実行結果を履歴に追加
                    conversationHistory.add(Message(
                        role = "tool",
                        content = result,
                        tool_call_id = toolCall.id,
                        name = toolCall.function.name
                    ))
                }

                // ツール実行後、再度APIを呼び出して最終応答を取得
                val followUpRequest = ChatCompletionRequest(
                    model = "azure/gpt4-1",
                    messages = conversationHistory.takeLast(15),
                    temperature = 0.7,
                    max_tokens = 512
                )

                val followUpHttpRequest = Request.Builder()
                    .url("$apiUrl/chat/completions")
                    .header("Authorization", "Bearer $apiKey")
                    .header("Content-Type", "application/json")
                    .post(
                        json.encodeToString(followUpRequest)
                            .toRequestBody("application/json".toMediaType())
                    )
                    .build()

                val followUpResponse = client.newCall(followUpHttpRequest).execute()

                if (followUpResponse.isSuccessful) {
                    val followUpBody = followUpResponse.body?.string()
                    if (followUpBody != null) {
                        val followUpChatResponse = json.decodeFromString<ChatCompletionResponse>(followUpBody)
                        val finalMessage = followUpChatResponse.choices.firstOrNull()?.message

                        if (finalMessage != null && !finalMessage.content.isNullOrEmpty()) {
                            conversationHistory.add(finalMessage)
                            return@withContext ChatResult.Success(
                                assistantText = finalMessage.content,
                                toolResults = toolResults
                            )
                        }
                    }
                }

                // フォローアップが失敗した場合はツール結果を直接返す
                return@withContext ChatResult.Success(
                    assistantText = toolResults.joinToString("\n"),
                    toolResults = toolResults
                )
            }

            // 通常のテキスト応答
            if (!assistantMessage.content.isNullOrEmpty()) {
                conversationHistory.add(assistantMessage)
                return@withContext ChatResult.Success(
                    assistantText = assistantMessage.content,
                    toolResults = emptyList()
                )
            }

            ChatResult.Error("応答を生成できませんでした")

        } catch (e: Exception) {
            Log.e("ChatRepository", "Error sending message", e)
            ChatResult.Error("エラー: ${e.message}")
        }
    }

    fun clearHistory() {
        conversationHistory.clear()
    }
}

sealed class ChatResult {
    data class Success(
        val assistantText: String,
        val toolResults: List<String>
    ) : ChatResult()

    data class Error(val message: String) : ChatResult()
}
