package com.recommendation.music.exception;

public class DuplicateSongException extends RuntimeException {
    public DuplicateSongException(String name) {
        super("Song already exists in playlist with name: " + name);
    }
}
