import express from "express";
import protect from "../middleware/authMiddleware.js";
import {
  getScheduled,
  createScheduled,
  updateScheduled,
  markScheduledPaid,
  deleteScheduled,
} from "../controllers/scheduledController.js";

const router = express.Router();
router.use(protect);

router.get("/", getScheduled);
router.post("/", createScheduled);
router.put("/:id", updateScheduled);
router.post("/:id/pay", markScheduledPaid);
router.delete("/:id", deleteScheduled);

export default router;
