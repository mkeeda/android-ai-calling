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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.client.ui.theme.ClientAppTheme
import com.example.common.IRemoteService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var remoteService: IRemoteService? = null
    private var isConnected by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Not connected")
    private var lastResult by mutableStateOf("")

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            remoteService = IRemoteService.Stub.asInterface(service)
            isConnected = true
            statusMessage = "Connected to Remote Service"
            Log.d("MainActivity", "Service connected")
        }

        override fun onServiceDisconnected(className: ComponentName) {
            remoteService = null
            isConnected = false
            statusMessage = "Disconnected from Remote Service"
            Log.d("MainActivity", "Service disconnected")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClientAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding),
                        isConnected = isConnected,
                        statusMessage = statusMessage,
                        lastResult = lastResult,
                        onConnect = { connectToService() },
                        onDisconnect = { disconnectFromService() },
                        onCallAdd = { callAddMethod() },
                        onCallProcessText = { callProcessTextMethod() },
                        onGetPid = { getPid() }
                    )
                }
            }
        }
    }

    private fun connectToService() {
        val intent = Intent("com.example.server.RemoteService").apply {
            setPackage("com.example.server")
        }
        
        try {
            val result = bindService(intent, connection, Context.BIND_AUTO_CREATE)
            if (!result) {
                statusMessage = "Failed to bind service - Server app may not be installed"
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
        }
    }

    private fun callAddMethod() {
        try {
            val result = remoteService?.add(5, 3)
            lastResult = "5 + 3 = $result"
        } catch (e: RemoteException) {
            lastResult = "Error calling add: ${e.message}"
            Log.e("MainActivity", "Error calling add", e)
        }
    }

    private fun callProcessTextMethod() {
        try {
            val result = remoteService?.processText("Hello AIDL")
            lastResult = result ?: "null response"
        } catch (e: RemoteException) {
            lastResult = "Error calling processText: ${e.message}"
            Log.e("MainActivity", "Error calling processText", e)
        }
    }

    private fun getPid() {
        try {
            val remotePid = remoteService?.pid
            val localPid = Process.myPid()
            lastResult = "Client PID: $localPid\nServer PID: $remotePid"
        } catch (e: RemoteException) {
            lastResult = "Error getting PID: ${e.message}"
            Log.e("MainActivity", "Error getting PID", e)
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
    modifier: Modifier = Modifier,
    isConnected: Boolean,
    statusMessage: String,
    lastResult: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onCallAdd: () -> Unit,
    onCallProcessText: () -> Unit,
    onGetPid: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "AIDL Client App",
            style = MaterialTheme.typography.headlineMedium
        )
        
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
                    text = "Connection Status",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onConnect,
                modifier = Modifier.weight(1f),
                enabled = !isConnected
            ) {
                Text("Connect")
            }
            
            Button(
                onClick = onDisconnect,
                modifier = Modifier.weight(1f),
                enabled = isConnected
            ) {
                Text("Disconnect")
            }
        }
        
        Divider()
        
        Text(
            text = "AIDL Methods",
            style = MaterialTheme.typography.titleMedium
        )
        
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCallAdd,
                modifier = Modifier.fillMaxWidth(),
                enabled = isConnected
            ) {
                Text("Call add(5, 3)")
            }
            
            Button(
                onClick = onCallProcessText,
                modifier = Modifier.fillMaxWidth(),
                enabled = isConnected
            ) {
                Text("Call processText(\"Hello AIDL\")")
            }
            
            Button(
                onClick = onGetPid,
                modifier = Modifier.fillMaxWidth(),
                enabled = isConnected
            ) {
                Text("Get Process IDs")
            }
        }
        
        if (lastResult.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Result",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = lastResult,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}