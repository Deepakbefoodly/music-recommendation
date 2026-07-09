package com.recommendation.music.model;

import com.recommendation.music.exception.DuplicateSongException;

import java.util.*;

public class User {
    private final String name;
    private final Set<Song> playlist = new LinkedHashSet<>(); //Atomic
    private final Set<User> friends = new LinkedHashSet<>();

    public User(String name) {
        this.name = Objects.requireNonNull(name);
    }

    public String getName() {
        return name;
    }

    public synchronized List<Song> getPlaylist() {
        return new ArrayList<>(playlist);
    }

    public synchronized void addToPlaylist(Song song) {
        if (!playlist.contains(song)) {
            playlist.add(song);
        } else {
            throw new DuplicateSongException(song.getName());
        }
    }

    public synchronized List<User> getFriends() {
        return new ArrayList<>(friends);
    }

    public synchronized void addFriend(User friend) {
        if (!friends.contains(friend)) {
            friends.add(friend);
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof User)) return false;
        return name.equals(((User) obj).name);
    }

    @Override
    public int hashCode() { return name.hashCode(); }

    @Override
    public String toString() { return name; }
}
