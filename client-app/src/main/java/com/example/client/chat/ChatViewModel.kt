package com.example.client.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.ITodoService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {
    
    private val chatRepository = ChatRepository()
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    
    fun setTodoService(service: ITodoService?) {
        chatRepository.setTodoService(service)
        _isConnected.value = service != null
        
        if (service != null && _messages.value.isEmpty()) {
            addSystemMessage("TODO管理サービスに接続しました。どのようなお手伝いができますか？")
        }
    }
    
    fun updateInputText(text: String) {
        _inputText.value = text
    }
    
    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty() || _isLoading.value) return
        
        // ユーザーメッセージを追加
        addUserMessage(text)
        _inputText.value = ""
        _isLoading.value = true
        
        // ローディングメッセージを追加
        val loadingMessage = ChatMessage.Loading()
        _messages.value = _messages.value + loadingMessage
        
        viewModelScope.launch {
            val result = chatRepository.sendMessage(text)
            
            // ローディングメッセージを削除
            _messages.value = _messages.value.filterNot { it === loadingMessage }
            
            when (result) {
                is ChatResult.Success -> {
                    addAssistantMessage(result.assistantText)
                }
                is ChatResult.Error -> {
                    addErrorMessage(result.message)
                }
            }
            
            _isLoading.value = false
        }
    }
    
    fun clearChat() {
        _messages.value = emptyList()
        chatRepository.clearHistory()
        
        if (_isConnected.value) {
            addSystemMessage("チャットをクリアしました。新しい会話を始めましょう。")
        }
    }
    
    private fun addUserMessage(text: String) {
        _messages.value = _messages.value + ChatMessage.User(text)
    }
    
    private fun addAssistantMessage(text: String) {
        _messages.value = _messages.value + ChatMessage.Assistant(text)
    }
    
    private fun addSystemMessage(text: String) {
        _messages.value = _messages.value + ChatMessage.System(text)
    }
    
    private fun addErrorMessage(text: String) {
        _messages.value = _messages.value + ChatMessage.Error(text)
    }
}