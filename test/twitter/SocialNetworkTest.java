/* Copyright (c) 2007-2016 MIT 6.005 course staff, all rights reserved.
 * Redistribution of original or derived work requires permission of course staff.
 */
package twitter;

import static org.junit.Assert.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

public class SocialNetworkTest {

    /*
     * Testing strategy:
     * 
     * For guessFollowsGraph():
     *  - Partition by number of tweets: none, one, multiple
     *  - Partition by presence of mentions: no mentions, single mention, multiple mentions
     *  - Partition by case: uppercase vs lowercase usernames
     *  - Partition by self-mentions (should be ignored)
     * 
     * For influencers():
     *  - Partition by number of users: none, one, multiple
     *  - Partition by follower counts: ties vs unique counts
     *  - Partition by usernames with different cases (should be case-insensitive)
     */
    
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
    public void testGuessFollowsGraphSingleMention() {
        Instant time = Instant.parse("2020-01-01T00:00:00Z");
        Tweet tweet = new Tweet(1, "alice", "hello @bob", time);
        List<Tweet> tweets = List.of(tweet);

        Map<String, Set<String>> graph = SocialNetwork.guessFollowsGraph(tweets);
        assertTrue("expected alice in graph", graph.containsKey("alice"));
        assertTrue("expected alice follows bob", graph.get("alice").contains("bob"));
    }

    @Test
    public void testGuessFollowsGraphIgnoresSelfMention() {
        Instant time = Instant.parse("2020-01-01T00:00:00Z");
        Tweet tweet = new Tweet(1, "alice", "I am @Alice", time);
        List<Tweet> tweets = List.of(tweet);

        Map<String, Set<String>> graph = SocialNetwork.guessFollowsGraph(tweets);
        assertTrue("expected alice in graph", graph.containsKey("alice"));
        assertTrue("expected alice follows nobody", graph.get("alice").isEmpty());
    }

    @Test
    public void testGuessFollowsGraphMultipleMentionsAndTweets() {
        Instant t1 = Instant.parse("2020-01-01T00:00:00Z");
        Instant t2 = Instant.parse("2020-01-02T00:00:00Z");
        Tweet tweet1 = new Tweet(1, "alice", "hello @bob and @charlie", t1);
        Tweet tweet2 = new Tweet(2, "bob", "hi @alice", t2);
        List<Tweet> tweets = List.of(tweet1, tweet2);

        Map<String, Set<String>> graph = SocialNetwork.guessFollowsGraph(tweets);

        assertTrue("expected alice follows bob", graph.get("alice").contains("bob"));
        assertTrue("expected alice follows charlie", graph.get("alice").contains("charlie"));
        assertTrue("expected bob follows alice", graph.get("bob").contains("alice"));
    }

    @Test
    public void testInfluencersSingleFollower() {
        Map<String, Set<String>> graph = new HashMap<>();
        graph.put("alice", Set.of("bob"));

        List<String> influencers = SocialNetwork.influencers(graph);
        assertEquals("bob should be top influencer", "bob", influencers.get(0));
    }

    @Test
    public void testInfluencersMultipleFollowers() {
        Map<String, Set<String>> graph = new HashMap<>();
        graph.put("alice", Set.of("bob"));
        graph.put("charlie", Set.of("bob", "dave"));
        graph.put("eve", Set.of("bob"));

        List<String> influencers = SocialNetwork.influencers(graph);

        assertEquals("bob should have highest followers", "bob", influencers.get(0));
        assertTrue("dave should be in list", influencers.contains("dave"));
        assertTrue("alice should be in list", influencers.contains("alice"));
    }

    @Test
    public void testInfluencersCaseInsensitive() {
        Map<String, Set<String>> graph = new HashMap<>();
        graph.put("Alice", Set.of("BOB"));
        graph.put("charlie", Set.of("bob"));

        List<String> influencers = SocialNetwork.influencers(graph);
        assertEquals("bob should be top influencer", "bob", influencers.get(0));
    }

    /*
     * Warning: all the tests you write here must be runnable against any
     * SocialNetwork class that follows the spec. It will be run against several
     * staff implementations of SocialNetwork, which will be done by overwriting
     * (temporarily) your version of SocialNetwork with the staff's version.
     * DO NOT strengthen the spec of SocialNetwork or its methods.
     * 
     * In particular, your test cases must not call helper methods of your own
     * that you have put in SocialNetwork, because that means you're testing a
     * stronger spec than SocialNetwork says. If you need such helper methods,
     * define them in a different class. If you only need them in this test
     * class, then keep them in this test class.
     */

}
