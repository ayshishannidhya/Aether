package com.example.messenger.data;

/**
 * Represents a single conversation in the conversation list.
 */
public class Conversation {
    private final String id;
    private final String contactPhone;
    private final String contactName;
    private final char avatarInitial;
    private final String lastMessage;
    private final String timestamp;
    private final int unreadCount;
    private final boolean online;

    public Conversation(String id, String contactPhone, String contactName, char avatarInitial,
                        String lastMessage, String timestamp,
                        int unreadCount, boolean online) {
        this.id = id;
        this.contactPhone = contactPhone;
        this.contactName = contactName;
        this.avatarInitial = avatarInitial;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
        this.unreadCount = unreadCount;
        this.online = online;
    }

    public String getId()           { return id; }
    public String getContactPhone() { return contactPhone; }
    public String getContactName()  { return contactName; }
    public char getAvatarInitial()  { return avatarInitial; }
    public String getLastMessage()  { return lastMessage; }
    public String getTimestamp()    { return timestamp; }
    public int getUnreadCount()     { return unreadCount; }
    public boolean isOnline()       { return online; }
}

