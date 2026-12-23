import Goal from "../models/Goal.js";

const computeRequiredMonthly = (goal) => {
  const remaining = Math.max(0, goal.targetAmount - goal.currentAmount);
  if (remaining <= 0) return 0;
  const now = new Date();
  const target = new Date(goal.targetDate);
  const months = Math.max(
    1,
    (target.getFullYear() - now.getFullYear()) * 12 + (target.getMonth() - now.getMonth())
  );
  return Math.ceil(remaining / months);
};

// GET /api/goals
export const getGoals = async (req, res) => {
  try {
    const goals = await Goal.find({ user: req.user.id }).sort({ createdAt: -1 });
    res.json(
      goals.map((g) => ({
        ...g.toObject(),
        remainingAmount: Math.max(0, g.targetAmount - g.currentAmount),
        requiredMonthlyContribution: computeRequiredMonthly(g),
      }))
    );
  } catch (error) {
    console.error("Get goals error:", error.message);
    res.status(500).json({ message: "Server error fetching goals" });
  }
};

// POST /api/goals
export const createGoal = async (req, res) => {
  const { title, targetAmount, currentAmount, monthlyContribution, targetDate, category, status, note } = req.body;

  try {
    if (!title || !targetAmount || !targetDate || !category) {
      return res.status(400).json({
        message: "Please provide title, target amount, target date, and category",
      });
    }

    const goal = await Goal.create({
      user: req.user.id,
      title: String(title).trim(),
      targetAmount: Number(targetAmount),
      currentAmount: Number(currentAmount) || 0,
      monthlyContribution: Number(monthlyContribution) || 0,
      targetDate,
      category: String(category).trim(),
      status: ["active", "paused", "completed"].includes(status) ? status : "active",
      note: note || "",
    });

    res.status(201).json({
      ...goal.toObject(),
      remainingAmount: Math.max(0, goal.targetAmount - goal.currentAmount),
      requiredMonthlyContribution: computeRequiredMonthly(goal),
    });
  } catch (error) {
    console.error("Create goal error:", error.message);
    res.status(500).json({ message: "Server error creating goal" });
  }
};

// PUT /api/goals/:id
export const updateGoal = async (req, res) => {
  try {
    const goal = await Goal.findOne({ _id: req.params.id, user: req.user.id });
    if (!goal) return res.status(404).json({ message: "Goal not found" });

    const { title, targetAmount, currentAmount, monthlyContribution, targetDate, category, status, note } = req.body;

    if (title) goal.title = String(title).trim();
    if (targetAmount !== undefined) goal.targetAmount = Number(targetAmount);
    if (currentAmount !== undefined) goal.currentAmount = Number(currentAmount);
    if (monthlyContribution !== undefined) goal.monthlyContribution = Number(monthlyContribution);
    if (targetDate) goal.targetDate = targetDate;
    if (category) goal.category = String(category).trim();
    if (status && ["active", "paused", "completed"].includes(status)) goal.status = status;
    if (note !== undefined) goal.note = note;

    if (goal.currentAmount >= goal.targetAmount && goal.status === "active") {
      goal.status = "completed";
    }

    const updated = await goal.save();
    res.json({
      ...updated.toObject(),
      remainingAmount: Math.max(0, updated.targetAmount - updated.currentAmount),
      requiredMonthlyContribution: computeRequiredMonthly(updated),
    });
  } catch (error) {
    console.error("Update goal error:", error.message);
    res.status(500).json({ message: "Server error updating goal" });
  }
};

// POST /api/goals/:id/contribute
export const contributeGoal = async (req, res) => {
  try {
    const goal = await Goal.findOne({ _id: req.params.id, user: req.user.id });
    if (!goal) return res.status(404).json({ message: "Goal not found" });

    const amount = Number(req.body.amount);
    if (!amount || amount <= 0) {
      return res.status(400).json({ message: "Contribution amount must be positive" });
    }

    goal.contributions.push({
      amount,
      date: req.body.date || Date.now(),
      note: req.body.note ? String(req.body.note).trim() : "",
    });
    goal.currentAmount = Number((goal.currentAmount + amount).toFixed(2));
    if (goal.currentAmount >= goal.targetAmount) {
      goal.status = "completed";
    }

    const updated = await goal.save();
    res.json({
      ...updated.toObject(),
      remainingAmount: Math.max(0, updated.targetAmount - updated.currentAmount),
      requiredMonthlyContribution: computeRequiredMonthly(updated),
    });
  } catch (error) {
    console.error("Contribute goal error:", error.message);
    res.status(500).json({ message: "Server error adding contribution" });
  }
};

// DELETE /api/goals/:id
export const deleteGoal = async (req, res) => {
  try {
    const goal = await Goal.findOne({ _id: req.params.id, user: req.user.id });
    if (!goal) return res.status(404).json({ message: "Goal not found" });

    await goal.deleteOne();
    res.json({ message: "Goal deleted successfully" });
  } catch (error) {
    console.error("Delete goal error:", error.message);
    res.status(500).json({ message: "Server error deleting goal" });
  }
};
