package com.example.server

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import android.util.Log
import com.example.common.IRemoteService

class RemoteService : Service() {
    
    private val binder = object : IRemoteService.Stub() {
        override fun add(a: Int, b: Int): Int {
            Log.d("RemoteService", "add($a, $b) called from PID: ${Process.myPid()}")
            return a + b
        }
        
        override fun processText(input: String?): String {
            Log.d("RemoteService", "processText($input) called from PID: ${Process.myPid()}")
            return "Processed: ${input?.uppercase() ?: "null"} (from PID: ${Process.myPid()})"
        }
        
        override fun getPid(): Int {
            Log.d("RemoteService", "getPid() called, returning PID: ${Process.myPid()}")
            return Process.myPid()
        }
        
        override fun basicTypes(
            anInt: Int,
            aLong: Long,
            aBoolean: Boolean,
            aFloat: Float,
            aDouble: Double,
            aString: String?
        ) {
            Log.d("RemoteService", 
                "basicTypes called with: int=$anInt, long=$aLong, " +
                "boolean=$aBoolean, float=$aFloat, double=$aDouble, string=$aString")
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        Log.d("RemoteService", "Service created in PID: ${Process.myPid()}")
    }
    
    override fun onBind(intent: Intent): IBinder {
        Log.d("RemoteService", "Service bound")
        return binder
    }
    
    override fun onUnbind(intent: Intent?): Boolean {
        Log.d("RemoteService", "Service unbound")
        return super.onUnbind(intent)
    }
    
    override fun onDestroy() {
        Log.d("RemoteService", "Service destroyed")
        super.onDestroy()
    }
}