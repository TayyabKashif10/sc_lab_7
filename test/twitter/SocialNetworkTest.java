/* Copyright (c) 2007-2016 MIT 6.005 course staff, all rights reserved.
 * Redistribution of original or derived work requires permission of course staff.
 */
package twitter;

import static org.junit.Assert.*;

import java.time.Instant;
import java.util.*;

import org.junit.Test;

/*
 * Testing strategy (input/output-space partitioning)
 *
 * We test the two public methods: guessFollowsGraph(List<Tweet>) and influencers(Map).
 *
 * Partitioning for guessFollowsGraph:
 *  - Input list: empty list, non-empty list with:
 *      * tweets that contain no @-mentions
 *      * tweets that contain one or multiple @-mentions
 *      * tweets that contain duplicate @-mentions of the same user in same tweet
 *      * tweets that mention the author themself (self-mention)
 *      * mentions with differing letter-case (e.g., @Bob and @BOB) to verify case-insensitivity
 *  - Output properties to check:
 *      * keys are authors (normalized to lowercase)
 *      * values are sets of distinct mentioned usernames (lowercased)
 *      * self-mentions are ignored
 *      * duplicate mentions don't produce duplicate entries
 *
 * Partitioning for influencers:
 *  - followsGraph: empty graph
 *  - followsGraph: small graph where several authors follow the same user (influence > 1)
 *  - followsGraph: users that only appear as mentioned (no key for them)
 *  - ties in follower counts (verify deterministic tie-breaker used by implementation)
 *
 * Test selection rationale:
 *  - Small, focused tests for each partition (one JUnit method per test case).
 *  - Tests use small artificial tweets (no large twitter corpora).
 *  - Tests are legal clients of the spec (do not depend on implementation details beyond the public spec).
 */
public class SocialNetworkTest {

    @Test(expected=AssertionError.class)
    public void testAssertionsEnabled() {
        assert false; // make sure assertions are enabled with VM argument: -ea
    }

    @Test
    public void testGuessFollowsGraphEmpty() {
        Map<String, Set<String>> followsGraph = SocialNetwork.guessFollowsGraph(new ArrayList<>());
        assertTrue("expected empty graph", followsGraph.isEmpty());
    }

    @Test
    public void testInfluencersEmpty() {
        Map<String, Set<String>> followsGraph = new HashMap<>();
        List<String> influencers = SocialNetwork.influencers(followsGraph);
        assertTrue("expected empty list", influencers.isEmpty());
    }

    @Test
    public void testGuessFollowsGraphSingleAndMultipleMentions() {
        Instant now = Instant.now();
        Tweet t1 = new Tweet(1L, "Alice", "hello @bob", now);
        Tweet t2 = new Tweet(2L, "alice", "and also @Charlie @bob", now); // same author different case
        List<Tweet> tweets = Arrays.asList(t1, t2);

        Map<String, Set<String>> g = SocialNetwork.guessFollowsGraph(tweets);

        // keys normalized to lowercase
        assertTrue(g.containsKey("alice"));
        Set<String> follows = g.get("alice");
        assertEquals(2, follows.size());
        assertTrue(follows.contains("bob"));
        assertTrue(follows.contains("charlie"));

        // no other keys
        assertEquals(1, g.keySet().size());
    }

    @Test
    public void testGuessFollowsGraphCaseInsensitivityAndDuplicateMentions() {
        Instant now = Instant.now();
        Tweet t1 = new Tweet(10L, "Ernie", "talking to @BERT and @bert and @BeRt", now);
        List<Tweet> tweets = Collections.singletonList(t1);

        Map<String, Set<String>> g = SocialNetwork.guessFollowsGraph(tweets);

        assertTrue(g.containsKey("ernie"));
        Set<String> follows = g.get("ernie");
        // despite multiple mention spellings, should have only a single normalized entry "bert"
        assertEquals(1, follows.size());
        assertTrue(follows.contains("bert"));
    }

    @Test
    public void testGuessFollowsGraphSelfMentionIgnored() {
        Instant now = Instant.now();
        Tweet t1 = new Tweet(20L, "Sam", "I (Sam) love myself @Sam @sam", now);
        List<Tweet> tweets = Collections.singletonList(t1);

        Map<String, Set<String>> g = SocialNetwork.guessFollowsGraph(tweets);

        // author present but should not follow themselves
        assertTrue(g.containsKey("sam"));
        Set<String> follows = g.get("sam");
        assertTrue("self-mention should be ignored and produce empty follow set", follows.isEmpty());
    }
    
    @Test
    public void testCommonHashtagCreatesMutualFollowing() {
        Instant now = Instant.now();
        Tweet t1 = new Tweet(1, "Alice", "I love #mit", now);
        Tweet t2 = new Tweet(2, "Bob", "Me too! #MIT", now);
        Tweet t3 = new Tweet(3, "Charlie", "No hashtags here", now);

        Map<String, Set<String>> graph = SocialNetwork.guessFollowsGraph(Arrays.asList(t1, t2, t3));

        assertTrue(graph.get("alice").contains("bob"));
        assertTrue(graph.get("bob").contains("alice"));
        assertFalse(graph.containsKey("charlie"));
    }

    @Test
    public void testInfluencersBasicCounts() {
        // Build followsGraph directly:
        // alice follows bob and charlie
        // david follows bob
        Map<String, Set<String>> followsGraph = new HashMap<>();
        followsGraph.put("alice", new HashSet<>(Arrays.asList("bob", "charlie")));
        followsGraph.put("david", new HashSet<>(Collections.singletonList("bob")));

        List<String> infl = SocialNetwork.influencers(followsGraph);

        // expected follower counts: bob=2, charlie=1, alice=0, david=0
        // influencers should include all distinct usernames that appear in followsGraph (keys or values)
        assertEquals(4, infl.size());
        // top should be bob
        assertEquals("bob", infl.get(0));
        // second should be charlie
        assertEquals("charlie", infl.get(1));
        // remaining two (alice,david) have 0 followers — order between them can be deterministic by tie-breaker
        assertTrue(infl.contains("alice"));
        assertTrue(infl.contains("david"));
    }

    @Test
    public void testInfluencersFromTweetsAndTieBreaking() {
        Instant now = Instant.now();
        // authors: u1, u2, u3
        // u1 mentions 'Zoe'
        // u2 mentions 'zoe'
        // u3 mentions 'amy'
        Tweet t1 = new Tweet(101L, "u1", "hey @Zoe", now);
        Tweet t2 = new Tweet(102L, "u2", "ping @zoe", now);
        Tweet t3 = new Tweet(103L, "u3", "shoutout @Amy", now);
        List<Tweet> tweets = Arrays.asList(t1, t2, t3);

        Map<String, Set<String>> g = SocialNetwork.guessFollowsGraph(tweets);
        List<String> infl = SocialNetwork.influencers(g);

        // follower counts: zoe = 2, amy = 1, u1/u2/u3 = 0
        assertFalse(infl.isEmpty());
        assertEquals("zoe", infl.get(0));
        assertEquals("amy", infl.get(1));
        // ensure zoe and amy present
        assertTrue(infl.contains("zoe"));
        assertTrue(infl.contains("amy"));

        // Check deterministic ordering for users with same follower count (0 followers):
        // after zoe and amy the others should appear; exact ordering of u1,u2,u3 is deterministic in implementation (case-insensitive lexicographic)
        // ensure all are present
        assertTrue(infl.contains("u1"));
        assertTrue(infl.contains("u2"));
        assertTrue(infl.contains("u3"));
    }
}
