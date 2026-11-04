import Goal from "../models/Goal.js";

// GET /api/goals
export const getGoals = async (req, res) => {
  try {
    const goals = await Goal.find({ user: req.user.id }).sort({ createdAt: -1 });
    res.json(goals);
  } catch (error) {
    console.error("Get goals error:", error.message);
    res.status(500).json({ message: "Server error fetching goals" });
  }
};

// POST /api/goals
export const createGoal = async (req, res) => {
  const { title, targetAmount, currentAmount, targetDate, category, note } = req.body;

  try {
    if (!title || !targetAmount || !targetDate || !category) {
      return res.status(400).json({
        message: "Please provide title, target amount, target date, and category",
      });
    }

    const goal = await Goal.create({
      user: req.user.id,
      title,
      targetAmount: Number(targetAmount),
      currentAmount: Number(currentAmount) || 0,
      targetDate,
      category,
      note: note || "",
    });

    res.status(201).json(goal);
  } catch (error) {
    console.error("Create goal error:", error.message);
    res.status(500).json({ message: "Server error creating goal" });
  }
};

// PUT /api/goals/:id
export const updateGoal = async (req, res) => {
  try {
    const goal = await Goal.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!goal) {
      return res.status(404).json({ message: "Goal not found" });
    }

    const { title, targetAmount, currentAmount, targetDate, category, note } = req.body;

    goal.title = title || goal.title;
    goal.targetAmount = targetAmount !== undefined ? Number(targetAmount) : goal.targetAmount;
    goal.currentAmount = currentAmount !== undefined ? Number(currentAmount) : goal.currentAmount;
    goal.targetDate = targetDate || goal.targetDate;
    goal.category = category || goal.category;
    goal.note = note !== undefined ? note : goal.note;

    const updated = await goal.save();
    res.json(updated);
  } catch (error) {
    console.error("Update goal error:", error.message);
    res.status(500).json({ message: "Server error updating goal" });
  }
};

// DELETE /api/goals/:id
export const deleteGoal = async (req, res) => {
  try {
    const goal = await Goal.findOne({
      _id: req.params.id,
      user: req.user.id,
    });

    if (!goal) {
      return res.status(404).json({ message: "Goal not found" });
    }

    await goal.deleteOne();
    res.json({ message: "Goal deleted successfully" });
  } catch (error) {
    console.error("Delete goal error:", error.message);
    res.status(500).json({ message: "Server error deleting goal" });
  }
};
