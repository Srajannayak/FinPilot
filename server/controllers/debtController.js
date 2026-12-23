import DebtEntry from "../models/DebtEntry.js";

const computeStatus = (amount, repaidAmount) => {
  if (repaidAmount >= amount) return "settled";
  if (repaidAmount > 0) return "partial";
  return "open";
};

// GET /api/debts
export const getDebts = async (req, res) => {
  try {
    const filter = { user: req.user.id };
    if (req.query.direction && ["lent", "borrowed"].includes(req.query.direction)) {
      filter.direction = req.query.direction;
    }

    const entries = await DebtEntry.find(filter).sort({ createdAt: -1 });
    const allEntries = req.query.direction
      ? await DebtEntry.find({ user: req.user.id })
      : entries;

    const owedToMe = allEntries
      .filter((e) => e.direction === "lent" && e.status !== "settled")
      .reduce((sum, e) => sum + Math.max(0, e.amount - e.repaidAmount), 0);

    const iOwe = allEntries
      .filter((e) => e.direction === "borrowed" && e.status !== "settled")
      .reduce((sum, e) => sum + Math.max(0, e.amount - e.repaidAmount), 0);

    res.json({
      entries: entries.map((e) => ({
        ...e.toObject(),
        remainingAmount: Math.max(0, e.amount - e.repaidAmount),
      })),
      summary: { owedToMe, iOwe },
    });
  } catch (error) {
    console.error("Get debts error:", error.message);
    res.status(500).json({ message: "Server error fetching entries" });
  }
};

// POST /api/debts
export const createDebt = async (req, res) => {
  try {
    const { personName, amount, direction, date, dueDate, reason, notes } = req.body;
    if (!personName || !String(personName).trim() || !amount || Number(amount) <= 0) {
      return res.status(400).json({ message: "Valid person name and positive amount are required" });
    }
    if (!["lent", "borrowed"].includes(direction)) {
      return res.status(400).json({ message: "Direction must be 'lent' or 'borrowed'" });
    }

    const entry = await DebtEntry.create({
      user: req.user.id,
      personName: String(personName).trim(),
      amount: Number(amount),
      repaidAmount: 0,
      direction,
      date: date || Date.now(),
      dueDate: dueDate || null,
      reason: reason ? String(reason).trim() : "",
      notes: notes ? String(notes).trim() : "",
      status: "open",
    });

    res.status(201).json({ ...entry.toObject(), remainingAmount: entry.amount });
  } catch (error) {
    console.error("Create debt error:", error.message);
    res.status(500).json({ message: "Server error creating entry" });
  }
};

// PUT /api/debts/:id
export const updateDebt = async (req, res) => {
  try {
    const entry = await DebtEntry.findOne({ _id: req.params.id, user: req.user.id });
    if (!entry) return res.status(404).json({ message: "Entry not found" });

    const { personName, amount, direction, date, dueDate, reason, notes, status } = req.body;
    if (personName !== undefined && String(personName).trim()) entry.personName = String(personName).trim();
    if (amount !== undefined && Number(amount) > 0) entry.amount = Number(amount);
    if (direction && ["lent", "borrowed"].includes(direction)) entry.direction = direction;
    if (date) entry.date = date;
    if (dueDate !== undefined) entry.dueDate = dueDate || null;
    if (reason !== undefined) entry.reason = String(reason).trim();
    if (notes !== undefined) entry.notes = String(notes).trim();

    if (status === "settled") {
      entry.repaidAmount = entry.amount;
      entry.status = "settled";
    } else {
      entry.status = computeStatus(entry.amount, entry.repaidAmount);
    }

    const updated = await entry.save();
    res.json({
      ...updated.toObject(),
      remainingAmount: Math.max(0, updated.amount - updated.repaidAmount),
    });
  } catch (error) {
    console.error("Update debt error:", error.message);
    res.status(500).json({ message: "Server error updating entry" });
  }
};

// POST /api/debts/:id/repay
export const recordRepayment = async (req, res) => {
  try {
    const entry = await DebtEntry.findOne({ _id: req.params.id, user: req.user.id });
    if (!entry) return res.status(404).json({ message: "Entry not found" });

    const { amount, date, note, markSettled } = req.body;
    const remaining = Math.max(0, entry.amount - entry.repaidAmount);

    const payAmount = markSettled ? remaining : Number(amount);
    if (!payAmount || payAmount <= 0) {
      return res.status(400).json({ message: "Repayment amount must be positive" });
    }
    if (payAmount > remaining + 0.001) {
      return res.status(400).json({
        message: `Repayment cannot exceed remaining balance of ₹${remaining.toFixed(2)}`,
      });
    }

    entry.repayments.push({
      amount: payAmount,
      date: date || Date.now(),
      note: note ? String(note).trim() : markSettled ? "Marked settled" : "Partial repayment",
    });
    entry.repaidAmount = Math.min(entry.amount, Number((entry.repaidAmount + payAmount).toFixed(2)));
    entry.status = computeStatus(entry.amount, entry.repaidAmount);

    const updated = await entry.save();
    res.json({
      ...updated.toObject(),
      remainingAmount: Math.max(0, updated.amount - updated.repaidAmount),
    });
  } catch (error) {
    console.error("Repayment error:", error.message);
    res.status(500).json({ message: "Server error recording repayment" });
  }
};

// DELETE /api/debts/:id
export const deleteDebt = async (req, res) => {
  try {
    const entry = await DebtEntry.findOne({ _id: req.params.id, user: req.user.id });
    if (!entry) return res.status(404).json({ message: "Entry not found" });

    await entry.deleteOne();
    res.json({ message: "Entry deleted successfully" });
  } catch (error) {
    console.error("Delete debt error:", error.message);
    res.status(500).json({ message: "Server error deleting entry" });
  }
};
