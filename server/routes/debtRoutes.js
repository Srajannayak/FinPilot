import express from "express";
import protect from "../middleware/authMiddleware.js";
import { getDebts, createDebt, updateDebt, recordRepayment, deleteDebt } from "../controllers/debtController.js";

const router = express.Router();
router.use(protect);

router.get("/", getDebts);
router.post("/", createDebt);
router.put("/:id", updateDebt);
router.post("/:id/repay", recordRepayment);
router.delete("/:id", deleteDebt);

export default router;
