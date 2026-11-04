import React, { useEffect, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  FaPlus, FaEdit, FaTrash, FaTimes, FaWallet,
} from "react-icons/fa";
import {
  getBudgets, createBudget, updateBudget, deleteBudget,
} from "../api/budgetApi.js";
import { getTransactions } from "../api/transactionApi.js";
import { useAuth } from "../context/AuthContext.jsx";
import formatCurrency from "../utils/formatCurrency.js";

const CATEGORIES = [
  "Food & Dining", "Transport", "Shopping", "Bills & Utilities",
  "Healthcare", "Entertainment", "Education", "Business", "Other",
];

const EMPTY_FORM = { category: "", amount: "", period: "monthly" };

const BudgetModal = ({ isOpen, onClose, onSubmit, initialData, loading }) => {
  const [form, setForm] = useState(EMPTY_FORM);

  useEffect(() => {
    if (initialData) {
      setForm({
        category: initialData.category,
        amount: initialData.amount,
        period: initialData.period,
      });
    } else {
      setForm(EMPTY_FORM);
    }
  }, [initialData, isOpen]);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  if (!isOpen) return null;

  return (
    <AnimatePresence>
      <motion.div
        className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4"
        initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
        onClick={onClose}
      >
        <motion.div
          className="bg-white rounded-3xl shadow-2xl w-full max-w-md"
          initial={{ scale: 0.95, opacity: 0, y: 20 }}
          animate={{ scale: 1, opacity: 1, y: 0 }}
          exit={{ scale: 0.95, opacity: 0, y: 20 }}
          onClick={(e) => e.stopPropagation()}
        >
          <div className="p-6 border-b border-gray-100 flex items-center justify-between">
            <h2 className="text-lg font-bold text-gray-900">
              {initialData ? "Edit Budget" : "Create Budget"}
            </h2>
            <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-xl">
              <FaTimes className="text-gray-400" />
            </button>
          </div>

          <form
            onSubmit={(e) => { e.preventDefault(); onSubmit(form); }}
            className="p-6 space-y-4"
          >
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Category</label>
              <select
                name="category"
                value={form.category}
                onChange={handleChange}
                required
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400 bg-white"
              >
                <option value="">Select category</option>
                {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
              </select>
            </div>

            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Budget Limit</label>
              <input
                name="amount"
                type="number"
                min="0"
                step="any"
                value={form.amount}
                onChange={handleChange}
                required
                placeholder="0.00"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Period</label>
              <select
                name="period"
                value={form.period}
                onChange={handleChange}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400 bg-white"
              >
                <option value="weekly">Weekly</option>
                <option value="monthly">Monthly</option>
                <option value="yearly">Yearly</option>
              </select>
            </div>

            <motion.button
              type="submit"
              disabled={loading}
              className="w-full py-3 bg-emerald-600 text-white font-semibold rounded-xl hover:bg-emerald-700 transition-colors disabled:opacity-60 shadow-sm mt-2"
              whileTap={{ scale: 0.98 }}
            >
              {loading ? "Saving..." : initialData ? "Update Budget" : "Create Budget"}
            </motion.button>
          </form>
        </motion.div>
      </motion.div>
    </AnimatePresence>
  );
};

const BudgetCard = ({ budget, spent, onEdit, onDelete, currency }) => {
  const pct = budget.amount > 0 ? Math.min((spent / budget.amount) * 100, 100) : 0;
  const over = spent > budget.amount;
  const remaining = budget.amount - spent;

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
    >
      <div className="flex items-start justify-between mb-3">
        <div>
          <h3 className="font-semibold text-gray-900">{budget.category}</h3>
          <span className="text-xs text-gray-400 capitalize">{budget.period}</span>
        </div>
        <div className="flex gap-1">
          <button
            onClick={() => onEdit(budget)}
            className="p-2 text-gray-400 hover:text-emerald-600 hover:bg-emerald-50 rounded-lg transition-colors"
          >
            <FaEdit className="text-xs" />
          </button>
          <button
            onClick={() => onDelete(budget._id)}
            className="p-2 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-colors"
          >
            <FaTrash className="text-xs" />
          </button>
        </div>
      </div>

      <div className="mb-3">
        <div className="flex justify-between text-sm mb-1.5">
          <span className="text-gray-500">Spent</span>
          <span className={over ? "text-red-500 font-semibold" : "text-gray-700 font-semibold"}>
            {formatCurrency(spent, currency)} / {formatCurrency(budget.amount, currency)}
          </span>
        </div>
        <div className="h-2.5 bg-gray-100 rounded-full overflow-hidden">
          <motion.div
            className={`h-full rounded-full ${over ? "bg-red-500" : "bg-emerald-500"}`}
            initial={{ width: 0 }}
            animate={{ width: `${pct}%` }}
            transition={{ duration: 0.6 }}
          />
        </div>
      </div>

      <div className="flex justify-between items-center">
        <span className="text-xs text-gray-400">{Math.round(pct)}% used</span>
        <span
          className={`text-sm font-semibold ${
            over ? "text-red-500" : "text-emerald-600"
          }`}
        >
          {over
            ? `Over by ${formatCurrency(Math.abs(remaining), currency)}`
            : `${formatCurrency(remaining, currency)} left`}
        </span>
      </div>

      {over && (
        <div className="mt-2.5 text-xs text-red-500 bg-red-50 rounded-lg px-3 py-1.5">
          ⚠ Over budget this {budget.period}
        </div>
      )}
    </motion.div>
  );
};

