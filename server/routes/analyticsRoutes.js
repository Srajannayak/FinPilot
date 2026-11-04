import express from "express";
import {
  getSummary,
  getByCategory,
  getMonthly,
} from "../controllers/analyticsController.js";
import protect from "../middleware/authMiddleware.js";

const router = express.Router();

router.use(protect);

router.get("/summary", getSummary);
router.get("/by-category", getByCategory);
router.get("/monthly", getMonthly);

export default router;
