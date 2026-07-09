package com.recommendation.music.service;

import com.recommendation.music.calculator.UserAffinityCalculator;
import com.recommendation.music.model.ScoredSong;
import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class RecommendationService {
    private final UserAffinityCalculator affinityCalculator;

    public RecommendationService(UserAffinityCalculator affinityCalculator) {
        this.affinityCalculator = affinityCalculator;
    }

    // Top-k songs not already in the user's playlist, ranked by UAS desc, tie-broken by name
    public List<ScoredSong> recommend(User user, List<Song> library, int k) {
        if (k < 0) {
            throw new IllegalArgumentException("k cannot be negative");
        }
        Set<Song> alreadyInPlaylist = new HashSet<>(user.getPlaylist());

        return library.stream()
                .filter(song -> !alreadyInPlaylist.contains(song))
                .map(song -> new ScoredSong(song, affinityCalculator.calculateUas(user, song)))
                .sorted(Comparator.comparingDouble(ScoredSong::score).reversed()
                        .thenComparing(scored -> scored.song().getName()))
                .limit(k)
                .collect(Collectors.toList());
    }
}
