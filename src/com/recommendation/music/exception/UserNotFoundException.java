package com.recommendation.music.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String name) { super("No user found with name: " + name); }
}