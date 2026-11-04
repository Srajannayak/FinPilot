import Transaction from "../models/Transaction.js";

// GET /api/dashboard
export const getDashboard = async (req, res) => {
  try {
    const transactions = await Transaction.find({ user: req.user.id }).sort({
      date: -1,
    });

    const totalIncome = transactions
      .filter((t) => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);

    const totalExpense = transactions
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    const balance = totalIncome - totalExpense;
    const savings = balance > 0 ? balance : 0;

    // Recent 5 transactions
    const recentTransactions = transactions.slice(0, 5);

    res.json({
      balance,
      income: totalIncome,
      expense: totalExpense,
      savings,
      transactions: recentTransactions,
    });
  } catch (error) {
    console.error("Dashboard error:", error.message);
    res.status(500).json({ message: "Server error fetching dashboard data" });
  }
};
