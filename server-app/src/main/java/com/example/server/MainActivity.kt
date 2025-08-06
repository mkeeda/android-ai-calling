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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.common.IRemoteService
import com.example.server.ui.theme.ServerAppTheme

class MainActivity : ComponentActivity() {
    private var remoteService: IRemoteService? = null
    private var isServiceBound by mutableStateOf(false)
    private var connectionLog by mutableStateOf(mutableListOf<String>())
    
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remoteService = IRemoteService.Stub.asInterface(service)
            isServiceBound = true
            addLog("Service connected: ${name?.className}")
        }
        
        override fun onServiceDisconnected(name: ComponentName?) {
            remoteService = null
            isServiceBound = false
            addLog("Service disconnected: ${name?.className}")
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        addLog("Server App started - PID: ${Process.myPid()}")
        
        setContent {
            ServerAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ServerScreen(
                        modifier = Modifier.padding(innerPadding),
                        isServiceBound = isServiceBound,
                        connectionLog = connectionLog,
                        onBindService = { bindToRemoteService() },
                        onUnbindService = { unbindFromRemoteService() },
                        onTestService = { testRemoteService() },
                        onClearLog = { clearLog() }
                    )
                }
            }
        }
    }
    
    private fun addLog(message: String) {
        Log.d("ServerApp", message)
        connectionLog = (connectionLog + "${System.currentTimeMillis()}: $message").toMutableList()
    }
    
    private fun clearLog() {
        connectionLog = mutableListOf()
    }
    
    private fun bindToRemoteService() {
        val intent = Intent("com.example.server.RemoteService").apply {
            setPackage(packageName)
        }
        
        val result = bindService(intent, connection, Context.BIND_AUTO_CREATE)
        addLog("Bind service attempt: $result")
    }
    
    private fun unbindFromRemoteService() {
        if (isServiceBound) {
            unbindService(connection)
            addLog("Service unbound")
        }
    }
    
    private fun testRemoteService() {
        try {
            val result1 = remoteService?.add(10, 20)
            addLog("add(10, 20) = $result1")
            
            val result2 = remoteService?.processText("Server Test")
            addLog("processText result: $result2")
            
            val pid = remoteService?.pid
            addLog("Remote service PID: $pid")
            
        } catch (e: Exception) {
            addLog("Error testing service: ${e.message}")
        }
    }
    
    override fun onDestroy() {
        if (isServiceBound) {
            unbindService(connection)
        }
        super.onDestroy()
    }
}

@Composable
fun ServerScreen(
    modifier: Modifier = Modifier,
    isServiceBound: Boolean,
    connectionLog: List<String>,
    onBindService: () -> Unit,
    onUnbindService: () -> Unit,
    onTestService: () -> Unit,
    onClearLog: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "AIDL Server App",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Server Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Process ID: ${Process.myPid()}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Package: com.example.server",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Service Action: com.example.server.RemoteService",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Service runs in separate process: :remote",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isServiceBound) 
                    MaterialTheme.colorScheme.secondaryContainer 
                else 
                    MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Local Service Connection",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Status: ${if (isServiceBound) "Connected" else "Not Connected"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onBindService,
                modifier = Modifier.weight(1f),
                enabled = !isServiceBound
            ) {
                Text("Bind Service")
            }
            
            Button(
                onClick = onUnbindService,
                modifier = Modifier.weight(1f),
                enabled = isServiceBound
            ) {
                Text("Unbind Service")
            }
        }
        
        Button(
            onClick = onTestService,
            modifier = Modifier.fillMaxWidth(),
            enabled = isServiceBound
        ) {
            Text("Test AIDL Methods")
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connection Log",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            
            TextButton(onClick = onClearLog) {
                Text("Clear")
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                if (connectionLog.isEmpty()) {
                    Text(
                        text = "No log entries yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    connectionLog.takeLast(20).forEach { logEntry ->
                        Text(
                            text = logEntry,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}