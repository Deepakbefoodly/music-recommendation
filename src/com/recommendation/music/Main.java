package com.recommendation.music;

import com.recommendation.music.calculator.AttributeSimilarityCalculator;
import com.recommendation.music.calculator.DefaultUserAffinityCalculator;
import com.recommendation.music.model.ScoredSong;
import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;
import com.recommendation.music.repository.MusicLibrary;
import com.recommendation.music.service.RecommendationService;

import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        MusicLibrary library = new MusicLibrary();

        library.addSong(song("song1", "AB", "Folk", 60));
        library.addSong(song("song2", "DEF", "Rock", 70));
        library.addSong(song("song3", "AB", "Country", 55));
        library.addSong(song("song4", "XYZ", "Rock", 60));
        library.addSong(song("song5", "XYZ", "Rock", 75));
        library.addSong(song("song6", "AB", "Country", 60));
        library.addSong(song("song7", "DEF", "Indie", 55));

        User personA = new User("PersonA");
        User personB = new User("PersonB");
        User personC = new User("PersonC");
        User personD = new User("PersonD");


        addAll(personA, library, "song1", "song2", "song3");
        addAll(personB, library, "song6", "song7", "song3");
        addAll(personC, library, "song4", "song3", "song6");
        addAll(personD, library, "song7", "song3", "song1", "song2");

        personA.addFriend(personB); personA.addFriend(personC);
        personB.addFriend(personA);
        personB.addFriend(personD);
        personC.addFriend(personA);
        personC.addFriend(personD);
        personD.addFriend(personB); personD.addFriend(personC);

        library.addUser(personA); library.addUser(personB);
        library.addUser(personC);
        library.addUser(personD);

        RecommendationService recommendationService = new RecommendationService(
                new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator()));

        System.out.println("Recommendations for PersonB:");
        List<ScoredSong> recommendations = recommendationService.recommend(personB, library.getAllSongs(), 5);
        for (ScoredSong scored : recommendations) {
            System.out.printf("%s (UAS = %.2f)%n", scored.song().getName(), scored.score());
        }

    }

    private static Song song(String name, String singer, String genre, int tempo) {
        return new Song(name, Map.of("singer", singer, "genre", genre, "tempo", tempo));
    }

    private static void addAll(User user, MusicLibrary library, String... songNames) {
        for (String name : songNames) {
            user.addToPlaylist(library.getSong(name));
        }
    }
}