import React, { useEffect, useState, useCallback } from "react";
import { Link } from "react-router-dom";
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from "recharts";
import {
  FaCog,
  FaArrowUp,
  FaArrowDown,
  FaPiggyBank,
  FaBullseye,
  FaHandHoldingUsd,
  FaUniversity,
  FaCalendarAlt,
  FaSyncAlt,
  FaExclamationTriangle,
  FaChevronRight,
  FaCheckCircle,
  FaCommentDots,
} from "react-icons/fa";
import { useAuth } from "../context/AuthContext.jsx";
import { fetchDashboard, markScheduledPaid } from "../api/finsageApi.js";
import api from "../api/axios.js";

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(val) || 0);

const getGreeting = () => {
  const h = new Date().getHours();
  if (h < 12) return "Good morning";
  if (h < 17) return "Good afternoon";
  return "Good evening";
};

const Dashboard = () => {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [isOnline, setIsOnline] = useState(navigator.onLine);

  const load = useCallback(async () => {
    setError("");
    try {
      const res = await fetchDashboard();
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load dashboard data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
    const onDataUpdated = () => load();
    const onOnline = () => setIsOnline(true);
    const onOffline = () => setIsOnline(false);
    window.addEventListener("finsage:data-updated", onDataUpdated);
    window.addEventListener("online", onOnline);
    window.addEventListener("offline", onOffline);
    return () => {
      window.removeEventListener("finsage:data-updated", onDataUpdated);
      window.removeEventListener("online", onOnline);
      window.removeEventListener("offline", onOffline);
    };
  }, [load]);

  const handleMarkReviewed = async (txId) => {
    try {
      await api.put(`/transactions/${txId}`, { needsAttention: false, reviewed: true });
      load();
    } catch {
      /* handled silently */
    }
  };

  const handleMarkPaid = async (id) => {
    try {
      await markScheduledPaid(id, { recordTransaction: true });
      load();
    } catch {
      /* handled silently */
    }
  };

  const firstName = user?.name?.split(" ")[0] || "there";
  const wellnessMessage =
    data && data.monthlySavings >= 0
      ? "Your money looks healthy today ✨"
      : "Spending is ahead of income this month — check Insights";

  const featureCards = [
    {
      label: "Savings Plans",
      sub: `${data?.goalsCount ?? 0} active`,
      to: "/goals",
      icon: FaBullseye,
      tint: "bg-fs-mint text-fs-dark",
    },
    {
      label: "Money Out There",
      sub: data?.owedToMe ? `${formatINR(data.owedToMe)} owed` : "Track lent/owed",
      to: "/money-out-there",
      icon: FaHandHoldingUsd,
      tint: "bg-fs-mint text-fs-dark",
    },
    {
      label: "Accounts",
      sub: `${data?.accountsCount ?? 0} linked`,
      to: "/accounts",
      icon: FaUniversity,
      tint: "bg-fs-mint text-fs-dark",
    },
    {
      label: "Scheduled",
      sub: `${data?.scheduledCount ?? 0} bills`,
      to: "/scheduled",
      icon: FaCalendarAlt,
      tint: "bg-fs-mint text-fs-dark",
    },
    {
      label: "Subscriptions",
      sub: `${data?.activeSubscriptionsCount ?? 0} active`,
      to: "/subscriptions",
      icon: FaSyncAlt,
      tint: "bg-fs-mint text-fs-dark",
    },
  ];

  if (loading) {
    return (
      <div className="p-6 max-w-6xl mx-auto">
        <div className="animate-pulse space-y-4">
          <div className="h-12 bg-white rounded-2xl border border-fs-border" />
          <div className="h-44 bg-fs-mint rounded-3xl" />
          <div className="grid grid-cols-3 gap-3">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-24 bg-white rounded-2xl border border-fs-border" />
            ))}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="p-4 sm:p-6 max-w-6xl mx-auto space-y-5">
      {/* Header */}
      <div className="flex items-start justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink tracking-tight">
            {getGreeting()}, {firstName}
          </h1>
          <p className="text-sm text-fs-muted mt-0.5">{wellnessMessage}</p>
        </div>
        <div className="flex items-center gap-2">
          <span
            className={`fs-pill border ${
              isOnline
                ? "bg-fs-mint text-fs-dark border-emerald-200"
                : "bg-fs-warning text-amber-900 border-amber-200"
            }`}
          >
            <span className={`w-1.5 h-1.5 rounded-full ${isOnline ? "bg-fs-primary" : "bg-amber-600"}`} />
            {isOnline ? "Online" : "Offline"}
          </span>
          <Link
            to="/profile"
            aria-label="Settings"
            className="p-2.5 rounded-xl bg-white border border-fs-border text-fs-muted hover:text-fs-ink transition-colors"
          >
            <FaCog />
          </Link>
        </div>
      </div>

      {error && (
        <div className="p-3.5 rounded-2xl bg-red-50 border border-red-200 text-sm text-fs-expense">
          {error}
        </div>
      )}

      {/* Main Balance Card */}
      <div className="rounded-3xl bg-fs-primary text-white p-5 sm:p-6 border border-emerald-600/20">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-medium text-emerald-100 uppercase tracking-wide">
              Total Balance ({data?.balanceSource === "accounts" ? "From Accounts" : "Net Recorded"})
            </p>
            <p className="text-3xl sm:text-4xl font-extrabold tracking-tight mt-1">
              {formatINR(data?.balance)}
            </p>
          </div>
          {data?.monthlyChangePct !== null && data?.monthlyChangePct !== undefined && (
            <span className="fs-pill bg-white/20 text-white">
              {data.monthlyChangePct >= 0 ? "+" : ""}
              {data.monthlyChangePct}% vs last mo
            </span>
          )}
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 mt-5 pt-4 border-t border-white/20">
          <div>
            <p className="text-[11px] text-emerald-100">Saved This Month</p>
            <p className="text-sm sm:text-base font-bold mt-0.5">
              {formatINR(data?.monthlySavings)}
            </p>
          </div>
          <div>
            <p className="text-[11px] text-emerald-100">Safe to Spend</p>
            <p className="text-sm sm:text-base font-bold mt-0.5">
              {formatINR(data?.safeToSpend)}
            </p>
          </div>
          <div className="col-span-2 sm:col-span-1 flex sm:justify-end items-center">
            <Link
              to="/analytics"
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white text-fs-dark text-xs font-semibold hover:bg-fs-mint transition-colors"
            >
              View Breakdown
              <FaChevronRight className="text-[10px]" />
            </Link>
          </div>
        </div>
      </div>

      {/* Summary Cards: Income, Expenses, Savings */}
      <div className="grid grid-cols-3 gap-2.5 sm:gap-4">
        <div className="fs-card p-3.5 sm:p-4">
          <div className="flex items-center justify-between mb-1.5">
            <span className="text-[11px] sm:text-xs font-medium text-fs-muted">Income</span>
            <span className="w-6 h-6 rounded-lg bg-fs-mint text-fs-income flex items-center justify-center">
              <FaArrowDown className="text-[10px]" />
            </span>
          </div>
          <p className="text-sm sm:text-lg font-bold text-fs-income truncate">
            {formatINR(data?.monthlyIncome)}
          </p>
          <p className="text-[10px] text-fs-muted mt-0.5">This month</p>
        </div>

        <div className="fs-card p-3.5 sm:p-4">
          <div className="flex items-center justify-between mb-1.5">
            <span className="text-[11px] sm:text-xs font-medium text-fs-muted">Expenses</span>
            <span className="w-6 h-6 rounded-lg bg-red-50 text-fs-expense flex items-center justify-center">
              <FaArrowUp className="text-[10px]" />
            </span>
          </div>
          <p className="text-sm sm:text-lg font-bold text-fs-expense truncate">
            {formatINR(data?.monthlyExpense)}
          </p>
          <p className="text-[10px] text-fs-muted mt-0.5">This month</p>
        </div>

        <div className="fs-card p-3.5 sm:p-4">
          <div className="flex items-center justify-between mb-1.5">
            <span className="text-[11px] sm:text-xs font-medium text-fs-muted">Savings</span>
            <span className="w-6 h-6 rounded-lg bg-fs-mint text-fs-dark flex items-center justify-center">
              <FaPiggyBank className="text-[10px]" />
            </span>
          </div>
          <p
            className={`text-sm sm:text-lg font-bold truncate ${
              (data?.monthlySavings ?? 0) >= 0 ? "text-fs-income" : "text-fs-expense"
            }`}
          >
            {formatINR(data?.monthlySavings)}
          </p>
          <p className="text-[10px] text-fs-muted mt-0.5">Net cash flow</p>
        </div>
      </div>

      {/* Feature Cards */}
      <div>
        <h2 className="text-sm font-bold text-fs-ink mb-2.5">Money Hub</h2>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3">
          {featureCards.map(({ label, sub, to, icon: Icon, tint }) => (
            <Link
              key={label}
              to={to}
              className="fs-card p-3.5 hover:border-fs-primary transition-colors flex items-center gap-3"
            >
              <div className={`w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0 ${tint}`}>
                <Icon className="text-sm" />
              </div>
              <div className="min-w-0">
                <p className="text-xs font-semibold text-fs-ink truncate">{label}</p>
                <p className="text-[11px] text-fs-muted truncate">{sub}</p>
              </div>
            </Link>
          ))}
        </div>
      </div>

      {/* Fin Coach Banner */}
      <Link
        to="/fin"
        className="flex items-center justify-between gap-3 p-4 rounded-2xl bg-fs-chat border border-emerald-200 hover:border-fs-primary transition-colors"
      >
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-fs-primary text-white flex items-center justify-center flex-shrink-0">
            <FaCommentDots />
          </div>
          <div>
            <p className="text-sm font-bold text-fs-ink">Ask Fin — AI Money Coach</p>
            <p className="text-xs text-fs-muted">
              Check affordability, EMI plans, or where your money went this month
            </p>
          </div>
        </div>
        <FaChevronRight className="text-fs-dark text-xs flex-shrink-0" />
      </Link>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        {/* Daily Spending Chart */}
        <div className="fs-card p-4 sm:p-5">
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-sm font-bold text-fs-ink">Last 7 Days Spending</h2>
            <Link to="/analytics" className="text-xs font-semibold text-fs-primary hover:underline">
              Full Analytics
            </Link>
          </div>
          <div className="h-48">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data?.dailySpending || []}>
                <defs>
                  <linearGradient id="fsSpendGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#20A66A" stopOpacity={0.25} />
                    <stop offset="95%" stopColor="#20A66A" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11, fill: "#7A858A" }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 11, fill: "#7A858A" }} axisLine={false} tickLine={false} width={45} />
                <Tooltip
                  formatter={(v) => [formatINR(v), "Spent"]}
                  contentStyle={{ borderRadius: 12, border: "1px solid #E5E9E7", fontSize: 12 }}
                />
                <Area type="monotone" dataKey="amount" stroke="#20A66A" strokeWidth={2.2} fill="url(#fsSpendGrad)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Upcoming Payments */}
        <div className="fs-card p-4 sm:p-5">
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-sm font-bold text-fs-ink">Upcoming Payments</h2>
            <Link to="/scheduled" className="text-xs font-semibold text-fs-primary hover:underline">
              Manage
            </Link>
          </div>
          {!data?.upcomingPayments?.length ? (
            <div className="py-8 text-center text-xs text-fs-muted">
              No upcoming payments in the next 14 days.
            </div>
          ) : (
            <div className="space-y-2.5">
              {data.upcomingPayments.map((p) => {
                const isOverdue = new Date(p.nextDueDate) < new Date(new Date().toDateString());
                return (
                  <div
                    key={p._id}
                    className="flex items-center justify-between gap-2 p-3 rounded-xl border border-fs-border"
                  >
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-fs-ink truncate">{p.name}</p>
                      <div className="flex items-center gap-2 mt-0.5">
                        <span className="text-[11px] text-fs-muted">
                          Due {new Date(p.nextDueDate).toLocaleDateString("en-IN", { day: "numeric", month: "short" })}
                        </span>
                        <span
                          className={`fs-pill ${
                            isOverdue ? "bg-red-50 text-fs-expense" : "bg-fs-warning text-amber-900"
                          }`}
                        >
                          {isOverdue ? "Overdue" : "Upcoming"}
                        </span>
                      </div>
                    </div>
                    <div className="flex items-center gap-2 flex-shrink-0">
                      <span className="text-sm font-bold text-fs-expense">{formatINR(p.amount)}</span>
                      <button
                        onClick={() => handleMarkPaid(p._id)}
                        className="px-2.5 py-1.5 rounded-lg bg-fs-mint text-fs-dark text-[11px] font-semibold hover:bg-emerald-100"
                      >
                        Mark Paid
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Transactions Needing Attention */}
      {data?.needsAttention?.length > 0 && (
        <div className="fs-card p-4 sm:p-5 border-amber-200 bg-fs-warning/35">
          <div className="flex items-center gap-2 mb-3">
            <FaExclamationTriangle className="text-amber-700 text-sm" />
            <h2 className="text-sm font-bold text-fs-ink">
              Transactions Needing Attention ({data.needsAttentionCount})
            </h2>
          </div>
          <div className="space-y-2">
            {data.needsAttention.map((tx) => (
              <div
                key={tx._id}
                className="bg-white rounded-xl border border-fs-border p-3 flex items-center justify-between gap-2"
              >
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-fs-ink truncate">{tx.title}</p>
                  <p className="text-xs text-fs-muted">
                    {tx.category} · {tx.source?.toUpperCase()}
                  </p>
                </div>
                <div className="flex items-center gap-2 flex-shrink-0">
                  <span className={`text-sm font-bold ${tx.type === "income" ? "text-fs-income" : "text-fs-expense"}`}>
                    {tx.type === "income" ? "+" : "-"}
                    {formatINR(tx.amount)}
                  </span>
                  <button
                    onClick={() => handleMarkReviewed(tx._id)}
                    className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-fs-primary text-white text-[11px] font-semibold"
                  >
                    <FaCheckCircle />
                    Review
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Recent Transactions */}
      <div className="fs-card p-4 sm:p-5">
        <div className="flex items-center justify-between mb-3">
          <h2 className="text-sm font-bold text-fs-ink">Recent Transactions</h2>
          <Link to="/transactions" className="text-xs font-semibold text-fs-primary hover:underline">
            View All
          </Link>
        </div>
        {!data?.transactions?.length ? (
          <div className="py-8 text-center text-sm text-fs-muted">
            No transactions yet. Tap <span className="font-semibold text-fs-primary">+</span> to add your first one.
          </div>
        ) : (
          <div className="divide-y divide-fs-border">
            {data.transactions.map((tx) => (
              <div key={tx._id} className="py-3 flex items-center justify-between gap-3">
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-fs-ink truncate">{tx.title}</p>
                  <p className="text-xs text-fs-muted">
                    {tx.category} ·{" "}
                    {new Date(tx.date).toLocaleDateString("en-IN", {
                      day: "numeric",
                      month: "short",
                      year: "numeric",
                    })}
                  </p>
                </div>
                <span
                  className={`text-sm font-bold flex-shrink-0 ${
                    tx.type === "income" ? "text-fs-income" : "text-fs-expense"
                  }`}
                >
                  {tx.type === "income" ? "+" : "-"}
                  {formatINR(tx.amount)}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export default Dashboard;
