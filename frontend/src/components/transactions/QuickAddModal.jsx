import React, { useState } from "react";
import { FaTimes } from "react-icons/fa";
import api from "../../api/axios.js";

const CATEGORIES = [
  "Food & Dining",
  "Shopping",
  "Healthcare",
  "Entertainment",
  "Travel",
  "Bills & Utilities",
  "Subscriptions",
  "Education",
  "Salary",
  "Freelance",
  "Investment",
  "Other",
];

const QuickAddModal = ({ onClose, onSaved }) => {
  const [form, setForm] = useState({
    type: "expense",
    title: "",
    amount: "",
    category: "Food & Dining",
    date: new Date().toISOString().slice(0, 10),
    source: "manual",
    note: "",
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.title.trim() || !form.amount || Number(form.amount) <= 0) {
      setError("Enter a valid merchant/title and positive amount.");
      return;
    }
    setSaving(true);
    setError("");
    try {
      await api.post("/transactions", {
        ...form,
        title: form.title.trim(),
        merchant: form.title.trim(),
        amount: Number(form.amount),
      });
      onSaved?.();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to save transaction.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/40 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="bg-white w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl border border-fs-border p-5 max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-lg font-bold text-fs-ink">Add Transaction</h2>
          <button
            onClick={onClose}
            aria-label="Close"
            className="p-2 rounded-full hover:bg-fs-surface text-fs-muted"
          >
            <FaTimes />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2 p-1 bg-fs-surface rounded-xl border border-fs-border mb-4">
          {["expense", "income"].map((t) => (
            <button
              key={t}
              type="button"
              onClick={() =>
                setForm((f) => ({
                  ...f,
                  type: t,
                  category: t === "income" ? "Salary" : "Food & Dining",
                }))
              }
              className={`py-2 rounded-lg text-sm font-semibold capitalize transition-colors ${
                form.type === t
                  ? t === "expense"
                    ? "bg-white text-fs-expense border border-fs-border"
                    : "bg-white text-fs-income border border-fs-border"
                  : "text-fs-muted"
              }`}
            >
              {t}
            </button>
          ))}
        </div>

        {error && (
          <div className="mb-3 p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-3">
          <div>
            <label className="text-xs font-medium text-fs-muted">Merchant / Title</label>
            <input
              type="text"
              value={form.title}
              onChange={(e) => setForm({ ...form, title: e.target.value })}
              placeholder="e.g., Zomato, Salary"
              className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm focus:outline-none focus:ring-2 focus:ring-fs-primary/30 focus:border-fs-primary"
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium text-fs-muted">Amount (₹)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                value={form.amount}
                onChange={(e) => setForm({ ...form, amount: e.target.value })}
                placeholder="0.00"
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm focus:outline-none focus:ring-2 focus:ring-fs-primary/30 focus:border-fs-primary"
                required
              />
            </div>
            <div>
              <label className="text-xs font-medium text-fs-muted">Date</label>
              <input
                type="date"
                value={form.date}
                onChange={(e) => setForm({ ...form, date: e.target.value })}
                className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm focus:outline-none focus:ring-2 focus:ring-fs-primary/30 focus:border-fs-primary"
                required
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="text-xs font-medium text-fs-muted">Category</label>
              <select
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="mt-1 w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm bg-white focus:outline-none focus:ring-2 focus:ring-fs-primary/30"
              >
                {CATEGORIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="text-xs font-medium text-fs-muted">Source</label>
              <select
                value={form.source}
                onChange={(e) => setForm({ ...form, source: e.target.value })}
                className="mt-1 w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm bg-white focus:outline-none focus:ring-2 focus:ring-fs-primary/30"
              >
                <option value="manual">Manual</option>
                <option value="upi">UPI</option>
                <option value="card">Card</option>
                <option value="bank">Bank</option>
                <option value="sms">SMS</option>
              </select>
            </div>
          </div>

          <div>
            <label className="text-xs font-medium text-fs-muted">Note (optional)</label>
            <input
              type="text"
              value={form.note}
              onChange={(e) => setForm({ ...form, note: e.target.value })}
              placeholder="Add a short note"
              className="mt-1 w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm focus:outline-none focus:ring-2 focus:ring-fs-primary/30"
            />
          </div>

          <button
            type="submit"
            disabled={saving}
            className="w-full py-3 rounded-xl bg-fs-primary hover:bg-fs-dark text-white font-semibold text-sm transition-colors disabled:opacity-60"
          >
            {saving ? "Saving..." : "Save Transaction"}
          </button>
        </form>
      </div>
    </div>
  );
};

export default QuickAddModal;
