package com.recommendation.music.calculator;

import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;

public interface UserAffinityCalculator {
    double calculateUps(User user, Song song);
    double calculateUfps(User user, Song song);
    double calculateUas(User user, Song song);
}
