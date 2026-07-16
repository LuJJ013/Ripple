package com.jjlu.aiassistant.util;

public class UserContext {

    private static final ThreadLocal<String>
            USER_THREAD_LOCAL =
            new ThreadLocal<>();

    public static void setUsername(
            String username){

        USER_THREAD_LOCAL.set(username);
    }

    public static String getUsername(){

        return USER_THREAD_LOCAL.get();
    }

    public static void remove(){

        USER_THREAD_LOCAL.remove();
    }
}