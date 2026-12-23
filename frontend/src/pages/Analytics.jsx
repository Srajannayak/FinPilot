import React, { useEffect, useState, useCallback } from "react";
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  LineChart,
  Line,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from "recharts";
import { FaLightbulb } from "react-icons/fa";
import { fetchAnalyticsInsights } from "../api/finsageApi.js";

const COLORS = ["#20A66A", "#167A50", "#4CC38A", "#C83D55", "#E5A93C", "#5B7CFA", "#7A858A"];

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(Number(val) || 0);

const currentMonthStr = () => {
  const n = new Date();
  return `${n.getFullYear()}-${String(n.getMonth() + 1).padStart(2, "0")}`;
};

const Analytics = () => {
  const [month, setMonth] = useState(currentMonthStr());
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const res = await fetchAnalyticsInsights(month);
      setData(res);
    } catch {
      setError("Failed to load financial analytics.");
    } finally {
      setLoading(false);
    }
  }, [month]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <div className="p-4 sm:p-6 max-w-6xl mx-auto space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink">Financial Analytics</h1>
          <p className="text-xs sm:text-sm text-fs-muted">
            {data?.hasData
              ? `Live from ${data.transactionCount} transaction(s)`
              : "No transactions recorded for this month"}
          </p>
        </div>
        <input
          type="month"
          value={month}
          onChange={(e) => setMonth(e.target.value)}
          className="px-3.5 py-2 rounded-xl bg-white border border-fs-border text-sm font-medium text-fs-ink"
        />
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
          {error}
        </div>
      )}

      {loading ? (
        <div className="fs-card p-10 text-center text-sm text-fs-muted">Loading analytics...</div>
      ) : (
        <>
          {/* KPI Strip */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
            <div className="fs-card p-4">
              <p className="text-xs text-fs-muted">Income</p>
              <p className="text-lg font-bold text-fs-income mt-1">{formatINR(data?.totalIncome)}</p>
            </div>
            <div className="fs-card p-4">
              <p className="text-xs text-fs-muted">Spending</p>
              <p className="text-lg font-bold text-fs-expense mt-1">{formatINR(data?.totalExpense)}</p>
            </div>
            <div className="fs-card p-4">
              <p className="text-xs text-fs-muted">Daily Avg</p>
              <p className="text-lg font-bold text-fs-ink mt-1">{formatINR(data?.dailyAverage)}</p>
            </div>
            <div className="fs-card p-4">
              <p className="text-xs text-fs-muted">Savings Rate</p>
              <p className="text-lg font-bold text-fs-dark mt-1">
                {data?.savingsRate !== null && data?.savingsRate !== undefined
                  ? `${data.savingsRate}%`
                  : "—"}
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            {/* Spending Donut Chart */}
            <div className="fs-card p-5">
              <h2 className="text-sm font-bold text-fs-ink mb-3">Spending by Category</h2>
              {!data?.categories?.length ? (
                <div className="h-60 flex items-center justify-center text-sm text-fs-muted">
                  No expenses in this period.
                </div>
              ) : (
                <div className="relative h-60">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={data.categories}
                        dataKey="amount"
                        nameKey="category"
                        innerRadius={68}
                        outerRadius={96}
                        paddingAngle={2}
                      >
                        {data.categories.map((c, idx) => (
                          <Cell key={c.category} fill={COLORS[idx % COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip formatter={(v) => formatINR(v)} />
                    </PieChart>
                  </ResponsiveContainer>
                  <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
                    <span className="text-[11px] text-fs-muted">Total Spent</span>
                    <span className="text-lg font-extrabold text-fs-ink">
                      {formatINR(data.totalExpense)}
                    </span>
                  </div>
                </div>
              )}
            </div>

            {/* Daily Spending Trend */}
            <div className="fs-card p-5">
              <h2 className="text-sm font-bold text-fs-ink mb-3">Daily Spending Trend</h2>
              <div className="h-60">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={data?.dailyTrend || []}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#E5E9E7" vertical={false} />
                    <XAxis dataKey="label" tick={{ fontSize: 10, fill: "#7A858A" }} axisLine={false} tickLine={false} />
                    <YAxis tick={{ fontSize: 10, fill: "#7A858A" }} axisLine={false} tickLine={false} width={45} />
                    <Tooltip
                      formatter={(val, name, item) => [
                        `${formatINR(val)} (${item.payload.count} tx)`,
                        "Spent",
                      ]}
                      labelFormatter={(lbl) => `Day ${lbl}`}
                      contentStyle={{ borderRadius: 12, border: "1px solid #E5E9E7", fontSize: 12 }}
                    />
                    <Line
                      type="monotone"
                      dataKey="amount"
                      stroke="#20A66A"
                      strokeWidth={2.2}
                      dot={false}
                      activeDot={{ r: 5, fill: "#20A66A" }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Top Spending Categories */}
          <div className="fs-card p-5">
            <h2 className="text-sm font-bold text-fs-ink mb-4">Top Spending Categories</h2>
            {!data?.categories?.length ? (
              <p className="text-sm text-fs-muted">Add expense transactions to see category rankings.</p>
            ) : (
              <div className="space-y-3.5">
                {data.categories.map((cat, idx) => (
                  <div key={cat.category}>
                    <div className="flex items-center justify-between text-sm mb-1">
                      <div className="flex items-center gap-2">
                        <span className="w-5 h-5 rounded-full bg-fs-mint text-fs-dark text-[11px] font-bold flex items-center justify-center">
                          {idx + 1}
                        </span>
                        <span className="font-semibold text-fs-ink">{cat.category}</span>
                        {cat.momChange !== null && (
                          <span
                            className={`fs-pill ${
                              cat.momChange > 0
                                ? "bg-red-50 text-fs-expense"
                                : "bg-fs-mint text-fs-income"
                            }`}
                          >
                            {cat.momChange > 0 ? "+" : ""}
                            {cat.momChange}% MoM
                          </span>
                        )}
                      </div>
                      <span className="font-bold text-fs-ink">
                        {formatINR(cat.amount)}{" "}
                        <span className="text-xs font-normal text-fs-muted">({cat.percentage}%)</span>
                      </span>
                    </div>
                    <div className="h-2 bg-fs-surface rounded-full overflow-hidden border border-fs-border">
                      <div
                        className="h-full rounded-full"
                        style={{
                          width: `${Math.min(100, cat.percentage)}%`,
                          backgroundColor: COLORS[idx % COLORS.length],
                        }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Smart Financial Insights */}
          <div className="fs-card p-5 bg-fs-mint/50 border-emerald-200">
            <div className="flex items-center gap-2 mb-3">
              <FaLightbulb className="text-fs-primary" />
              <h2 className="text-sm font-bold text-fs-ink">Smart Financial Insights</h2>
            </div>
            {!data?.insights?.length ? (
              <p className="text-sm text-fs-muted">
                Record a few transactions to unlock real, data-backed spending insights.
              </p>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {data.insights.map((ins, i) => (
                  <div key={i} className="bg-white rounded-xl border border-fs-border p-3.5">
                    <p className="text-xs font-bold text-fs-dark">{ins.title}</p>
                    <p className="text-xs text-fs-muted mt-1 leading-relaxed">{ins.message}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};

export default Analytics;
