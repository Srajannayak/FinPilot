package com.finpilot.app.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * DAO for persisting AI Coach Conversations and Messages.
 */
@Dao
public interface ChatHistoryDao {

    @Query("SELECT * FROM chat_conversations WHERE isArchived = 0 ORDER BY lastMessageAt DESC")
    List<ChatConversationEntity> getAllConversations();

    @Query("SELECT * FROM chat_conversations WHERE id = :id LIMIT 1")
    ChatConversationEntity getConversation(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertConversation(ChatConversationEntity conversation);

    @Update
    void updateConversation(ChatConversationEntity conversation);

    @Query("UPDATE chat_conversations SET title = :title WHERE id = :id")
    void renameConversation(String id, String title);

    @Query("DELETE FROM chat_conversations WHERE id = :id")
    void deleteConversation(String id);

    @Query("DELETE FROM chat_conversations")
    void deleteAllConversations();

    // Messages
    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    List<ChatMessageEntity> getMessagesForConversation(String conversationId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertMessage(ChatMessageEntity message);

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    void deleteMessagesForConversation(String conversationId);

    @Query("DELETE FROM chat_messages")
    void deleteAllMessages();
}
