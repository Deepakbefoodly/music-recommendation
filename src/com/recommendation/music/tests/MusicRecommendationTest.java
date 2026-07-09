package com.recommendation.music.tests;

import com.recommendation.music.calculator.AttributeSimilarityCalculator;
import com.recommendation.music.calculator.DefaultUserAffinityCalculator;
import com.recommendation.music.calculator.UserAffinityCalculator;
import com.recommendation.music.exception.SongNotFoundException;
import com.recommendation.music.exception.UserNotFoundException;
import com.recommendation.music.model.ScoredSong;
import com.recommendation.music.model.Song;
import com.recommendation.music.model.User;
import com.recommendation.music.repository.MusicLibrary;
import com.recommendation.music.service.RecommendationService;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.recommendation.music.tests.TestRunner.*;

public class MusicRecommendationTest {

    public static void main(String[] args) {
        TestRunner.run("original scenario matches expected UAS values and order", MusicRecommendationTest::testOriginalScenario);
        TestRunner.run("user with no friends: UAS collapses to UPS", MusicRecommendationTest::testUserWithNoFriends);
        TestRunner.run("user with empty playlist: UAS collapses to UFPS", MusicRecommendationTest::testUserWithEmptyPlaylist);
        TestRunner.run("recommendations never include songs already in the playlist", MusicRecommendationTest::testExcludesSongsAlreadyInPlaylist);
        TestRunner.run("bonus: new song added to library shows up automatically", MusicRecommendationTest::testNewSongAddedToLibrary);
        TestRunner.run("bonus: new song added to a playlist updates the friend's recommendations", MusicRecommendationTest::testNewSongInPlaylistUpdatesFriend);
        TestRunner.run("k larger than available candidates returns all, doesn't crash", MusicRecommendationTest::testKLargerThanAvailableCandidates);
        TestRunner.run("tied scores are broken alphabetically for determinism", MusicRecommendationTest::testTieBreakingIsAlphabetical);
        TestRunner.run("negative k is rejected", MusicRecommendationTest::testNegativeKRejected);
        TestRunner.run("unknown song name throws", MusicRecommendationTest::testUnknownSongThrows);
        TestRunner.run("unknown user name throws", MusicRecommendationTest::testUnknownUserThrows);

        TestRunner.printSummary();
    }

    private static Song song(String name, String singer, String genre, int tempo) {
        return new Song(name, Map.of("singer", singer, "genre", genre, "tempo", tempo));
    }

    private static void addAll(User user, MusicLibrary library, String... songNames) {
        for (String name : songNames) {
            user.addToPlaylist(library.getSong(name));
        }
    }

    private static void testOriginalScenario() {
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

        personA.addFriend(personB);
        personA.addFriend(personC);
        personB.addFriend(personA);
        personB.addFriend(personD);
        personC.addFriend(personA);
        personC.addFriend(personD);
        personD.addFriend(personB);
        personD.addFriend(personC);

        library.addUser(personA);
        library.addUser(personB);
        library.addUser(personC);
        library.addUser(personD);

        RecommendationService service = new RecommendationService(
                new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator()));
        List<ScoredSong> recommendations = service.recommend(personA, library.getAllSongs(), 4);

