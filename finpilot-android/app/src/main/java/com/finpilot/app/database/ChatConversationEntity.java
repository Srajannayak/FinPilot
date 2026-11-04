package com.finpilot.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.UUID;

/**
 * Room entity for persisting AI Coach conversations across app restarts and updates.
 */
@Entity(tableName = "chat_conversations")
public class ChatConversationEntity {

    @PrimaryKey
    @NonNull
    public String id;                 // Unique UUID

    public String title;              // e.g. "Can I afford a GT650?", "Goa Trip Planning"
    public long createdAt;            // Epoch ms
    public long lastMessageAt;        // Epoch ms
    public boolean isArchived;

    public ChatConversationEntity() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = System.currentTimeMillis();
        this.lastMessageAt = System.currentTimeMillis();
        this.title = "New Conversation";
        this.isArchived = false;
    }

    @androidx.room.Ignore
    public ChatConversationEntity(@NonNull String id, String title) {
        this.id = id;
        this.title = title;
        this.createdAt = System.currentTimeMillis();
        this.lastMessageAt = System.currentTimeMillis();
        this.isArchived = false;
    }
}
