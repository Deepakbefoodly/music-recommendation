package com.recommendation.music.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Song {
    private final String name;
    //    a Map<String, Object> of attributes (genre, tempo, singer, ...).
    //    Using a map instead of fixed fields means adding popularityScore or
    //    releaseYear later needs zero changes to the similarity logic — it's just one more key
    private final Map<String, Object> attributes;

    public Song(String name, Map<String, Object> attributes) {
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.attributes = new LinkedHashMap<>(attributes);
    }

    public String getName() {
        return name;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Song)) return false;
        return name.equals((((Song) obj).name));
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
