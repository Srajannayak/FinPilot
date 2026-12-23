import Transaction from "../models/Transaction.js";
import Account from "../models/Account.js";
import DebtEntry from "../models/DebtEntry.js";
import ScheduledPayment from "../models/ScheduledPayment.js";
import Goal from "../models/Goal.js";

// GET /api/dashboard
export const getDashboard = async (req, res) => {
  try {
    const userId = req.user.id;
    const now = new Date();
    const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
    const startOfPrevMonth = new Date(now.getFullYear(), now.getMonth() - 1, 1);
    const endOfPrevMonth = new Date(now.getFullYear(), now.getMonth(), 0, 23, 59, 59, 999);

    const [transactions, accounts, debts, scheduled, goals] = await Promise.all([
      Transaction.find({ user: userId }).sort({ date: -1 }),
      Account.find({ user: userId, status: "active" }),
      DebtEntry.find({ user: userId }),
      ScheduledPayment.find({ user: userId, status: "active" }).sort({ nextDueDate: 1 }),
      Goal.find({ user: userId }),
    ]);

    const totalIncome = transactions
      .filter((t) => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);

    const totalExpense = transactions
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    const txBalance = totalIncome - totalExpense;
    const accountsTotal = accounts.reduce((sum, a) => sum + (a.currentBalance || 0), 0);
    // Use account balances if user has configured accounts, otherwise net transaction balance
    const balance = accounts.length > 0 ? accountsTotal : txBalance;

    const monthTxs = transactions.filter((t) => new Date(t.date) >= startOfMonth);
    const prevMonthTxs = transactions.filter((t) => {
      const d = new Date(t.date);
      return d >= startOfPrevMonth && d <= endOfPrevMonth;
    });

    const monthlyIncome = monthTxs
      .filter((t) => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);

    const monthlyExpense = monthTxs
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    const monthlySavings = monthlyIncome - monthlyExpense;
    const prevMonthlySavings =
      prevMonthTxs.filter((t) => t.type === "income").reduce((s, t) => s + t.amount, 0) -
      prevMonthTxs.filter((t) => t.type === "expense").reduce((s, t) => s + t.amount, 0);

    const monthlyChangePct =
      prevMonthlySavings !== 0
        ? Number((((monthlySavings - prevMonthlySavings) / Math.abs(prevMonthlySavings)) * 100).toFixed(1))
        : null;

    // Upcoming payments due within next 14 days (or overdue)
    const twoWeeksOut = new Date(now);
    twoWeeksOut.setDate(now.getDate() + 14);
    const upcomingPayments = scheduled.filter((p) => new Date(p.nextDueDate) <= twoWeeksOut).slice(0, 5);
    const upcomingCommitmentsTotal = scheduled
      .filter((p) => {
        const d = new Date(p.nextDueDate);
        return d.getMonth() === now.getMonth() && d.getFullYear() === now.getFullYear();
      })
      .reduce((sum, p) => sum + p.amount, 0);

    // Safe-to-spend = current available balance minus remaining monthly scheduled commitments
    const safeToSpend = Math.max(0, Number((balance - upcomingCommitmentsTotal).toFixed(2)));

    const owedToMe = debts
      .filter((d) => d.direction === "lent" && d.status !== "settled")
      .reduce((sum, d) => sum + Math.max(0, d.amount - d.repaidAmount), 0);

    const iOwe = debts
      .filter((d) => d.direction === "borrowed" && d.status !== "settled")
      .reduce((sum, d) => sum + Math.max(0, d.amount - d.repaidAmount), 0);

    const needsAttention = transactions.filter((t) => t.needsAttention || !t.reviewed).slice(0, 5);

    // Category breakdown for current month
    const categoryMap = {};
    monthTxs
      .filter((t) => t.type === "expense")
      .forEach((t) => {
        categoryMap[t.category] = (categoryMap[t.category] || 0) + t.amount;
      });
    const categoryBreakdown = Object.entries(categoryMap)
      .map(([category, amount]) => ({
        category,
        amount,
        percentage: monthlyExpense > 0 ? Number(((amount / monthlyExpense) * 100).toFixed(1)) : 0,
      }))
      .sort((a, b) => b.amount - a.amount);

    // Last 7 days spending trend
    const dailySpending = [];
    for (let i = 6; i >= 0; i--) {
      const d = new Date(now);
      d.setDate(now.getDate() - i);
      const key = d.toISOString().slice(0, 10);
      const dayTotal = transactions
        .filter((t) => t.type === "expense" && new Date(t.date).toISOString().slice(0, 10) === key)
        .reduce((sum, t) => sum + t.amount, 0);
      dailySpending.push({
        date: key,
        label: d.toLocaleDateString("en-IN", { day: "numeric", month: "short" }),
        amount: dayTotal,
      });
    }

    res.json({
      // Backward-compatible core fields
      balance,
      income: totalIncome,
      expense: totalExpense,
      savings: txBalance > 0 ? txBalance : 0,
      transactions: transactions.slice(0, 6),
      // Expanded FinSage dashboard metrics
      monthlyIncome,
      monthlyExpense,
      monthlySavings,
      monthlyChangePct,
      safeToSpend,
      balanceSource: accounts.length > 0 ? "accounts" : "transactions",
      accountsCount: accounts.length,
      accountsTotal,
      owedToMe,
      iOwe,
      goalsCount: goals.filter((g) => g.status !== "completed").length,
      scheduledCount: scheduled.filter((p) => p.kind === "scheduled").length,
      activeSubscriptionsCount: scheduled.filter((p) => p.kind === "subscription").length,
      upcomingPayments,
      upcomingCommitmentsTotal,
      needsAttention,
      needsAttentionCount: transactions.filter((t) => t.needsAttention || !t.reviewed).length,
      categoryBreakdown,
      dailySpending,
    });
  } catch (error) {
    console.error("Dashboard error:", error.message);
    res.status(500).json({ message: "Server error fetching dashboard data" });
  }
};
