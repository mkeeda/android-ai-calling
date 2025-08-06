package com.example.common;

interface IRemoteService {
    int add(int a, int b);
    
    String processText(String input);
    
    int getPid();
    
    void basicTypes(int anInt, long aLong, boolean aBoolean, float aFloat,
            double aDouble, String aString);
}