        assertEquals(4, recommendations.size(), "should return exactly 4 recommendations");
        assertEquals("song6", recommendations.get(0).song().getName(), "song6 should rank 1st");
        assertApproxEquals(1.44, recommendations.get(0).score(), "song6's UAS should be ~1.44");
        assertEquals("song4", recommendations.get(1).song().getName(), "song4 should rank 2nd (alphabetically before song7 on a tie)");
        assertApproxEquals(0.72, recommendations.get(1).score(), "song4's UAS should be ~0.72");
        assertEquals("song7", recommendations.get(2).song().getName(), "song7 should rank 3rd");
        assertApproxEquals(0.72, recommendations.get(2).score(), "song7's UAS should be ~0.72");
        assertEquals("song5", recommendations.get(3).song().getName(), "song5 should rank 4th");
        assertApproxEquals(0.11, recommendations.get(3).score(), "song5's UAS should be ~0.11");
    }

    private static void testUserWithNoFriends() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("rockA", "AB", "Rock", 60));
        library.addSong(song("rockB", "AB", "Rock", 60));   // identical attrs -> SI = 1.0
        library.addSong(song("folkA", "XYZ", "Folk", 90));  // no attrs shared -> SI = 0.0

        User loner = new User("Loner");
        addAll(loner, library, "rockA");
        library.addUser(loner);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());

        assertApproxEquals(0.0, affinityCalculator.calculateUfps(loner, library.getSong("rockB")), "UFPS must be 0 with no friends, not throw");
        assertApproxEquals(1.0, affinityCalculator.calculateUas(loner, library.getSong("rockB")), "UAS should equal UPS alone (1.0) since UFPS is 0");
        assertApproxEquals(0.0, affinityCalculator.calculateUas(loner, library.getSong("folkA")), "no shared attributes -> UAS should be 0.0");
    }

    private static void testUserWithEmptyPlaylist() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("popHit", "ZZ", "Pop", 120));
        library.addSong(song("obscureTrack", "QQ", "Jazz", 90));

        User newUser = new User("NewUser");
        User friend1 = new User("Friend1");
        User friend2 = new User("Friend2");
        addAll(friend1, library, "popHit");
        addAll(friend2, library, "popHit");
        newUser.addFriend(friend1);
        newUser.addFriend(friend2);
        library.addUser(newUser);
        library.addUser(friend1);
        library.addUser(friend2);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());

        assertApproxEquals(0.0, affinityCalculator.calculateUps(newUser, library.getSong("popHit")), "UPS must be 0 with an empty playlist, not throw");
        assertApproxEquals(1.0, affinityCalculator.calculateUas(newUser, library.getSong("popHit")), "UAS should equal UFPS alone: both friends have popHit");
        assertApproxEquals(0.0, affinityCalculator.calculateUas(newUser, library.getSong("obscureTrack")), "neither friend has obscureTrack -> UAS should be 0.0");
    }

    private static void testExcludesSongsAlreadyInPlaylist() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("inPlaylist", "AB", "Rock", 60));
        library.addSong(song("notInPlaylist", "AB", "Rock", 60));

        User user = new User("User1");
        addAll(user, library, "inPlaylist");
        library.addUser(user);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        RecommendationService service = new RecommendationService(affinityCalculator);
        List<ScoredSong> recommendations = service.recommend(user, library.getAllSongs(), 10);

        assertEquals(1, recommendations.size(), "the song already in the user's playlist should never be recommended back");
        assertEquals("notInPlaylist", recommendations.get(0).song().getName(), "only the song not in the playlist should be returned");
    }

    private static void testNewSongAddedToLibrary() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("existingRock", "AB", "Rock", 60));

        User user = new User("User1");
        addAll(user, library, "existingRock");
        library.addUser(user);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        RecommendationService service = new RecommendationService(affinityCalculator);
        assertEquals(0, service.recommend(user, library.getAllSongs(), 5).size(), "nothing to recommend before the new song exists");

        library.addSong(song("brandNewRock", "AB", "Rock", 60)); // identical attrs -> scores high

        List<ScoredSong> afterAdding = service.recommend(user, library.getAllSongs(), 5);
        assertEquals(1, afterAdding.size(), "the newly added song should be recommended without any other change");
        assertEquals("brandNewRock", afterAdding.get(0).song().getName(), "the new song should be the one recommended");
    }

    private static void testNewSongInPlaylistUpdatesFriend() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("trackX", "AB", "Rock", 60));
        library.addSong(song("trackY", "AB", "Rock", 60));

        User alice = new User("Alice");
        User bob = new User("Bob");
        alice.addFriend(bob);
        bob.addFriend(alice);
        addAll(alice, library, "trackX");
        library.addUser(alice);
        library.addUser(bob);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        assertApproxEquals(0.0, affinityCalculator.calculateUfps(bob, library.getSong("trackY")),
                "before Alice has trackY, Bob's UFPS for trackY should be 0");

        addAll(alice, library, "trackY"); // Alice (Bob's friend) adds trackY

        assertApproxEquals(1.0, affinityCalculator.calculateUfps(bob, library.getSong("trackY")),
                "after Alice adds trackY, Bob's UFPS for trackY should update to 1.0 with no extra step");
    }

    private static void testKLargerThanAvailableCandidates() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("onlySongA", "AB", "Rock", 60));
        library.addSong(song("onlySongB", "AB", "Rock", 60));

        User user = new User("User2");
        library.addUser(user);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        RecommendationService service = new RecommendationService(affinityCalculator);
        List<ScoredSong> results = service.recommend(user, library.getAllSongs(), 100);

        assertEquals(2, results.size(), "requesting k=100 with only 2 candidate songs should return 2, not throw or pad");
    }

    private static void testTieBreakingIsAlphabetical() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("zebra", "AB", "Rock", 60));
        library.addSong(song("apple", "AB", "Rock", 60)); // identical attrs -> same UAS as zebra

        User user = new User("User3");
        library.addUser(user);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        RecommendationService service = new RecommendationService(affinityCalculator);
        List<ScoredSong> results = service.recommend(user, library.getAllSongs(), 5);

        assertEquals("apple", results.get(0).song().getName(), "on a tied score, alphabetically-first name should rank first");
        assertEquals("zebra", results.get(1).song().getName(), "zebra should rank second despite being added to the library first");
    }

    private static void testNegativeKRejected() {
        MusicLibrary library = new MusicLibrary();
        library.addSong(song("song1", "AB", "Rock", 60));
        User user = new User("User4");
        library.addUser(user);

        UserAffinityCalculator affinityCalculator = new DefaultUserAffinityCalculator(new AttributeSimilarityCalculator());
        RecommendationService service = new RecommendationService(affinityCalculator);
        assertThrows(IllegalArgumentException.class,
                () -> service.recommend(user, library.getAllSongs(), -1),
                "a negative k should be rejected rather than silently returning an empty list");
    }

