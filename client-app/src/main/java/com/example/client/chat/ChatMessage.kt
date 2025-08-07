package com.example.client.chat

sealed class ChatMessage {
    abstract val timestamp: Long
    
    data class User(
        val text: String,
        override val timestamp: Long = java.lang.System.currentTimeMillis()
    ) : ChatMessage()
    
    data class Assistant(
        val text: String,
        override val timestamp: Long = java.lang.System.currentTimeMillis()
    ) : ChatMessage()
    
    data class System(
        val text: String,
        override val timestamp: Long = java.lang.System.currentTimeMillis()
    ) : ChatMessage()
    
    data class Loading(
        override val timestamp: Long = java.lang.System.currentTimeMillis()
    ) : ChatMessage()
    
    data class Error(
        val text: String,
        override val timestamp: Long = java.lang.System.currentTimeMillis()
    ) : ChatMessage()
}