import React, { useEffect, useState } from "react";
import { motion } from "framer-motion";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
  LineChart,
  Line,
} from "recharts";
import { getAnalyticsSummary, getAnalyticsByCategory, getAnalyticsMonthly } from "../api/dashboardApi.js";
import { useAuth } from "../context/AuthContext.jsx";
import formatCurrency from "../utils/formatCurrency.js";
import { FaChartPie } from "react-icons/fa";

const PIE_COLORS = [
  "#10b981", "#3b82f6", "#f59e0b", "#ef4444",
  "#8b5cf6", "#06b6d4", "#f97316", "#84cc16",
];

const Analytics = () => {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [categoryData, setCategoryData] = useState([]);
  const [monthlyData, setMonthlyData] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const currency = user?.currency || "INR";

  useEffect(() => {
    const fetchAll = async () => {
      try {
        const [sumRes, catRes, monthRes] = await Promise.all([
          getAnalyticsSummary(),
          getAnalyticsByCategory(),
          getAnalyticsMonthly(),
        ]);
        setSummary(sumRes.data);
        setCategoryData(catRes.data);
        setMonthlyData(monthRes.data);
      } catch {
        setError("Failed to load analytics data.");
      } finally {
        setLoading(false);
      }
    };
    fetchAll();
  }, []);

  const formattedMonthly = monthlyData.map((m) => {
    const [year, month] = m.month.split("-");
    const label = new Date(year, parseInt(month) - 1, 1).toLocaleDateString("en-IN", { month: "short", year: "2-digit" });
    return { ...m, label };
  });

  const sortedCategories = [...categoryData].sort((a, b) => b.amount - a.amount);

  if (loading) {
    return (
      <div className="flex-1 flex items-center justify-center min-h-screen">
        <div className="w-10 h-10 border-4 border-emerald-500 border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  const noData = categoryData.length === 0 && monthlyData.length === 0;

  return (
    <div className="p-6 md:p-8 space-y-6">
      {/* Header */}
      <motion.div initial={{ opacity: 0, y: -12 }} animate={{ opacity: 1, y: 0 }}>
        <h1 className="text-2xl font-bold text-gray-900">Analytics</h1>
        <p className="text-gray-500 text-sm mt-0.5">Insights from your financial data</p>
      </motion.div>

      {error && (
        <div className="bg-red-50 border border-red-200 rounded-xl p-3 text-red-600 text-sm">{error}</div>
      )}

      {noData ? (
        <motion.div
          className="bg-white rounded-2xl shadow-sm border border-gray-100 p-16 text-center"
          initial={{ opacity: 0 }} animate={{ opacity: 1 }}
        >
          <FaChartPie className="mx-auto text-5xl text-gray-200 mb-4" />
          <p className="text-gray-500 font-medium">No data to analyze yet</p>
          <p className="text-gray-400 text-sm mt-1">Add some transactions to see your analytics</p>
        </motion.div>
      ) : (
        <>
          {/* Summary cards */}
          {summary && (
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              {[
                { label: "Total Income", value: summary.totalIncome, color: "text-emerald-600", bg: "bg-emerald-50" },
                { label: "Total Expense", value: summary.totalExpense, color: "text-red-500", bg: "bg-red-50" },
                { label: "Net Balance", value: summary.balance, color: summary.balance >= 0 ? "text-emerald-600" : "text-red-500", bg: "bg-gray-50" },
              ].map(({ label, value, color, bg }) => (
                <motion.div
                  key={label}
                  className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm"
                  initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}
                >
                  <p className="text-sm text-gray-500 mb-1">{label}</p>
                  <p className={`text-2xl font-bold ${color}`}>
                    {formatCurrency(value, currency)}
                  </p>
                </motion.div>
              ))}
            </div>
          )}

          {/* Monthly bar chart */}
          {formattedMonthly.length > 0 && (
            <motion.div
              className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
              initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.1 }}
            >
              <h2 className="font-semibold text-gray-800 mb-4">Monthly Income vs Expenses</h2>
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={formattedMonthly} barGap={4}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
                  <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v) => formatCurrency(v, currency)} />
                  <Legend />
                  <Bar dataKey="income" name="Income" fill="#10b981" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="expense" name="Expense" fill="#ef4444" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </motion.div>
          )}

          {/* Spending trend line chart */}
          {formattedMonthly.length > 1 && (
            <motion.div
              className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
              initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.15 }}
            >
              <h2 className="font-semibold text-gray-800 mb-4">Spending Trend</h2>
              <ResponsiveContainer width="100%" height={200}>
                <LineChart data={formattedMonthly}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
                  <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v) => formatCurrency(v, currency)} />
                  <Line type="monotone" dataKey="expense" stroke="#ef4444" strokeWidth={2} dot={{ r: 4 }} name="Expense" />
                  <Line type="monotone" dataKey="income" stroke="#10b981" strokeWidth={2} dot={{ r: 4 }} name="Income" />
                </LineChart>
              </ResponsiveContainer>
            </motion.div>
          )}

          {/* Category charts */}
          {categoryData.length > 0 && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Pie chart */}
              <motion.div
                className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
                initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }}
              >
                <h2 className="font-semibold text-gray-800 mb-4">Expenses by Category</h2>
                <ResponsiveContainer width="100%" height={240}>
                  <PieChart>
                    <Pie data={categoryData} dataKey="amount" nameKey="category" cx="50%" cy="50%" outerRadius={85}>
                      {categoryData.map((_, i) => (
                        <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip formatter={(v) => formatCurrency(v, currency)} />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </motion.div>

              {/* Category breakdown list */}
              <motion.div
                className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
                initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.25 }}
              >
                <h2 className="font-semibold text-gray-800 mb-4">Category Breakdown</h2>
                <div className="space-y-3">
                  {sortedCategories.map((cat, i) => {
                    const total = categoryData.reduce((s, c) => s + c.amount, 0);
                    const pct = total > 0 ? Math.round((cat.amount / total) * 100) : 0;
                    return (
                      <div key={cat.category}>
                        <div className="flex justify-between text-sm mb-1">
                          <span className="text-gray-700 font-medium">{cat.category}</span>
                          <span className="text-gray-500">
                            {formatCurrency(cat.amount, currency)} ({pct}%)
                          </span>
                        </div>
                        <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                          <motion.div
                            className="h-full rounded-full"
                            style={{ backgroundColor: PIE_COLORS[i % PIE_COLORS.length] }}
                            initial={{ width: 0 }}
                            animate={{ width: `${pct}%` }}
                            transition={{ duration: 0.6, delay: i * 0.05 }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>
              </motion.div>
            </div>
          )}
        </>
      )}
    </div>
  );
};

export default Analytics;
