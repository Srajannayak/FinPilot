import React, { useEffect, useState, useCallback } from "react";
import { FaPlus, FaCheckCircle, FaTrash, FaTimes, FaCalendarAlt, FaSyncAlt } from "react-icons/fa";
import {
  fetchScheduled,
  createScheduled,
  markScheduledPaid,
  deleteScheduled,
} from "../api/finsageApi.js";

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(val) || 0);

const ScheduledPayments = ({ kind = "scheduled" }) => {
  const isSub = kind === "subscription";
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [error, setError] = useState("");
  const [form, setForm] = useState({
    name: "",
    amount: "",
    category: isSub ? "Subscriptions" : "Bills & Utilities",
    frequency: "monthly",
    nextDueDate: new Date().toISOString().slice(0, 10),
    note: "",
  });

  const load = useCallback(async () => {
    try {
      const data = await fetchScheduled(kind);
      setItems(data);
    } catch {
      setError("Failed to load entries.");
    } finally {
      setLoading(false);
    }
  }, [kind]);

  useEffect(() => {
    setLoading(true);
    load();
  }, [load]);

  const handleSave = async (e) => {
    e.preventDefault();
    setError("");
    try {
      await createScheduled({ ...form, kind, amount: Number(form.amount) });
      setShowAdd(false);
      setForm({
        name: "",
        amount: "",
        category: isSub ? "Subscriptions" : "Bills & Utilities",
        frequency: "monthly",
        nextDueDate: new Date().toISOString().slice(0, 10),
        note: "",
      });
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not save item.");
    }
  };

  const handlePay = async (id) => {
    try {
      await markScheduledPaid(id, { recordTransaction: true });
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Could not mark paid.");
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this recurring commitment?")) return;
    await deleteScheduled(id);
    load();
  };

  const monthlyTotal = items
    .filter((i) => i.status === "active")
    .reduce((sum, s) => {
      if (s.frequency === "weekly") return sum + s.amount * 4.33;
      if (s.frequency === "quarterly") return sum + s.amount / 3;
      if (s.frequency === "annual") return sum + s.amount / 12;
      return sum + s.amount;
    }, 0);

  return (
    <div className="p-4 sm:p-6 max-w-4xl mx-auto space-y-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink">
            {isSub ? "Subscriptions" : "Scheduled Payments"}
          </h1>
          <p className="text-xs sm:text-sm text-fs-muted">
            {isSub
              ? "Track recurring plans like Netflix, Gym, Music & Cloud"
              : "Manage rent, EMIs, electricity, internet & insurance bills"}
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

      <div className="fs-card p-5 bg-fs-mint border-emerald-200 flex items-center justify-between">
        <div>
          <p className="text-xs font-medium text-fs-dark">Estimated Monthly Total</p>
          <p className="text-2xl font-extrabold text-fs-ink mt-1">{formatINR(monthlyTotal)}</p>
        </div>
        <div className="w-11 h-11 rounded-2xl bg-white text-fs-primary flex items-center justify-center border border-emerald-200">
          {isSub ? <FaSyncAlt /> : <FaCalendarAlt />}
        </div>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
          {error}
        </div>
      )}

      {loading ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">Loading...</div>
      ) : items.length === 0 ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">
          No {isSub ? "subscriptions" : "scheduled payments"} yet.
        </div>
      ) : (
        <div className="space-y-3">
          {items.map((item) => {
            const isOverdue = new Date(item.nextDueDate) < new Date(new Date().toDateString());
            return (
              <div key={item._id} className="fs-card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2 flex-wrap">
                    <h3 className="text-sm font-bold text-fs-ink">{item.name}</h3>
                    <span className="fs-pill bg-fs-surface text-fs-muted border border-fs-border capitalize">
                      {item.frequency}
                    </span>
                    <span
                      className={`fs-pill ${
                        isOverdue ? "bg-red-50 text-fs-expense" : "bg-fs-warning text-amber-900"
                      }`}
                    >
                      {isOverdue ? "Overdue" : "Upcoming"}
                    </span>
                  </div>
                  <p className="text-xs text-fs-muted mt-1">
                    {item.category} · Next due{" "}
                    {new Date(item.nextDueDate).toLocaleDateString("en-IN", {
                      day: "numeric",
                      month: "short",
                      year: "numeric",
                    })}
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <span className="text-base font-bold text-fs-expense mr-1">
                    {formatINR(item.amount)}
                  </span>
                  <button
                    onClick={() => handlePay(item._id)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-fs-primary text-white text-xs font-semibold hover:bg-fs-dark"
                  >
                    <FaCheckCircle />
                    Mark Paid
                  </button>
                  <button
                    onClick={() => handleDelete(item._id)}
                    className="p-2 rounded-lg text-fs-muted hover:text-fs-expense hover:bg-red-50"
                    aria-label="Delete"
                  >
                    <FaTrash className="text-xs" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {showAdd && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="bg-white w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl border border-fs-border p-5">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-fs-ink">
                Add {isSub ? "Subscription" : "Scheduled Payment"}
              </h2>
              <button onClick={() => setShowAdd(false)} className="p-2 text-fs-muted">
                <FaTimes />
              </button>
            </div>
            <form onSubmit={handleSave} className="space-y-3">
              <input
                required
                placeholder={isSub ? "e.g., Netflix, Gym" : "e.g., Rent, Electricity"}
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
              />
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="Amount (₹)"
                  value={form.amount}
                  onChange={(e) => setForm({ ...form, amount: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                />
                <select
                  value={form.frequency}
                  onChange={(e) => setForm({ ...form, frequency: e.target.value })}
                  className="w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm bg-white"
                >
                  <option value="weekly">Weekly</option>
                  <option value="monthly">Monthly</option>
                  <option value="quarterly">Quarterly</option>
                  <option value="annual">Annual</option>
                </select>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <input
                  placeholder="Category"
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                />
                <input
                  required
                  type="date"
                  value={form.nextDueDate}
                  onChange={(e) => setForm({ ...form, nextDueDate: e.target.value })}
                  className="w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm"
                />
              </div>
              <button
                type="submit"
                className="w-full py-3 rounded-xl bg-fs-primary hover:bg-fs-dark text-white font-semibold text-sm"
              >
                Save
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default ScheduledPayments;
