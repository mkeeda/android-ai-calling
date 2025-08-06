package com.example.server

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.Process
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.common.ITodoService
import com.example.common.TodoItem
import com.example.server.ui.theme.ServerAppTheme

class MainActivity : ComponentActivity() {
    private var todoService: ITodoService? = null
    private var isServiceBound by mutableStateOf(false)
    private var todos by mutableStateOf(listOf<TodoItem>())
    private var todoCount by mutableStateOf(0)
    private var completedCount by mutableStateOf(0)
    
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            todoService = ITodoService.Stub.asInterface(service)
            isServiceBound = true
            refreshData()
            Log.d("MainActivity", "TodoService connected")
        }
        
        override fun onServiceDisconnected(name: ComponentName?) {
            todoService = null
            isServiceBound = false
            Log.d("MainActivity", "TodoService disconnected")
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // サービスに接続
        bindToTodoService()
        
        setContent {
            ServerAppTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    "TODO Manager",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                ) { innerPadding ->
                    TodoManagerScreen(
                        modifier = Modifier.padding(innerPadding),
                        todos = todos,
                        todoCount = todoCount,
                        completedCount = completedCount,
                        isServiceBound = isServiceBound,
                        onAddTodo = { title, description -> addTodo(title, description) },
                        onToggleComplete = { todoId -> toggleComplete(todoId) },
                        onDeleteTodo = { todoId -> deleteTodo(todoId) },
                        onRefresh = { refreshData() }
                    )
                }
            }
        }
    }
    
    private fun bindToTodoService() {
        val intent = Intent("com.example.server.TodoService").apply {
            setPackage(packageName)
        }
        
        try {
            val result = bindService(intent, connection, Context.BIND_AUTO_CREATE)
            Log.d("MainActivity", "Bind TodoService attempt: $result")
        } catch (e: Exception) {
            Log.e("MainActivity", "Error binding TodoService", e)
        }
    }
    
    private fun refreshData() {
        try {
            todos = todoService?.getAllTodos() ?: emptyList()
            todoCount = todoService?.getTodoCount() ?: 0
            completedCount = todoService?.getCompletedCount() ?: 0
        } catch (e: Exception) {
            Log.e("MainActivity", "Error refreshing data", e)
        }
    }
    
    private fun addTodo(title: String, description: String) {
        try {
            todoService?.addTodo(title, description)
            refreshData()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error adding todo", e)
        }
    }
    
    private fun toggleComplete(todoId: String) {
        try {
            todoService?.toggleComplete(todoId)
            refreshData()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error toggling complete", e)
        }
    }
    
    private fun deleteTodo(todoId: String) {
        try {
            todoService?.deleteTodo(todoId)
            refreshData()
        } catch (e: Exception) {
            Log.e("MainActivity", "Error deleting todo", e)
        }
    }
    
    override fun onDestroy() {
        if (isServiceBound) {
            unbindService(connection)
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoManagerScreen(
    modifier: Modifier = Modifier,
    todos: List<TodoItem>,
    todoCount: Int,
    completedCount: Int,
    isServiceBound: Boolean,
    onAddTodo: (String, String) -> Unit,
    onToggleComplete: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // 統計情報カード
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Server Status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Total: $todoCount",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Completed: $completedCount",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Pending: ${todoCount - completedCount}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "PID: ${Process.myPid()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (isServiceBound) "Service: Connected" else "Service: Disconnected",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isServiceBound) Color(0xFF4CAF50) else Color(0xFFF44336)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "📱 Clients can connect to view these todos in real-time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // アクションボタン
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f),
                enabled = isServiceBound
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add TODO")
            }
            
            OutlinedButton(
                onClick = onRefresh,
                enabled = isServiceBound
            ) {
                Text("Refresh")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // TODOリスト
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            LazyColumn(
                modifier = Modifier.padding(8.dp)
            ) {
                items(todos, key = { it.id }) { todo ->
                    TodoItemCard(
                        todo = todo,
                        onToggleComplete = { onToggleComplete(todo.id) },
                        onDelete = { onDeleteTodo(todo.id) }
                    )
                }
                
                if (todos.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No todos yet. Add one above!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
    
    if (showAddDialog) {
        AddTodoDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, description ->
                onAddTodo(title, description)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TodoItemCard(
    todo: TodoItem,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (todo.isCompleted) 
                MaterialTheme.colorScheme.surfaceVariant 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // チェックボックス
            IconButton(onClick = onToggleComplete) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = if (todo.isCompleted) "Mark incomplete" else "Mark complete",
                    tint = if (todo.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
            
            // TODOテキスト
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                    color = if (todo.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                if (todo.description.isNotEmpty()) {
                    Text(
                        text = todo.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null
                    )
                }
            }
            
            // 削除ボタン
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New TODO") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(title.trim(), description.trim()) },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}