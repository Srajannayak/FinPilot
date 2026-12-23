import express from "express";
import protect from "../middleware/authMiddleware.js";
import {
  getConversations,
  createConversation,
  getConversationById,
  deleteConversation,
  clearConversation,
  sendMessage,
} from "../controllers/chatController.js";

const router = express.Router();
router.use(protect);

router.get("/conversations", getConversations);
router.post("/conversations", createConversation);
router.get("/conversations/:id", getConversationById);
router.delete("/conversations/:id", deleteConversation);
router.post("/conversations/:id/clear", clearConversation);
router.post("/message", sendMessage);

export default router;
