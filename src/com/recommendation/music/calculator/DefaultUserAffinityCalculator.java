package com.recommendation.music.calculator;

import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;

import java.util.List;

public class DefaultUserAffinityCalculator implements UserAffinityCalculator {
    private final SimilarityCalculator similarityCalculator;

    public DefaultUserAffinityCalculator(SimilarityCalculator similarityCalculator) {
        this.similarityCalculator = similarityCalculator;
    }

    // UPS = sum(SI(si,s))/n, where n = size of playlist, si = each song in playlist
    @Override
    public double calculateUps(User user, Song song) {
        List<Song> playlist = user.getPlaylist();
        if (playlist.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (Song playlistSong : playlist) {
            total += similarityCalculator.calculate(playlistSong, song);
        }
        return total / playlist.size();
    }

    // UFPS = Number of friends with s in their playlist / Total number of friends
    @Override
    public double calculateUfps(User user, Song song) {
        List<User> friends = user.getFriends();
        if (friends.isEmpty()) {
            return 0.0;
        }
        long friendsWithSong = friends.stream()
                .filter(friend -> friend.getPlaylist().contains(song))
                .count();
        return (double) friendsWithSong / friends.size();
    }

    // UAS = UPS + UFPS
    @Override
    public double calculateUas(User user, Song song) {
        return calculateUps(user, song) + calculateUfps(user, song);
    }
}
