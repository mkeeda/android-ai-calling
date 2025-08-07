package com.example.client

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.Process
import android.os.RemoteException
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.client.chat.ChatScreen
import com.example.client.chat.ChatViewModel
import com.example.client.ui.theme.ClientAppTheme
import com.example.common.ITodoService
import com.example.common.TodoItem
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private var todoService: ITodoService? = null
    private var isConnected by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Not connected to Server App")
    private var todos by mutableStateOf(listOf<TodoItem>())
    private var todoCount by mutableStateOf(0)
    private var completedCount by mutableStateOf(0)
    private var serverPid by mutableStateOf(0)
    private var lastRefresh by mutableStateOf("")
    private lateinit var chatViewModel: ChatViewModel

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            todoService = ITodoService.Stub.asInterface(service)
            isConnected = true
            statusMessage = "Connected to Server App's TODO Service"
            refreshData()
            // ChatViewModelにもサービスを設定
            if (::chatViewModel.isInitialized) {
                chatViewModel.setTodoService(todoService)
            }
            Log.d("MainActivity", "TodoService connected")
        }

        override fun onServiceDisconnected(className: ComponentName) {
            todoService = null
            isConnected = false
            statusMessage = "Disconnected from Server App"
            // ChatViewModelにもサービス切断を通知
            if (::chatViewModel.isInitialized) {
                chatViewModel.setTodoService(null)
            }
            Log.d("MainActivity", "TodoService disconnected")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // ChatViewModelを作成
            chatViewModel = viewModel<ChatViewModel>()
            // 初回接続時にサービスを設定
            LaunchedEffect(todoService) {
                chatViewModel.setTodoService(todoService)
            }
            
            ClientAppTheme {
                MainScreen(
                    isConnected = isConnected,
                    statusMessage = statusMessage,
                    todos = todos,
                    todoCount = todoCount,
                    completedCount = completedCount,
                    serverPid = serverPid,
                    lastRefresh = lastRefresh,
                    onConnect = { connectToService() },
                    onDisconnect = { disconnectFromService() },
                    onRefresh = { refreshData() },
                    chatViewModel = chatViewModel
                )
            }
        }
    }

    private fun connectToService() {
        val intent = Intent("com.example.server.TodoService").apply {
            setPackage("com.example.server")
        }
        
        try {
            val result = bindService(intent, connection, Context.BIND_AUTO_CREATE)
            if (!result) {
                statusMessage = "Failed to bind service - Server App may not be installed"
                Log.e("MainActivity", "Failed to bind service")
            }
        } catch (e: Exception) {
            statusMessage = "Error binding service: ${e.message}"
            Log.e("MainActivity", "Error binding service", e)
        }
    }

    private fun disconnectFromService() {
        if (isConnected) {
            unbindService(connection)
            isConnected = false
            statusMessage = "Disconnected"
            todos = emptyList()
            todoCount = 0
            completedCount = 0
        }
    }

    private fun refreshData() {
        try {
            todos = todoService?.getAllTodos() ?: emptyList()
            todoCount = todoService?.getTodoCount() ?: 0
            completedCount = todoService?.getCompletedCount() ?: 0
            serverPid = todoService?.pid ?: 0
            
            val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            lastRefresh = dateFormat.format(Date())
            
            Log.d("MainActivity", "Data refreshed - ${todos.size} todos")
        } catch (e: RemoteException) {
            statusMessage = "Error communicating with service: ${e.message}"
            Log.e("MainActivity", "Error refreshing data", e)
        }
    }

    override fun onDestroy() {
        if (isConnected) {
            unbindService(connection)
        }
        super.onDestroy()
    }
}

@Composable
fun MainScreen(
    isConnected: Boolean,
    statusMessage: String,
    todos: List<TodoItem>,
    todoCount: Int,
    completedCount: Int,
    serverPid: Int,
    lastRefresh: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    chatViewModel: ChatViewModel
) {
    var selectedTab by remember { mutableStateOf(TabItem.TODO_LIST) }
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "TODO Client App",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                TabItem.values().forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(tab.title)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            TabItem.TODO_LIST -> {
                TodoViewerScreen(
                    modifier = Modifier.padding(innerPadding),
                    isConnected = isConnected,
                    statusMessage = statusMessage,
                    todos = todos,
                    todoCount = todoCount,
                    completedCount = completedCount,
                    serverPid = serverPid,
                    lastRefresh = lastRefresh,
                    onConnect = onConnect,
                    onDisconnect = onDisconnect,
                    onRefresh = onRefresh
                )
            }
            TabItem.AI_CHAT -> {
                ChatScreen(
                    viewModel = chatViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

enum class TabItem(val title: String, val icon: ImageVector) {
    TODO_LIST("TODO一覧", Icons.Default.List),
    AI_CHAT("AIチャット", Icons.Default.Add)
}

@Composable
fun TodoViewerScreen(
    modifier: Modifier = Modifier,
    isConnected: Boolean,
    statusMessage: String,
    todos: List<TodoItem>,
    todoCount: Int,
    completedCount: Int,
    serverPid: Int,
    lastRefresh: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // 接続状態カード
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isConnected) 
                    MaterialTheme.colorScheme.primaryContainer 
                else 
                    MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📱 Client Status (Read-Only)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
                
                if (isConnected) {
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "🔗 Inter-Process Communication",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Client PID: ${Process.myPid()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Server PID: $serverPid",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "📊 Server Data",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Total: $todoCount",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Completed: $completedCount",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (lastRefresh.isNotEmpty()) {
                                Text(
                                    text = "Updated: $lastRefresh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // アクションボタン
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isConnected) {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Connect to Server App")
                }
            } else {
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Disconnect")
                }
                
                Button(
                    onClick = onRefresh
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // TODOリスト表示
        Card(
            modifier = Modifier.fillMaxSize(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(8.dp)
            ) {
                // ヘッダー
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📝 TODOs from Server App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                    
                    if (isConnected && todos.isNotEmpty()) {
                        Text(
                            text = "${todos.size} items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                Divider()
                
                // リスト表示
                LazyColumn {
                    items(todos, key = { it.id }) { todo ->
                        TodoViewCard(todo = todo)
                    }
                    
                    if (todos.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isConnected) 
                                        "No todos from Server App yet.\nAdd some in the Server App!" 
                                    else 
                                        "Connect to Server App to view todos",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TodoViewCard(todo: TodoItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (todo.isCompleted) 
                MaterialTheme.colorScheme.surfaceVariant 
            else 
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 完了状態アイコン (読み取り専用)
            Icon(
                Icons.Default.Check,
                contentDescription = if (todo.isCompleted) "Completed" else "Pending",
                tint = if (todo.isCompleted) 
                    MaterialTheme.colorScheme.primary 
                else 
                    MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // TODOテキスト
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                    color = if (todo.isCompleted) 
                        MaterialTheme.colorScheme.onSurfaceVariant 
                    else 
                        MaterialTheme.colorScheme.onSurface
                )
                if (todo.description.isNotEmpty()) {
                    Text(
                        text = todo.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null
                    )
                }
                
                // 作成日時表示
                val dateFormat = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                Text(
                    text = "Created: ${dateFormat.format(Date(todo.createdAt))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            
            // 読み取り専用表示
            Text(
                text = "👁️",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}