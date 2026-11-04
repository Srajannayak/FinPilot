import Transaction from "../models/Transaction.js";

// GET /api/analytics/summary
export const getSummary = async (req, res) => {
  try {
    const transactions = await Transaction.find({ user: req.user.id });

    const totalIncome = transactions
      .filter((t) => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);

    const totalExpense = transactions
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    res.json({ totalIncome, totalExpense, balance: totalIncome - totalExpense });
  } catch (error) {
    res.status(500).json({ message: "Server error" });
  }
};

// GET /api/analytics/by-category
export const getByCategory = async (req, res) => {
  try {
    const transactions = await Transaction.find({
      user: req.user.id,
      type: "expense",
    });

    const categoryMap = {};
    transactions.forEach((t) => {
      categoryMap[t.category] = (categoryMap[t.category] || 0) + t.amount;
    });

    const result = Object.entries(categoryMap).map(([category, amount]) => ({
      category,
      amount,
    }));

    res.json(result);
  } catch (error) {
    res.status(500).json({ message: "Server error" });
  }
};

// GET /api/analytics/monthly
export const getMonthly = async (req, res) => {
  try {
    const transactions = await Transaction.find({ user: req.user.id });

    const monthlyMap = {};

    transactions.forEach((t) => {
      const date = new Date(t.date);
      const key = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;

      if (!monthlyMap[key]) {
        monthlyMap[key] = { month: key, income: 0, expense: 0 };
      }

      if (t.type === "income") {
        monthlyMap[key].income += t.amount;
      } else {
        monthlyMap[key].expense += t.amount;
      }
    });

    const result = Object.values(monthlyMap).sort((a, b) =>
      a.month.localeCompare(b.month)
    );

    res.json(result);
  } catch (error) {
    res.status(500).json({ message: "Server error" });
  }
};
