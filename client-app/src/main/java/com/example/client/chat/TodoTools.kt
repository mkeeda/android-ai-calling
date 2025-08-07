package com.example.client.chat

import com.example.common.ITodoService
import kotlinx.serialization.json.*

object TodoTools {
    
    fun getToolDefinitions(): List<Tool> {
        return listOf(
            Tool(
                function = FunctionDefinition(
                    name = "get_todos",
                    description = "TODO一覧を取得します",
                    parameters = buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", JsonObject(emptyMap()))
                        put("required", JsonArray(emptyList()))
                    }
                )
            ),
            Tool(
                function = FunctionDefinition(
                    name = "add_todo",
                    description = "新しいTODOを追加します",
                    parameters = buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("title", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("description", JsonPrimitive("TODOのタイトル"))
                            })
                            put("description", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("description", JsonPrimitive("TODOの詳細説明（オプション）"))
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("title"))))
                    }
                )
            ),
            Tool(
                function = FunctionDefinition(
                    name = "toggle_todo",
                    description = "TODOの完了状態を切り替えます",
                    parameters = buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("id", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("description", JsonPrimitive("切り替えるTODOのID"))
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("id"))))
                    }
                )
            ),
            Tool(
                function = FunctionDefinition(
                    name = "delete_todo",
                    description = "TODOを削除します",
                    parameters = buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("id", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("description", JsonPrimitive("削除するTODOのID"))
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("id"))))
                    }
                )
            ),
            Tool(
                function = FunctionDefinition(
                    name = "get_stats",
                    description = "TODO統計情報を取得します",
                    parameters = buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", JsonObject(emptyMap()))
                        put("required", JsonArray(emptyList()))
                    }
                )
            )
        )
    }
    
    fun executeTool(
        toolName: String,
        arguments: String,
        todoService: ITodoService?
    ): String {
        if (todoService == null) {
            return "エラー: TODOサービスに接続されていません"
        }
        
        val json = Json { ignoreUnknownKeys = true }
        
        return try {
            when (toolName) {
                "get_todos" -> {
                    val todos = todoService.getAllTodos()
                    if (todos.isEmpty()) {
                        "現在TODOはありません"
                    } else {
                        val todoList = todos.mapIndexed { index, todo ->
                            val status = if (todo.isCompleted) "✅" else "⏳"
                            "${index + 1}. $status ${todo.title} (ID: ${todo.id})"
                        }.joinToString("\n")
                        "現在のTODO一覧:\n$todoList"
                    }
                }
                
                "add_todo" -> {
                    val args = json.decodeFromString<FunctionArguments>(arguments)
                    val title = args.title ?: return "エラー: タイトルが指定されていません"
                    val description = args.description ?: ""
                    
                    val result = todoService.addTodo(title, description)
                    if (result != null) {
                        "TODO「$title」を追加しました (ID: ${result.id})"
                    } else {
                        "TODOの追加に失敗しました"
                    }
                }
                
                "toggle_todo" -> {
                    val args = json.decodeFromString<FunctionArguments>(arguments)
                    val id = args.id ?: return "エラー: IDが指定されていません"
                    
                    val success = todoService.toggleComplete(id)
                    if (success) {
                        "TODO (ID: $id) の完了状態を切り替えました"
                    } else {
                        "TODO (ID: $id) の切り替えに失敗しました"
                    }
                }
                
                "delete_todo" -> {
                    val args = json.decodeFromString<FunctionArguments>(arguments)
                    val id = args.id ?: return "エラー: IDが指定されていません"
                    
                    val success = todoService.deleteTodo(id)
                    if (success) {
                        "TODO (ID: $id) を削除しました"
                    } else {
                        "TODO (ID: $id) の削除に失敗しました"
                    }
                }
                
                "get_stats" -> {
                    val totalCount = todoService.getTodoCount()
                    val completedCount = todoService.getCompletedCount()
                    val pendingCount = totalCount - completedCount
                    
                    """
                    📊 TODO統計:
                    • 総数: ${totalCount}個
                    • 完了: ${completedCount}個
                    • 未完了: ${pendingCount}個
                    """.trimIndent()
                }
                
                else -> "不明なツール: $toolName"
            }
        } catch (e: Exception) {
            "ツール実行エラー: ${e.message}"
        }
    }
}