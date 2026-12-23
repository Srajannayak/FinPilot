import express from "express";
import { getSummary, getByCategory, getMonthly, getInsights } from "../controllers/analyticsController.js";
import protect from "../middleware/authMiddleware.js";

const router = express.Router();
router.use(protect);

router.get("/summary", getSummary);
router.get("/by-category", getByCategory);
router.get("/monthly", getMonthly);
router.get("/insights", getInsights);

export default router;