//    private static void testConcurrentPlaylistAdditions() throws InterruptedException {
//        Song song = song("popularSong", "AB", "Rock", 60);
//        User user = new User("ConcurrentUser");
//
//        int threadCount = 20;
//        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
//        CountDownLatch latch = new CountDownLatch(threadCount);
//
//        for (int i = 0; i < threadCount; i++) {
//            pool.submit(() -> {
//                try {
//                    user.addToPlaylist(song);
//                } finally {
//                    latch.countDown();
//                }
//            });
//        }
//        latch.await();
//        pool.shutdown();
//        pool.awaitTermination(5, TimeUnit.SECONDS);
//
//        assertEquals(1, user.getPlaylist().size(), "20 threads adding the same song concurrently should still result in exactly 1 entry, not 20 duplicates");
//    }

//    private static void testConcurrentLibraryAdditions() throws InterruptedException {
//        MusicLibrary library = new MusicLibrary();
//        int threadCount = 50;
//        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
//        CountDownLatch latch = new CountDownLatch(threadCount);
//
//        for (int i = 0; i < threadCount; i++) {
//            final int index = i;
//            pool.submit(() -> {
//                try {
//                    library.addSong(song("song-" + index, "AB", "Rock", 60));
//                } finally {
//                    latch.countDown();
//                }
//            });
//        }
//        latch.await();
//        pool.shutdown();
//        pool.awaitTermination(5, TimeUnit.SECONDS);
//
//        assertEquals(threadCount, library.getAllSongs().size(), "every one of the 50 concurrently-added songs should be present, none lost");
//    }

    private static void testUnknownSongThrows() {
        MusicLibrary library = new MusicLibrary();
        assertThrows(SongNotFoundException.class, () -> library.getSong("does-not-exist"),
                "looking up a song name that was never added should throw a specific exception");
    }

    private static void testUnknownUserThrows() {
        MusicLibrary library = new MusicLibrary();
        assertThrows(UserNotFoundException.class, () -> library.getUser("does-not-exist"),
                "looking up a user name that was never added should throw a specific exception");
    }
}
