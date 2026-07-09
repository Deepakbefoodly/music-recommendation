package com.recommendation.music.repository;

import com.recommendation.music.exception.SongNotFoundException;
import com.recommendation.music.exception.UserNotFoundException;
import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// in-memory store for songs and users
public class MusicLibrary {
    private final Map<String, Song> songsByName = new ConcurrentHashMap<>();
    private final Map<String, User> usersByName = new ConcurrentHashMap<>();

    public void addSong(Song song) { songsByName.put(song.getName(), song); }
    public void addUser(User user) { usersByName.put(user.getName(), user); }

    public Song getSong(String name) {
        Song song = songsByName.get(name);
        if (song == null) throw new SongNotFoundException(name);
        return song;
    }

    public User getUser(String name) {
        User user = usersByName.get(name);
        if (user == null) throw new UserNotFoundException(name);
        return user;
    }

    public List<Song> getAllSongs() {
        return new ArrayList<>(songsByName.values());
    }
}
