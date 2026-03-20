package com.example.messenger.data;

/**
 * Represents a single message inside a chat conversation.
 */
public class ChatMessage {
    private final long id;
    private final String text;
    private final String timestamp;
    private final boolean sent;
    private final long createdAtMillis;

    public ChatMessage(long id, String text, String timestamp, boolean sent, long createdAtMillis) {
        this.id = id;
        this.text = text;
        this.timestamp = timestamp;
        this.sent = sent;
        this.createdAtMillis = createdAtMillis;
    }

    public long getId()             { return id; }
    public String getText()         { return text; }
    public String getTimestamp()    { return timestamp; }
    public boolean isSent()         { return sent; }
    public long getCreatedAtMillis() { return createdAtMillis; }
}

