package com.example.messenger.data;

import java.util.Arrays;
import java.util.List;

/**
 * Dummy sample content for the Aether UI demo.
 */
public final class SampleData {
    private SampleData() {} // no instances

    // ── Sample conversations ────────────────────────────────────────────────
    public static final List<Conversation> CONVERSATIONS = Arrays.asList(
        new Conversation("1", "9990000001", "Arjun Reddy",   'A', "Let's finalize the deck tonight",       "11:42 PM", 3, true),
        new Conversation("2", "9990000002", "Priya Sharma",  'P', "Check the Figma link I just shared",    "10:15 PM", 0, true),
        new Conversation("3", "9990000003", "Rohan Kapoor",  'R', "Bro that reel was insane \uD83D\uDE02", "9:08 PM",  1, false),
        new Conversation("4", "9990000004", "Sneha Iyer",    'S', "Meeting moved to 4 PM",                  "7:30 PM",  0, true),
        new Conversation("5", "9990000005", "Kabir Singh",   'K', "I'll send the repo link in a bit",       "6:55 PM",  0, false),
        new Conversation("6", "9990000006", "Diya Patel",    'D', "Happy birthday!! \uD83C\uDF82\uD83C\uDF89", "5:20 PM", 0, false),
        new Conversation("7", "9990000007", "Vikram Nair",   'V', "Can you review my PR?",                  "3:14 PM",  2, true),
        new Conversation("8", "9990000008", "Ananya Reddy",  'A', "Lunch at the usual place?",              "1:00 PM",  0, false)
    );

    // ── Sample chat messages (for conversation #1) ─────────────────────────
    public static final List<ChatMessage> MESSAGES = Arrays.asList(
        new ChatMessage(1,  "Hey, are you free to work on the deck?",                "11:00 PM", false, 1),
        new ChatMessage(2,  "Yeah, give me 10 minutes",                               "11:02 PM", true, 2),
        new ChatMessage(3,  "Cool. I've added the market-size slide already",         "11:05 PM", false, 3),
        new ChatMessage(4,  "Nice, I'll handle the competitive analysis section",     "11:08 PM", true, 4),
        new ChatMessage(5,  "Sounds good. Also check the new color palette I pushed", "11:15 PM", false, 5),
        new ChatMessage(6,  "The amber accent looks \uD83D\uDD25",                   "11:18 PM", true, 6),
        new ChatMessage(7,  "Right? It gives the whole thing a premium feel",         "11:22 PM", false, 7),
        new ChatMessage(8,  "Agreed. Let me push my slides and we can merge",         "11:30 PM", true, 8),
        new ChatMessage(9,  "Perfect. Let's finalize the deck tonight",               "11:42 PM", false, 9),
        new ChatMessage(10, "On it. Should be done in 30 mins \uD83D\uDC4D",         "11:44 PM", true, 10)
    );

    // ── Timeline labels for the time-ribbon ────────────────────────────────
    public static final List<String> TIMELINE_LABELS = Arrays.asList(
        "Today", "Yesterday", "Mon", "Sun", "Sat", "Fri", "Thu", "Last Week", "Mar 1", "Feb 28"
    );
}

