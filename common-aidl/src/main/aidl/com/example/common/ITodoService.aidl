package com.example.common;

import com.example.common.TodoItem;

interface ITodoService {
    List<TodoItem> getAllTodos();
    
    TodoItem addTodo(String title, String description);
    
    boolean updateTodo(String id, String title, String description);
    
    boolean toggleComplete(String id);
    
    boolean deleteTodo(String id);
    
    int getTodoCount();
    
    int getCompletedCount();
    
    int getPid();
}