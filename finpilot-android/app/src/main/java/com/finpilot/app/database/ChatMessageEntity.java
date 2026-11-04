package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Room entity for individual user/AI messages within a conversation.
 */
@Entity(tableName = "chat_messages", indices = {@Index("conversationId")})
public class ChatMessageEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String conversationId;
    public String sender;          // "USER" | "AI"
    public String content;         // Message text
    public long timestamp;         // Epoch ms
    public String intent;          // Intent classified (e.g. AFFORDABILITY, BUDGET_PACE)
    public String style;           // Humor/language style applied

    public ChatMessageEntity() {
        this.timestamp = System.currentTimeMillis();
    }

    @androidx.room.Ignore
    public ChatMessageEntity(String conversationId, String sender, String content, String intent, String style) {
        this();
        this.conversationId = conversationId;
        this.sender = sender;
        this.content = content;
        this.intent = intent;
        this.style = style;
    }
}
