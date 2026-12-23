import Transaction from "../models/Transaction.js";

// GET /api/transactions
export const getTransactions = async (req, res) => {
  try {
    const filter = { user: req.user.id };
    const { type, category, source, needsAttention, search, startDate, endDate } = req.query;

    if (type && ["income", "expense"].includes(type)) filter.type = type;
    if (category && category !== "all") filter.category = category;
    if (source && ["manual", "sms", "upi", "card", "bank"].includes(source)) filter.source = source;
    if (needsAttention === "true") filter.needsAttention = true;

    if (startDate || endDate) {
      filter.date = {};
      if (startDate) filter.date.$gte = new Date(startDate);
      if (endDate) filter.date.$lte = new Date(endDate);
    }

    if (search && String(search).trim()) {
      const escaped = String(search).trim().replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      const rx = new RegExp(escaped, "i");
      filter.$or = [{ title: rx }, { merchant: rx }, { category: rx }, { note: rx }];
    }

    const transactions = await Transaction.find(filter).sort({ date: -1 });
    res.json(transactions);
  } catch (error) {
    console.error("Get transactions error:", error.message);
    res.status(500).json({ message: "Server error fetching transactions" });
  }
};

// POST /api/transactions
export const createTransaction = async (req, res) => {
  const {
    type,
    title,
    merchant,
    amount,
    category,
    date,
    note,
    source,
    sourceReference,
    account,
    needsAttention,
    reviewed,
  } = req.body;

  try {
    if (!type || !title || !amount || !category) {
      return res.status(400).json({ message: "Please provide type, title, amount, and category" });
    }
    if (!["income", "expense"].includes(type)) {
      return res.status(400).json({ message: "Type must be 'income' or 'expense'" });
    }
    if (Number(amount) <= 0) {
      return res.status(400).json({ message: "Amount must be a positive number" });
    }

    if (sourceReference) {
      const existing = await Transaction.findOne({
        user: req.user.id,
        sourceReference,
      });
      if (existing) {
        return res.status(409).json({
          message: "Duplicate transaction reference already exists",
          transaction: existing,
        });
      }
    }

    const allowedSources = ["manual", "sms", "upi", "card", "bank"];
    const transaction = await Transaction.create({
      user: req.user.id,
      type,
      title: String(title).trim(),
      merchant: merchant ? String(merchant).trim() : String(title).trim(),
      amount: Number(amount),
      category: String(category).trim(),
      date: date || Date.now(),
      note: note || "",
      source: allowedSources.includes(source) ? source : "manual",
      sourceReference: sourceReference || null,
      account: account || null,
      needsAttention: Boolean(needsAttention),
      reviewed: reviewed !== undefined ? Boolean(reviewed) : !needsAttention,
    });

    res.status(201).json(transaction);
  } catch (error) {
    console.error("Create transaction error:", error.message);
    res.status(500).json({ message: "Server error creating transaction" });
  }
};

// PUT /api/transactions/:id
export const updateTransaction = async (req, res) => {
  try {
    const transaction = await Transaction.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!transaction) {
      return res.status(404).json({ message: "Transaction not found" });
    }

    const { type, title, merchant, amount, category, date, note, source, account, needsAttention, reviewed } = req.body;

    if (type && ["income", "expense"].includes(type)) transaction.type = type;
    if (title !== undefined && String(title).trim()) transaction.title = String(title).trim();
    if (merchant !== undefined) transaction.merchant = String(merchant).trim();
    if (amount !== undefined && Number(amount) > 0) transaction.amount = Number(amount);
    if (category !== undefined && String(category).trim()) transaction.category = String(category).trim();
    if (date) transaction.date = date;
    if (note !== undefined) transaction.note = note;
    if (source && ["manual", "sms", "upi", "card", "bank"].includes(source)) transaction.source = source;
    if (account !== undefined) transaction.account = account || null;
    if (needsAttention !== undefined) transaction.needsAttention = Boolean(needsAttention);
    if (reviewed !== undefined) {
      transaction.reviewed = Boolean(reviewed);
      if (reviewed === true && needsAttention === undefined) {
        transaction.needsAttention = false;
      }
    }

    const updated = await transaction.save();
    res.json(updated);
  } catch (error) {
    console.error("Update transaction error:", error.message);
    res.status(500).json({ message: "Server error updating transaction" });
  }
};

// DELETE /api/transactions/:id
export const deleteTransaction = async (req, res) => {
  try {
    const transaction = await Transaction.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!transaction) {
      return res.status(404).json({ message: "Transaction not found" });
    }

    await transaction.deleteOne();
    res.json({ message: "Transaction deleted successfully" });
  } catch (error) {
    console.error("Delete transaction error:", error.message);
    res.status(500).json({ message: "Server error deleting transaction" });
  }
};

// POST /api/transactions/sms
// Android companion app — receives structured transaction parsed from SMS
export const createSmsTransaction = async (req, res) => {
  const { type, title, amount, category, date, sourceReference } = req.body;

  try {
    if (!type || !title || !amount || !category) {
      return res.status(400).json({
        message: "Please provide type, title, amount, and category",
      });
    }

    if (!["income", "expense"].includes(type)) {
      return res.status(400).json({ message: "Type must be 'income' or 'expense'" });
    }

    if (Number(amount) <= 0) {
      return res.status(400).json({ message: "Amount must be a positive number" });
    }

    // Duplicate protection — check if same user already has this sourceReference
    if (sourceReference) {
      const existing = await Transaction.findOne({
        user: req.user.id,
        source: "sms",
        sourceReference: sourceReference,
      });

      if (existing) {
        return res.status(409).json({
          message: "Duplicate SMS transaction already exists",
          transaction: existing,
        });
      }
    }

    const isUncertain = !category || String(category).toLowerCase() === "other";

    // Create transaction — user ID always comes from verified JWT, never from body
    const transaction = await Transaction.create({
      user: req.user.id,
      type,
      title,
      merchant: title,
      amount: Number(amount),
      category,
      date: date || Date.now(),
      note: "",
      source: "sms",
      sourceReference: sourceReference || null,
      needsAttention: isUncertain,
      reviewed: !isUncertain,
    });

    res.status(201).json(transaction);
  } catch (error) {
    console.error("SMS transaction error:", error.message);
    res.status(500).json({ message: "Server error creating SMS transaction" });
  }
};
