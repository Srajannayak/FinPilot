import Transaction from "../models/Transaction.js";
import ScheduledPayment from "../models/ScheduledPayment.js";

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

    const result = Object.entries(categoryMap)
      .map(([category, amount]) => ({ category, amount }))
      .sort((a, b) => b.amount - a.amount);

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

    const result = Object.values(monthlyMap).sort((a, b) => a.month.localeCompare(b.month));
    res.json(result);
  } catch (error) {
    res.status(500).json({ message: "Server error" });
  }
};

// GET /api/analytics/insights?month=YYYY-MM
export const getInsights = async (req, res) => {
  try {
    const now = new Date();
    let year = now.getFullYear();
    let monthIdx = now.getMonth();

    if (req.query.month && /^\d{4}-\d{2}$/.test(req.query.month)) {
      const [y, m] = req.query.month.split("-").map(Number);
      year = y;
      monthIdx = m - 1;
    }

    const startOfMonth = new Date(year, monthIdx, 1);
    const endOfMonth = new Date(year, monthIdx + 1, 0, 23, 59, 59, 999);
    const startOfPrevMonth = new Date(year, monthIdx - 1, 1);
    const endOfPrevMonth = new Date(year, monthIdx, 0, 23, 59, 59, 999);
    const daysInMonth = endOfMonth.getDate();

    const [transactions, scheduled] = await Promise.all([
      Transaction.find({ user: req.user.id }),
      ScheduledPayment.find({ user: req.user.id, status: "active" }),
    ]);

    const monthTxs = transactions.filter((t) => {
      const d = new Date(t.date);
      return d >= startOfMonth && d <= endOfMonth;
    });
    const prevTxs = transactions.filter((t) => {
      const d = new Date(t.date);
      return d >= startOfPrevMonth && d <= endOfPrevMonth;
    });

    const totalIncome = monthTxs
      .filter((t) => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);
    const totalExpense = monthTxs
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);
    const prevExpense = prevTxs
      .filter((t) => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    // Category breakdown with MoM delta
    const currCat = {};
    const prevCat = {};
    monthTxs.filter((t) => t.type === "expense").forEach((t) => {
      currCat[t.category] = (currCat[t.category] || 0) + t.amount;
    });
    prevTxs.filter((t) => t.type === "expense").forEach((t) => {
      prevCat[t.category] = (prevCat[t.category] || 0) + t.amount;
    });

    const categories = Object.entries(currCat)
      .map(([category, amount]) => {
        const prevAmount = prevCat[category] || 0;
        const momChange =
          prevAmount > 0 ? Number((((amount - prevAmount) / prevAmount) * 100).toFixed(1)) : null;
        return {
          category,
          amount,
          percentage: totalExpense > 0 ? Number(((amount / totalExpense) * 100).toFixed(1)) : 0,
          momChange,
        };
      })
      .sort((a, b) => b.amount - a.amount);

    // Daily spending trend covering every day in the selected month
    const dailyMap = {};
    monthTxs.filter((t) => t.type === "expense").forEach((t) => {
      const day = new Date(t.date).getDate();
      if (!dailyMap[day]) dailyMap[day] = { amount: 0, count: 0 };
      dailyMap[day].amount += t.amount;
      dailyMap[day].count += 1;
    });

    const dailyTrend = [];
    for (let day = 1; day <= daysInMonth; day++) {
      dailyTrend.push({
        day,
        date: `${year}-${String(monthIdx + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`,
        label: String(day),
        amount: dailyMap[day]?.amount || 0,
        count: dailyMap[day]?.count || 0,
      });
    }

    const elapsedDays =
      year === now.getFullYear() && monthIdx === now.getMonth() ? Math.max(1, now.getDate()) : daysInMonth;
    const dailyAverage = Number((totalExpense / elapsedDays).toFixed(2));
    const savingsRate =
      totalIncome > 0 ? Number((((totalIncome - totalExpense) / totalIncome) * 100).toFixed(1)) : null;

    const recurringMonthlyTotal = scheduled.reduce((sum, s) => {
      if (s.frequency === "weekly") return sum + s.amount * 4.33;
      if (s.frequency === "quarterly") return sum + s.amount / 3;
      if (s.frequency === "annual") return sum + s.amount / 12;
      return sum + s.amount;
    }, 0);

    // Dynamic insights computed strictly from real records
    const insights = [];
    if (categories.length > 0) {
      const top = categories[0];
      insights.push({
        type: "category",
        title: "Largest Spending Category",
        message: `${top.category} accounts for ${top.percentage}% (₹${top.amount.toLocaleString("en-IN")}) of your expenses this month.`,
      });
    }
    if (prevExpense > 0 && totalExpense > prevExpense * 1.15) {
      const increasePct = (((totalExpense - prevExpense) / prevExpense) * 100).toFixed(1);
      insights.push({
        type: "warning",
        title: "Spending Increase Detected",
        message: `Your expenses are up ${increasePct}% compared to last month (₹${prevExpense.toLocaleString("en-IN")}).`,
      });
    }
    if (savingsRate !== null) {
      insights.push({
        type: savingsRate >= 20 ? "positive" : "tip",
        title: "Savings Rate",
        message:
          savingsRate >= 0
            ? `You are saving ${savingsRate}% of your income this month.`
            : `Your expenses exceed your income by ${Math.abs(savingsRate)}% this month.`,
      });
    }
    if (totalExpense > 0) {
      insights.push({
        type: "info",
        title: "Daily Spending Average",
        message: `You spend an average of ₹${dailyAverage.toLocaleString("en-IN")} per day so far this month.`,
      });
    }
    if (scheduled.length > 0) {
      insights.push({
        type: "info",
        title: "Recurring Commitments",
        message: `You have ${scheduled.length} active recurring commitment(s) averaging ₹${Math.round(recurringMonthlyTotal).toLocaleString("en-IN")}/month.`,
      });
    }

    res.json({
      month: `${year}-${String(monthIdx + 1).padStart(2, "0")}`,
      hasData: monthTxs.length > 0,
      transactionCount: monthTxs.length,
      totalIncome,
      totalExpense,
      netCashFlow: totalIncome - totalExpense,
      savingsRate,
      dailyAverage,
      recurringMonthlyTotal: Number(recurringMonthlyTotal.toFixed(2)),
      categories,
      dailyTrend,
      insights,
    });
  } catch (error) {
    console.error("Analytics insights error:", error.message);
    res.status(500).json({ message: "Server error generating analytics insights" });
  }
};
