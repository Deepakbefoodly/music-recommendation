package com.recommendation.music.calculator;

import com.recommendation.music.model.Song;

public interface SimilarityCalculator {
    double calculate(Song a, Song b);
}
