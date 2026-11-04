import React, { useEffect, useState } from "react";
import { motion } from "framer-motion";
import {
  FaWallet,
  FaArrowUp,
  FaArrowDown,
  FaPiggyBank,
} from "react-icons/fa";
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from "recharts";
import { getDashboard, getAnalyticsByCategory, getAnalyticsMonthly } from "../api/dashboardApi.js";
import { useAuth } from "../context/AuthContext.jsx";
import formatCurrency from "../utils/formatCurrency.js";
import { formatDate } from "../utils/dateHelpers.js";

const PIE_COLORS = [
  "#10b981", "#3b82f6", "#f59e0b", "#ef4444",
  "#8b5cf6", "#06b6d4", "#f97316", "#84cc16",
];

const SummaryCard = ({ title, value, icon: Icon, color, bgColor, currency }) => (
  <motion.div
    className="bg-white rounded-2xl p-5 shadow-sm border border-gray-100"
    initial={{ opacity: 0, y: 16 }}
    animate={{ opacity: 1, y: 0 }}
    transition={{ duration: 0.3 }}
  >
    <div className="flex items-center justify-between mb-3">
      <p className="text-sm text-gray-500 font-medium">{title}</p>
      <div className={`w-9 h-9 rounded-xl ${bgColor} flex items-center justify-center`}>
        <Icon className={`text-sm ${color}`} />
      </div>
    </div>
    <p className="text-2xl font-bold text-gray-900">
      {formatCurrency(value, currency)}
    </p>
  </motion.div>
);

const Dashboard = () => {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [categoryData, setCategoryData] = useState([]);
  const [monthlyData, setMonthlyData] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const fetchAll = async () => {
      try {
        const [dashRes, catRes, monthRes] = await Promise.all([
          getDashboard(),
          getAnalyticsByCategory(),
          getAnalyticsMonthly(),
        ]);
        setData(dashRes.data);
        setCategoryData(catRes.data);
        setMonthlyData(monthRes.data);
      } catch (err) {
        setError("Failed to load dashboard data.");
      } finally {
        setLoading(false);
      }
    };
    fetchAll();
  }, []);

  if (loading) {
    return (
      <div className="flex-1 flex items-center justify-center min-h-screen">
        <div className="flex flex-col items-center gap-3">
          <div className="w-10 h-10 border-4 border-emerald-500 border-t-transparent rounded-full animate-spin" />
          <p className="text-gray-400 text-sm">Loading dashboard...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="p-8">
        <div className="bg-red-50 border border-red-200 rounded-xl p-4 text-red-600">{error}</div>
      </div>
    );
  }

  const currency = user?.currency || "INR";

  const formattedMonthly = monthlyData.map((m) => {
    const [year, month] = m.month.split("-");
    const label = new Date(year, parseInt(month) - 1, 1).toLocaleDateString("en-IN", { month: "short" });
    return { ...m, label };
  });

  return (
    <div className="p-6 md:p-8 space-y-6">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -12 }}
        animate={{ opacity: 1, y: 0 }}
      >
        <h1 className="text-2xl font-bold text-gray-900">
          Good day, {user?.name?.split(" ")[0]} 👋
        </h1>
        <p className="text-gray-500 mt-0.5">Here's your financial overview</p>
      </motion.div>

      {/* Summary cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <SummaryCard
          title="Total Balance"
          value={data?.balance ?? 0}
          icon={FaWallet}
          color="text-emerald-600"
          bgColor="bg-emerald-50"
          currency={currency}
        />
        <SummaryCard
          title="Total Income"
          value={data?.income ?? 0}
          icon={FaArrowUp}
          color="text-blue-600"
          bgColor="bg-blue-50"
          currency={currency}
        />
        <SummaryCard
          title="Total Expense"
          value={data?.expense ?? 0}
          icon={FaArrowDown}
          color="text-red-500"
          bgColor="bg-red-50"
          currency={currency}
        />
        <SummaryCard
          title="Savings"
          value={data?.savings ?? 0}
          icon={FaPiggyBank}
          color="text-amber-500"
          bgColor="bg-amber-50"
          currency={currency}
        />
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Monthly trend */}
        <motion.div
          className="lg:col-span-2 bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
        >
          <h2 className="font-semibold text-gray-800 mb-4">Income vs Expenses</h2>
          {formattedMonthly.length === 0 ? (
            <div className="flex items-center justify-center h-48 text-gray-400 text-sm">
              No data yet — add some transactions
            </div>
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <AreaChart data={formattedMonthly}>
                <defs>
                  <linearGradient id="incomeGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#10b981" stopOpacity={0.15} />
                    <stop offset="95%" stopColor="#10b981" stopOpacity={0} />
                  </linearGradient>
                  <linearGradient id="expenseGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#ef4444" stopOpacity={0.15} />
                    <stop offset="95%" stopColor="#ef4444" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#f1f5f9" />
                <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip formatter={(v) => formatCurrency(v, currency)} />
                <Area
                  type="monotone"
                  dataKey="income"
                  stroke="#10b981"
                  fill="url(#incomeGrad)"
                  strokeWidth={2}
                  name="Income"
                />
                <Area
                  type="monotone"
                  dataKey="expense"
                  stroke="#ef4444"
                  fill="url(#expenseGrad)"
                  strokeWidth={2}
                  name="Expense"
                />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </motion.div>

        {/* Category pie */}
        <motion.div
          className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.15 }}
        >
          <h2 className="font-semibold text-gray-800 mb-4">Spending by Category</h2>
          {categoryData.length === 0 ? (
            <div className="flex items-center justify-center h-48 text-gray-400 text-sm">
              No expenses yet
            </div>
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie
                  data={categoryData}
                  dataKey="amount"
                  nameKey="category"
                  cx="50%"
                  cy="50%"
                  outerRadius={72}
                >
                  {categoryData.map((_, i) => (
                    <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={(v) => formatCurrency(v, currency)} />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          )}
        </motion.div>
      </div>

      {/* Recent transactions */}
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.2 }}
      >
        <h2 className="font-semibold text-gray-800 mb-4">Recent Transactions</h2>
        {(!data?.transactions || data.transactions.length === 0) ? (
          <div className="text-center py-8 text-gray-400">
            <FaWallet className="mx-auto text-3xl mb-2 opacity-30" />
            <p className="text-sm">No transactions yet</p>
          </div>
        ) : (
          <div className="divide-y divide-gray-50">
            {data.transactions.map((t, i) => (
              <motion.div
                key={t._id}
                className="flex items-center justify-between py-3"
                initial={{ opacity: 0, x: -12 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: 0.05 * i }}
              >
                <div className="flex items-center gap-3">
                  <div
                    className={`w-9 h-9 rounded-xl flex items-center justify-center ${
                      t.type === "income" ? "bg-emerald-50" : "bg-red-50"
                    }`}
                  >
                    {t.type === "income" ? (
                      <FaArrowUp className="text-emerald-500 text-sm" />
                    ) : (
                      <FaArrowDown className="text-red-400 text-sm" />
                    )}
                  </div>
                  <div>
                    <p className="font-medium text-gray-800 text-sm">{t.title}</p>
                    <p className="text-xs text-gray-400">{t.category} · {formatDate(t.date)}</p>
                  </div>
                </div>
                <span
                  className={`font-semibold text-sm ${
                    t.type === "income" ? "text-emerald-600" : "text-red-500"
                  }`}
                >
                  {t.type === "income" ? "+" : "-"}
                  {formatCurrency(t.amount, currency)}
                </span>
              </motion.div>
            ))}
          </div>
        )}
      </motion.div>
    </div>
  );
};

export default Dashboard;
