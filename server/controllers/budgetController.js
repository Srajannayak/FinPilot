import Budget from "../models/Budget.js";

// GET /api/budget
export const getBudgets = async (req, res) => {
  try {
    const budgets = await Budget.find({ user: req.user.id }).sort({ createdAt: -1 });
    res.json(budgets);
  } catch (error) {
    console.error("Get budgets error:", error.message);
    res.status(500).json({ message: "Server error fetching budgets" });
  }
};

// POST /api/budget
export const createBudget = async (req, res) => {
  const { category, amount, period } = req.body;

  try {
    if (!category || !amount) {
      return res.status(400).json({ message: "Please provide category and amount" });
    }

    const budget = await Budget.create({
      user: req.user.id,
      category,
      amount: Number(amount),
      period: period || "monthly",
    });

    res.status(201).json(budget);
  } catch (error) {
    console.error("Create budget error:", error.message);
    res.status(500).json({ message: "Server error creating budget" });
  }
};

// PUT /api/budget/:id
export const updateBudget = async (req, res) => {
  try {
    const budget = await Budget.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!budget) {
      return res.status(404).json({ message: "Budget not found" });
    }

    const { category, amount, period } = req.body;
    budget.category = category || budget.category;
    budget.amount = amount !== undefined ? Number(amount) : budget.amount;
    budget.period = period || budget.period;

    const updated = await budget.save();
    res.json(updated);
  } catch (error) {
    console.error("Update budget error:", error.message);
    res.status(500).json({ message: "Server error updating budget" });
  }
};

// DELETE /api/budget/:id
export const deleteBudget = async (req, res) => {
  try {
    const budget = await Budget.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!budget) {
      return res.status(404).json({ message: "Budget not found" });
    }

    await budget.deleteOne();
    res.json({ message: "Budget deleted successfully" });
  } catch (error) {
    console.error("Delete budget error:", error.message);
    res.status(500).json({ message: "Server error deleting budget" });
  }
};
