import Transaction from "../models/Transaction.js";

// GET /api/transactions
export const getTransactions = async (req, res) => {
  try {
    const transactions = await Transaction.find({ user: req.user.id }).sort({
      date: -1,
    });
    res.json(transactions);
  } catch (error) {
    console.error("Get transactions error:", error.message);
    res.status(500).json({ message: "Server error fetching transactions" });
  }
};

// POST /api/transactions
export const createTransaction = async (req, res) => {
  const { type, title, amount, category, date, note } = req.body;

  try {
    if (!type || !title || !amount || !category) {
      return res.status(400).json({ message: "Please provide type, title, amount, and category" });
    }

    const transaction = await Transaction.create({
      user: req.user.id,
      type,
      title,
      amount: Number(amount),
      category,
      date: date || Date.now(),
      note: note || "",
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

    const { type, title, amount, category, date, note } = req.body;

    transaction.type = type || transaction.type;
    transaction.title = title || transaction.title;
    transaction.amount = amount !== undefined ? Number(amount) : transaction.amount;
    transaction.category = category || transaction.category;
    transaction.date = date || transaction.date;
    transaction.note = note !== undefined ? note : transaction.note;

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
    // Validate required fields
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
        // Return 409 so Android app knows this is a duplicate
        return res.status(409).json({
          message: "Duplicate SMS transaction already exists",
          transaction: existing,
        });
      }
    }

    // Create transaction — user ID always comes from verified JWT, never from body
    const transaction = await Transaction.create({
      user: req.user.id,
      type,
      title,
      amount: Number(amount),
      category,
      date: date || Date.now(),
      note: "",
      source: "sms",
      sourceReference: sourceReference || null,
    });

    res.status(201).json(transaction);
  } catch (error) {
    console.error("SMS transaction error:", error.message);
    res.status(500).json({ message: "Server error creating SMS transaction" });
  }
};
