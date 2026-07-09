package com.recommendation.music.calculator;

import com.recommendation.music.model.Song;

import java.util.Map;
import java.util.Objects;

// SI(s1, s2) = number of matching attributes / total attributes
public class AttributeSimilarityCalculator implements SimilarityCalculator{
    @Override
    public double calculate(Song a, Song b) {
        Map<String, Object> attrsA = a.getAttributes();
        Map<String, Object> attrsB = b.getAttributes();

        if (attrsA.isEmpty() || attrsB.isEmpty()) return 0.0;

        int matching = 0;
        for (Map.Entry<String, Object> entry : attrsA.entrySet()) {
            if (Objects.equals(entry.getValue(), attrsB.get(entry.getKey()))) {
                matching++;
            }
        }

        return (double) matching / attrsA.size();
    }
}
