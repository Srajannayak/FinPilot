import ScheduledPayment from "../models/ScheduledPayment.js";
import Transaction from "../models/Transaction.js";

const advanceDueDate = (date, frequency) => {
  const next = new Date(date);
  switch (frequency) {
    case "weekly":
      next.setDate(next.getDate() + 7);
      break;
    case "quarterly":
      next.setMonth(next.getMonth() + 3);
      break;
    case "annual":
      next.setFullYear(next.getFullYear() + 1);
      break;
    case "monthly":
    default:
      next.setMonth(next.getMonth() + 1);
      break;
  }
  return next;
};

// GET /api/scheduled
export const getScheduled = async (req, res) => {
  try {
    const filter = { user: req.user.id };
    if (req.query.kind && ["scheduled", "subscription"].includes(req.query.kind)) {
      filter.kind = req.query.kind;
    }

    const items = await ScheduledPayment.find(filter).sort({ nextDueDate: 1 });
    res.json(items);
  } catch (error) {
    console.error("Get scheduled error:", error.message);
    res.status(500).json({ message: "Server error fetching scheduled payments" });
  }
};

// POST /api/scheduled
export const createScheduled = async (req, res) => {
  try {
    const { name, amount, category, kind, frequency, nextDueDate, reminderDays, status, note } = req.body;
    if (!name || !String(name).trim() || !amount || Number(amount) <= 0 || !nextDueDate) {
      return res.status(400).json({ message: "Name, positive amount, and next due date are required" });
    }

    const item = await ScheduledPayment.create({
      user: req.user.id,
      name: String(name).trim(),
      amount: Number(amount),
      category: category ? String(category).trim() : kind === "subscription" ? "Subscriptions" : "Bills & Utilities",
      kind: ["scheduled", "subscription"].includes(kind) ? kind : "scheduled",
      frequency: ["weekly", "monthly", "quarterly", "annual"].includes(frequency) ? frequency : "monthly",
      nextDueDate,
      reminderDays: reminderDays !== undefined ? Number(reminderDays) : 2,
      status: status === "inactive" ? "inactive" : "active",
      note: note ? String(note).trim() : "",
    });

    res.status(201).json(item);
  } catch (error) {
    console.error("Create scheduled error:", error.message);
    res.status(500).json({ message: "Server error creating scheduled payment" });
  }
};

// PUT /api/scheduled/:id
export const updateScheduled = async (req, res) => {
  try {
    const item = await ScheduledPayment.findOne({ _id: req.params.id, user: req.user.id });
    if (!item) return res.status(404).json({ message: "Scheduled payment not found" });

    const { name, amount, category, kind, frequency, nextDueDate, reminderDays, status, note } = req.body;
    if (name !== undefined && String(name).trim()) item.name = String(name).trim();
    if (amount !== undefined && Number(amount) > 0) item.amount = Number(amount);
    if (category !== undefined && String(category).trim()) item.category = String(category).trim();
    if (kind && ["scheduled", "subscription"].includes(kind)) item.kind = kind;
    if (frequency && ["weekly", "monthly", "quarterly", "annual"].includes(frequency)) item.frequency = frequency;
    if (nextDueDate) item.nextDueDate = nextDueDate;
    if (reminderDays !== undefined) item.reminderDays = Number(reminderDays);
    if (status && ["active", "inactive"].includes(status)) item.status = status;
    if (note !== undefined) item.note = String(note).trim();

    const updated = await item.save();
    res.json(updated);
  } catch (error) {
    console.error("Update scheduled error:", error.message);
    res.status(500).json({ message: "Server error updating scheduled payment" });
  }
};

// POST /api/scheduled/:id/pay
export const markScheduledPaid = async (req, res) => {
  try {
    const item = await ScheduledPayment.findOne({ _id: req.params.id, user: req.user.id });
    if (!item) return res.status(404).json({ message: "Scheduled payment not found" });

    const recordTransaction = req.body.recordTransaction !== false;
    const dueSnapshot = new Date(item.nextDueDate);
    const refKey = `sched:${item._id}:${dueSnapshot.toISOString().slice(0, 10)}`;

    // Prevent duplicate payment for the same due cycle
    const alreadyPaid = item.paymentHistory.some((h) => h.reference === refKey);
    if (alreadyPaid) {
      return res.status(409).json({ message: "This billing cycle has already been marked as paid" });
    }

    const paidAt = req.body.paidAt ? new Date(req.body.paidAt) : new Date();
    item.paymentHistory.push({
      amount: item.amount,
      paidAt,
      dueDateSnapshot: dueSnapshot,
      reference: refKey,
    });
    item.lastPaidDate = paidAt;
    item.nextDueDate = advanceDueDate(dueSnapshot, item.frequency);
    await item.save();

    let createdTx = null;
    if (recordTransaction) {
      const existingTx = await Transaction.findOne({ user: req.user.id, sourceReference: refKey });
      if (!existingTx) {
        createdTx = await Transaction.create({
          user: req.user.id,
          type: "expense",
          title: item.name,
          merchant: item.name,
          amount: item.amount,
          category: item.category,
          date: paidAt,
          note: `${item.kind === "subscription" ? "Subscription" : "Scheduled"} payment (${item.frequency})`,
          source: "manual",
          sourceReference: refKey,
          reviewed: true,
          needsAttention: false,
        });
      }
    }

    res.json({ item, transaction: createdTx });
  } catch (error) {
    console.error("Mark scheduled paid error:", error.message);
    res.status(500).json({ message: "Server error marking payment as paid" });
  }
};

// DELETE /api/scheduled/:id
export const deleteScheduled = async (req, res) => {
  try {
    const item = await ScheduledPayment.findOne({ _id: req.params.id, user: req.user.id });
    if (!item) return res.status(404).json({ message: "Scheduled payment not found" });

    await item.deleteOne();
    res.json({ message: "Scheduled payment deleted successfully" });
  } catch (error) {
    console.error("Delete scheduled error:", error.message);
    res.status(500).json({ message: "Server error deleting scheduled payment" });
  }
};
