import express from "express";
import { getGoals, createGoal, updateGoal, contributeGoal, deleteGoal } from "../controllers/goalController.js";
import protect from "../middleware/authMiddleware.js";

const router = express.Router();
router.use(protect);

router.get("/", getGoals);
router.post("/", createGoal);
router.put("/:id", updateGoal);
router.post("/:id/contribute", contributeGoal);
router.delete("/:id", deleteGoal);

export default router;
