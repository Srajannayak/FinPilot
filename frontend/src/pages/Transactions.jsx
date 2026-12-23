import React, { useEffect, useState, useCallback } from "react";
import {
  FaPlus,
  FaSearch,
  FaTrash,
  FaCheckCircle,
  FaExclamationTriangle,
  FaArrowUp,
  FaArrowDown,
} from "react-icons/fa";
import { fetchTransactionsFiltered } from "../api/finsageApi.js";
import api from "../api/axios.js";
import QuickAddModal from "../components/transactions/QuickAddModal.jsx";

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(val) || 0);

const FILTER_CHIPS = [
  { key: "all", label: "All" },
  { key: "attention", label: "Needs Attention" },
  { key: "expense", label: "Expenses" },
  { key: "income", label: "Income" },
];

const Transactions = () => {
  const [transactions, setTransactions] = useState([]);
  const [chip, setChip] = useState("all");
  const [source, setSource] = useState("all");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setError("");
    try {
      const params = {};
      if (chip === "expense" || chip === "income") params.type = chip;
      if (chip === "attention") params.needsAttention = "true";
      if (source !== "all") params.source = source;
      if (search.trim()) params.search = search.trim();
      const data = await fetchTransactionsFiltered(params);
      setTransactions(data);
    } catch {
      setError("Failed to load transactions.");
    } finally {
      setLoading(false);
    }
  }, [chip, source, search]);

  useEffect(() => {
    const t = setTimeout(load, 200);
    window.addEventListener("finsage:data-updated", load);
    return () => {
      clearTimeout(t);
      window.removeEventListener("finsage:data-updated", load);
    };
  }, [load]);

  const handleReview = async (id) => {
    await api.put(`/transactions/${id}`, { needsAttention: false, reviewed: true });
    load();
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this transaction?")) return;
    await api.delete(`/transactions/${id}`);
    load();
  };

  return (
    <div className="p-4 sm:p-6 max-w-5xl mx-auto space-y-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink">Transactions</h1>
          <p className="text-xs sm:text-sm text-fs-muted">
            {transactions.length} recorded {transactions.length === 1 ? "entry" : "entries"}
          </p>
        </div>
        <button
          onClick={() => setShowAdd(true)}
          className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-fs-primary hover:bg-fs-dark text-white text-sm font-semibold"
        >
          <FaPlus className="text-xs" />
          Add
        </button>
      </div>

      {/* Search + Source */}
      <div className="flex flex-col sm:flex-row gap-2.5">
        <div className="relative flex-1">
          <FaSearch className="absolute left-3.5 top-1/2 -translate-y-1/2 text-fs-muted text-xs" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search merchant, category, or note..."
            className="w-full pl-9 pr-4 py-2.5 rounded-xl bg-white border border-fs-border text-sm focus:outline-none focus:ring-2 focus:ring-fs-primary/30 focus:border-fs-primary"
          />
        </div>
        <select
          value={source}
          onChange={(e) => setSource(e.target.value)}
          className="px-3.5 py-2.5 rounded-xl bg-white border border-fs-border text-sm text-fs-ink"
        >
          <option value="all">All Sources</option>
          <option value="manual">Manual</option>
          <option value="sms">Android SMS</option>
          <option value="upi">UPI</option>
          <option value="card">Card</option>
          <option value="bank">Bank</option>
        </select>
      </div>

      {/* Filter Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {FILTER_CHIPS.map((c) => (
          <button
            key={c.key}
            onClick={() => setChip(c.key)}
            className={`flex-shrink-0 px-4 py-2 rounded-full text-xs font-semibold border transition-colors ${
              chip === c.key
                ? "bg-fs-primary text-white border-fs-primary"
                : "bg-white text-fs-muted border-fs-border hover:border-fs-primary"
            }`}
          >
            {c.label}
          </button>
        ))}
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
          {error}
        </div>
      )}

      {/* List */}
      {loading ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">Loading transactions...</div>
      ) : transactions.length === 0 ? (
        <div className="fs-card p-10 text-center text-sm text-fs-muted">
          No matching transactions found.
        </div>
      ) : (
        <div className="space-y-2.5">
          {transactions.map((tx) => (
            <div
              key={tx._id}
              className="fs-card p-3.5 sm:p-4 flex items-center justify-between gap-3 hover:border-emerald-200 transition-colors"
            >
              <div className="flex items-center gap-3 min-w-0">
                <div
                  className={`w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0 ${
                    tx.type === "income"
                      ? "bg-fs-mint text-fs-income"
                      : "bg-red-50 text-fs-expense"
                  }`}
                >
                  {tx.type === "income" ? <FaArrowDown className="text-xs" /> : <FaArrowUp className="text-xs" />}
                </div>
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p className="text-sm font-semibold text-fs-ink truncate">
                      {tx.merchant || tx.title}
                    </p>
                    {(tx.needsAttention || !tx.reviewed) && (
                      <span className="fs-pill bg-fs-warning text-amber-900">
                        <FaExclamationTriangle className="text-[9px]" />
                        Review
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-fs-muted mt-0.5 truncate">
                    {tx.category} · {tx.source?.toUpperCase()} ·{" "}
                    {new Date(tx.date).toLocaleDateString("en-IN", {
                      day: "numeric",
                      month: "short",
                      year: "numeric",
                    })}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-2 flex-shrink-0">
                <span
                  className={`text-sm font-bold ${
                    tx.type === "income" ? "text-fs-income" : "text-fs-expense"
                  }`}
                >
                  {tx.type === "income" ? "+" : "-"}
                  {formatINR(tx.amount)}
                </span>
                {(tx.needsAttention || !tx.reviewed) && (
                  <button
                    onClick={() => handleReview(tx._id)}
                    title="Mark reviewed"
                    className="p-2 rounded-lg bg-fs-mint text-fs-dark hover:bg-emerald-100"
                  >
                    <FaCheckCircle className="text-xs" />
                  </button>
                )}
                <button
                  onClick={() => handleDelete(tx._id)}
                  title="Delete"
                  className="p-2 rounded-lg text-fs-muted hover:text-fs-expense hover:bg-red-50"
                >
                  <FaTrash className="text-xs" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {showAdd && (
        <QuickAddModal
          onClose={() => setShowAdd(false)}
          onSaved={() => {
            setShowAdd(false);
            load();
          }}
        />
      )}
    </div>
  );
};

export default Transactions;