const Budget = () => {
  const { user } = useAuth();
  const [budgets, setBudgets] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [error, setError] = useState("");

  const currency = user?.currency || "INR";

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [budgetRes, txRes] = await Promise.all([getBudgets(), getTransactions()]);
        setBudgets(budgetRes.data);
        setTransactions(txRes.data);
      } catch {
        setError("Failed to load budget data.");
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, []);

  const getSpentForBudget = (budget) => {
    const now = new Date();
    let start;

    if (budget.period === "weekly") {
      start = new Date(now);
      start.setDate(now.getDate() - now.getDay());
      start.setHours(0, 0, 0, 0);
    } else if (budget.period === "monthly") {
      start = new Date(now.getFullYear(), now.getMonth(), 1);
    } else {
      start = new Date(now.getFullYear(), 0, 1);
    }

    return transactions
      .filter(
        (t) =>
          t.type === "expense" &&
          t.category === budget.category &&
          new Date(t.date) >= start
      )
      .reduce((sum, t) => sum + t.amount, 0);
  };

  const handleSubmit = async (form) => {
    setSubmitting(true);
    try {
      if (editing) {
        const { data } = await updateBudget(editing._id, form);
        setBudgets((prev) => prev.map((b) => (b._id === editing._id ? data : b)));
      } else {
        const { data } = await createBudget(form);
        setBudgets((prev) => [data, ...prev]);
      }
      setShowModal(false);
      setEditing(null);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to save budget.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this budget?")) return;
    try {
      await deleteBudget(id);
      setBudgets((prev) => prev.filter((b) => b._id !== id));
    } catch {
      setError("Failed to delete budget.");
    }
  };

  if (loading) {
    return (
      <div className="flex-1 flex items-center justify-center min-h-screen">
        <div className="w-10 h-10 border-4 border-emerald-500 border-t-transparent rounded-full animate-spin" />
      </div>
    );
  }

  return (
    <div className="p-6 md:p-8 space-y-6">
      <motion.div
        className="flex flex-col sm:flex-row sm:items-center justify-between gap-4"
        initial={{ opacity: 0, y: -12 }} animate={{ opacity: 1, y: 0 }}
      >
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Budget</h1>
          <p className="text-gray-500 text-sm mt-0.5">Set spending limits by category</p>
        </div>
        <motion.button
          onClick={() => { setEditing(null); setShowModal(true); }}
          className="flex items-center gap-2 px-5 py-2.5 bg-emerald-600 text-white rounded-xl text-sm font-semibold hover:bg-emerald-700 transition-colors shadow-sm self-start sm:self-auto"
          whileTap={{ scale: 0.97 }}
        >
          <FaPlus className="text-xs" />
          New Budget
        </motion.button>
      </motion.div>

      {error && (
        <div className="bg-red-50 border border-red-200 rounded-xl p-3 text-red-600 text-sm">{error}</div>
      )}

      {budgets.length === 0 ? (
        <motion.div
          className="bg-white rounded-2xl shadow-sm border border-gray-100 p-16 text-center"
          initial={{ opacity: 0 }} animate={{ opacity: 1 }}
        >
          <FaWallet className="mx-auto text-5xl text-gray-200 mb-4" />
          <p className="text-gray-500 font-medium">No budgets set yet</p>
          <p className="text-gray-400 text-sm mt-1">Create your first budget to track spending</p>
        </motion.div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
          <AnimatePresence>
            {budgets.map((budget) => (
              <BudgetCard
                key={budget._id}
                budget={budget}
                spent={getSpentForBudget(budget)}
                onEdit={(b) => { setEditing(b); setShowModal(true); }}
                onDelete={handleDelete}
                currency={currency}
              />
            ))}
          </AnimatePresence>
        </div>
      )}

      <BudgetModal
        isOpen={showModal}
        onClose={() => { setShowModal(false); setEditing(null); }}
        onSubmit={handleSubmit}
        initialData={editing}
        loading={submitting}
      />
    </div>
  );
};

export default Budget;
