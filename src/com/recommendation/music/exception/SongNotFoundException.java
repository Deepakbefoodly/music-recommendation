package com.recommendation.music.exception;

public class SongNotFoundException extends RuntimeException {
    public SongNotFoundException(String name) {
        super("No song found with name: " + name);
    }
}
