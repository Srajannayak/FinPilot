import ChatConversation from "../models/ChatConversation.js";
import { generateFinReply } from "../services/finCoachService.js";

const WELCOME_MESSAGE = {
  role: "assistant",
  content:
    "Yo! I'm Fin. 😎\n\nAsk me anything about your money, recent spending, or whether that 2 AM impulse buy is actually a good idea.",
};

// GET /api/chat/conversations
export const getConversations = async (req, res) => {
  try {
    const conversations = await ChatConversation.find({ user: req.user.id })
      .sort({ updatedAt: -1 })
      .select("title messages createdAt updatedAt");

    res.json(
      conversations.map((c) => ({
        _id: c._id,
        title: c.title,
        messageCount: c.messages.length,
        lastMessage: c.messages.length > 0 ? c.messages[c.messages.length - 1].content : "",
        updatedAt: c.updatedAt,
        createdAt: c.createdAt,
      }))
    );
  } catch (error) {
    console.error("Get conversations error:", error.message);
    res.status(500).json({ message: "Server error fetching conversations" });
  }
};

// POST /api/chat/conversations
export const createConversation = async (req, res) => {
  try {
    const conversation = await ChatConversation.create({
      user: req.user.id,
      title: req.body.title ? String(req.body.title).trim() : "Chat with Fin",
      messages: [WELCOME_MESSAGE],
    });
    res.status(201).json(conversation);
  } catch (error) {
    console.error("Create conversation error:", error.message);
    res.status(500).json({ message: "Server error creating conversation" });
  }
};

// GET /api/chat/conversations/:id
export const getConversationById = async (req, res) => {
  try {
    const conversation = await ChatConversation.findOne({
      _id: req.params.id,
      user: req.user.id,
    });
    if (!conversation) return res.status(404).json({ message: "Conversation not found" });
    res.json(conversation);
  } catch (error) {
    console.error("Get conversation error:", error.message);
    res.status(500).json({ message: "Server error fetching conversation" });
  }
};

// DELETE /api/chat/conversations/:id
export const deleteConversation = async (req, res) => {
  try {
    const conversation = await ChatConversation.findOne({
      _id: req.params.id,
      user: req.user.id,
    });
    if (!conversation) return res.status(404).json({ message: "Conversation not found" });
    await conversation.deleteOne();
    res.json({ message: "Conversation deleted" });
  } catch (error) {
    console.error("Delete conversation error:", error.message);
    res.status(500).json({ message: "Server error deleting conversation" });
  }
};

// POST /api/chat/conversations/:id/clear
export const clearConversation = async (req, res) => {
  try {
    const conversation = await ChatConversation.findOne({
      _id: req.params.id,
      user: req.user.id,
    });
    if (!conversation) return res.status(404).json({ message: "Conversation not found" });

    conversation.messages = [WELCOME_MESSAGE];
    await conversation.save();
    res.json(conversation);
  } catch (error) {
    console.error("Clear conversation error:", error.message);
    res.status(500).json({ message: "Server error clearing conversation" });
  }
};

// POST /api/chat/message
export const sendMessage = async (req, res) => {
  try {
    const { conversationId, message } = req.body;
    if (!message || !String(message).trim()) {
      return res.status(400).json({ message: "Message cannot be empty" });
    }

    const userText = String(message).trim();
    let conversation = null;

    if (conversationId) {
      conversation = await ChatConversation.findOne({
        _id: conversationId,
        user: req.user.id,
      });
    }

    if (!conversation) {
      conversation = await ChatConversation.create({
        user: req.user.id,
        title: userText.slice(0, 40) + (userText.length > 40 ? "…" : ""),
        messages: [WELCOME_MESSAGE],
      });
    } else if (conversation.messages.filter((m) => m.role === "user").length === 0) {
      conversation.title = userText.slice(0, 40) + (userText.length > 40 ? "…" : "");
    }

    const history = conversation.messages.map((m) => ({ role: m.role, content: m.content }));
    const reply = await generateFinReply(req.user.id, userText, history);

    conversation.messages.push({ role: "user", content: userText, timestamp: new Date() });
    conversation.messages.push({
      role: "assistant",
      content: reply.content,
      meta: { provider: reply.provider, ...(reply.meta || {}) },
      timestamp: new Date(),
    });

    await conversation.save();
    res.json({
      conversation,
      provider: reply.provider,
    });
  } catch (error) {
    console.error("Chat message error:", error.message);
    res.status(500).json({ message: "Server error processing chat message" });
  }
};
