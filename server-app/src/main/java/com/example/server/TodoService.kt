package com.example.server

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import android.util.Log
import com.example.common.ITodoService
import com.example.common.TodoItem
import java.util.concurrent.ConcurrentHashMap

class TodoService : Service() {
    
    private val todos = ConcurrentHashMap<String, TodoItem>()
    
    private val binder = object : ITodoService.Stub() {
        override fun getAllTodos(): MutableList<TodoItem> {
            Log.d("TodoService", "getAllTodos() called - returning ${todos.size} items")
            return todos.values.sortedBy { it.createdAt }.toMutableList()
        }
        
        override fun addTodo(title: String?, description: String?): TodoItem {
            val todoItem = TodoItem(
                title = title ?: "",
                description = description ?: ""
            )
            todos[todoItem.id] = todoItem
            Log.d("TodoService", "addTodo() called - added: ${todoItem.title}")
            return todoItem
        }
        
        override fun updateTodo(id: String?, title: String?, description: String?): Boolean {
            if (id == null) return false
            
            val existingTodo = todos[id] ?: return false
            val updatedTodo = existingTodo.copy(
                title = title ?: existingTodo.title,
                description = description ?: existingTodo.description
            )
            todos[id] = updatedTodo
            Log.d("TodoService", "updateTodo() called - updated: $id")
            return true
        }
        
        override fun toggleComplete(id: String?): Boolean {
            if (id == null) return false
            
            val existingTodo = todos[id] ?: return false
            val updatedTodo = existingTodo.copy(isCompleted = !existingTodo.isCompleted)
            todos[id] = updatedTodo
            Log.d("TodoService", "toggleComplete() called - $id is now ${if (updatedTodo.isCompleted) "completed" else "pending"}")
            return true
        }
        
        override fun deleteTodo(id: String?): Boolean {
            if (id == null) return false
            
            val removed = todos.remove(id)
            Log.d("TodoService", "deleteTodo() called - deleted: $id (success: ${removed != null})")
            return removed != null
        }
        
        override fun getTodoCount(): Int {
            val count = todos.size
            Log.d("TodoService", "getTodoCount() called - returning: $count")
            return count
        }
        
        override fun getCompletedCount(): Int {
            val count = todos.values.count { it.isCompleted }
            Log.d("TodoService", "getCompletedCount() called - returning: $count")
            return count
        }
        
        override fun getPid(): Int {
            val pid = Process.myPid()
            Log.d("TodoService", "getPid() called - returning: $pid")
            return pid
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        Log.d("TodoService", "TodoService created in PID: ${Process.myPid()}")
        
        // サンプルデータを追加
        val sampleTodos = listOf(
            TodoItem(title = "Welcome to TODO sharing!", description = "This todo is managed by Server App"),
            TodoItem(title = "Add more todos in Server App", description = "You can create, edit, and delete todos"),
            TodoItem(title = "View todos in Client App", description = "Client App shows read-only view", isCompleted = true)
        )
        
        sampleTodos.forEach { todo ->
            todos[todo.id] = todo
        }
        Log.d("TodoService", "Added ${sampleTodos.size} sample todos")
    }
    
    override fun onBind(intent: Intent): IBinder {
        Log.d("TodoService", "TodoService bound")
        return binder
    }
    
    override fun onUnbind(intent: Intent?): Boolean {
        Log.d("TodoService", "TodoService unbound")
        return super.onUnbind(intent)
    }
    
    override fun onDestroy() {
        Log.d("TodoService", "TodoService destroyed")
        super.onDestroy()
    }
}