/* Copyright (c) 2007-2016 MIT 6.005 course staff, all rights reserved.
 * Redistribution of original or derived work requires permission of course staff.
 */
package twitter;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SocialNetwork {

    /**
     * Guess who might follow whom, from evidence found in tweets.
     * 
     * @param tweets a list of tweets providing the evidence, not modified by this
     *               method.
     * @return a social network (as defined above) in which Ernie follows Bert
     *         if and only if there is evidence for it in the given list of
     *         tweets.
     *         One kind of evidence that Ernie follows Bert is if Ernie
     *         @-mentions Bert in a tweet. This must be implemented.
     *         Other kinds of evidence may be used at the implementor's discretion.
     *         All the Twitter usernames in the returned social network must be
     *         either authors or @-mentions in the list of tweets.
     */
    public static Map<String, Set<String>> guessFollowsGraph(List<Tweet> tweets) {
        Map<String, Set<String>> followsGraph = new HashMap<>();

        if (tweets == null || tweets.isEmpty()) {
            return followsGraph;
        }

        Pattern mentionPattern = Pattern.compile("(?i)@([a-z0-9_]+)");
        Pattern hashtagPattern = Pattern.compile("(?i)#([a-z0-9_]+)");

        // Map of hashtag -> authors who used it
        Map<String, Set<String>> hashtagToAuthors = new HashMap<>();

        for (Tweet tweet : tweets) {
            if (tweet == null) continue;

            String author = tweet.getAuthor().toLowerCase(Locale.ROOT);
            String text = tweet.getText();
            if (text == null) continue;

            Set<String> follows = new HashSet<>();
            boolean sawAnyMention = false;

            // --- Mentions evidence ---
            Matcher mentionMatcher = mentionPattern.matcher(text);
            while (mentionMatcher.find()) {
                sawAnyMention = true;
                String mentioned = mentionMatcher.group(1).toLowerCase(Locale.ROOT);
                if (!mentioned.equals(author)) {
                    follows.add(mentioned);
                }
            }

            // If the tweet had any mentions (even only self-mentions), ensure author appears as a key.
            if (sawAnyMention) {
                followsGraph.putIfAbsent(author, new HashSet<>());
                // add all non-self follows found (may be empty)
                if (!follows.isEmpty()) {
                    followsGraph.get(author).addAll(follows);
                }
            }

            // --- Hashtags evidence ---
            Matcher hashtagMatcher = hashtagPattern.matcher(text);
            while (hashtagMatcher.find()) {
                String tag = hashtagMatcher.group(1).toLowerCase(Locale.ROOT);
                hashtagToAuthors.putIfAbsent(tag, new HashSet<>());
                hashtagToAuthors.get(tag).add(author);
            }
        }

        // --- Add mutual follows for shared hashtags ---
        for (Set<String> authors : hashtagToAuthors.values()) {
            if (authors.size() > 1) {
                for (String a : authors) {
                    followsGraph.putIfAbsent(a, new HashSet<>());
                    for (String b : authors) {
                        if (!a.equals(b)) {
                            followsGraph.get(a).add(b);
                        }
                    }
                }
            }
        }

        return followsGraph;
    }

    /**
     * Find the people in a social network who have the greatest influence, in
     * the sense that they have the most followers.
     * 
     * @param followsGraph a social network (as defined above)
     * @return a list of all distinct Twitter usernames in followsGraph, in
     *         descending order of follower count.
     */
    public static List<String> influencers(Map<String, Set<String>> followsGraph) {
        List<String> influencers = new ArrayList<>();

        if (followsGraph == null || followsGraph.isEmpty()) {
            return influencers;
        }

        Map<String, Integer> followerCounts = new HashMap<>();
        Set<String> allUsers = new HashSet<>();

        // Collect all users (authors and mentioned)
        for (Map.Entry<String, Set<String>> entry : followsGraph.entrySet()) {
            String author = entry.getKey().toLowerCase(Locale.ROOT);
            allUsers.add(author);
            for (String followed : entry.getValue()) {
                allUsers.add(followed.toLowerCase(Locale.ROOT));
            }
        }

        // Initialize follower counts
        for (String user : allUsers) {
            followerCounts.put(user, 0);
        }

        // Count followers for each mentioned user
        for (Map.Entry<String, Set<String>> entry : followsGraph.entrySet()) {
            for (String followed : entry.getValue()) {
                String f = followed.toLowerCase(Locale.ROOT);
                followerCounts.put(f, followerCounts.getOrDefault(f, 0) + 1);
            }
        }

        // Sort by follower count descending, then lexicographically (case-insensitive)
        List<String> sortedUsers = new ArrayList<>(allUsers);
        sortedUsers.sort((a, b) -> {
            int cmp = Integer.compare(followerCounts.get(b), followerCounts.get(a));
            if (cmp != 0) return cmp;
            return a.compareToIgnoreCase(b);
        });

        influencers.addAll(sortedUsers);
        return influencers;
    }
}
