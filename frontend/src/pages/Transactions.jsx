import React, { useEffect, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  FaPlus,
  FaEdit,
  FaTrash,
  FaArrowUp,
  FaArrowDown,
  FaSearch,
  FaTimes,
  FaExchangeAlt,
} from "react-icons/fa";
import {
  getTransactions,
  createTransaction,
  updateTransaction,
  deleteTransaction,
} from "../api/transactionApi.js";
import { useAuth } from "../context/AuthContext.jsx";
import formatCurrency from "../utils/formatCurrency.js";
import { formatDate, toInputDate } from "../utils/dateHelpers.js";

const CATEGORIES = [
  "Food & Dining", "Transport", "Shopping", "Bills & Utilities",
  "Healthcare", "Entertainment", "Education", "Salary", "Business",
  "Investment", "Freelance", "Other",
];

const EMPTY_FORM = {
  type: "expense",
  title: "",
  amount: "",
  category: "",
  date: toInputDate(new Date()),
  note: "",
};

const TransactionModal = ({ isOpen, onClose, onSubmit, initialData, loading }) => {
  const [form, setForm] = useState(EMPTY_FORM);

  useEffect(() => {
    if (initialData) {
      setForm({
        type: initialData.type,
        title: initialData.title,
        amount: initialData.amount,
        category: initialData.category,
        date: toInputDate(initialData.date),
        note: initialData.note || "",
      });
    } else {
      setForm(EMPTY_FORM);
    }
  }, [initialData, isOpen]);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = (e) => {
    e.preventDefault();
    onSubmit(form);
  };

  if (!isOpen) return null;

  return (
    <AnimatePresence>
      <motion.div
        className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4"
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        exit={{ opacity: 0 }}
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
              {initialData ? "Edit Transaction" : "Add Transaction"}
            </h2>
            <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-xl transition-colors">
              <FaTimes className="text-gray-400" />
            </button>
          </div>

          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            {/* Type toggle */}
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setForm({ ...form, type: "expense" })}
                className={`flex-1 py-2.5 rounded-xl text-sm font-semibold transition-all ${
                  form.type === "expense"
                    ? "bg-red-500 text-white shadow-sm"
                    : "bg-gray-100 text-gray-600 hover:bg-gray-200"
                }`}
              >
                Expense
              </button>
              <button
                type="button"
                onClick={() => setForm({ ...form, type: "income" })}
                className={`flex-1 py-2.5 rounded-xl text-sm font-semibold transition-all ${
                  form.type === "income"
                    ? "bg-emerald-500 text-white shadow-sm"
                    : "bg-gray-100 text-gray-600 hover:bg-gray-200"
                }`}
              >
                Income
              </button>
            </div>

            {/* Title */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Title</label>
              <input
                name="title"
                value={form.title}
                onChange={handleChange}
                required
                placeholder="e.g. Grocery shopping"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Amount */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Amount</label>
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

            {/* Category */}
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
                {CATEGORIES.map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>

            {/* Date */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Date</label>
              <input
                name="date"
                type="date"
                value={form.date}
                onChange={handleChange}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Note */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">Note (optional)</label>
              <input
                name="note"
                value={form.note}
                onChange={handleChange}
                placeholder="Optional note"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            <motion.button
              type="submit"
              disabled={loading}
              className="w-full py-3 bg-emerald-600 text-white font-semibold rounded-xl hover:bg-emerald-700 transition-colors disabled:opacity-60 shadow-sm mt-2"
              whileTap={{ scale: 0.98 }}
            >
              {loading ? "Saving..." : initialData ? "Update Transaction" : "Add Transaction"}
            </motion.button>
          </form>
        </motion.div>
      </motion.div>
    </AnimatePresence>
  );
};

const Transactions = () => {
  const { user } = useAuth();
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [search, setSearch] = useState("");
  const [filterType, setFilterType] = useState("all");

  const currency = user?.currency || "INR";

  useEffect(() => {
    fetchTransactions();
  }, []);

  const fetchTransactions = async () => {
    try {
      const { data } = await getTransactions();
      setTransactions(data);
    } catch {
      setError("Failed to load transactions.");
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (form) => {
    setSubmitting(true);
    try {
      if (editing) {
        const { data } = await updateTransaction(editing._id, form);
        setTransactions((prev) =>
          prev.map((t) => (t._id === editing._id ? data : t))
        );
      } else {
        const { data } = await createTransaction(form);
        setTransactions((prev) => [data, ...prev]);
      }
      setShowModal(false);
      setEditing(null);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to save transaction.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this transaction?")) return;
    try {
      await deleteTransaction(id);
      setTransactions((prev) => prev.filter((t) => t._id !== id));
    } catch {
      setError("Failed to delete transaction.");
    }
  };

  const handleEdit = (t) => {
    setEditing(t);
    setShowModal(true);
  };

  const handleAdd = () => {
    setEditing(null);
    setShowModal(true);
  };

  const filtered = transactions.filter((t) => {
    const matchType = filterType === "all" || t.type === filterType;
    const matchSearch =
      !search ||
      t.title.toLowerCase().includes(search.toLowerCase()) ||
      t.category.toLowerCase().includes(search.toLowerCase());
    return matchType && matchSearch;
  });

  const totalIncome = transactions
    .filter((t) => t.type === "income")
    .reduce((s, t) => s + t.amount, 0);
  const totalExpense = transactions
    .filter((t) => t.type === "expense")
    .reduce((s, t) => s + t.amount, 0);

  return (
    <div className="p-6 md:p-8 space-y-6">
      {/* Header */}
      <motion.div
        className="flex flex-col sm:flex-row sm:items-center justify-between gap-4"
        initial={{ opacity: 0, y: -12 }}
        animate={{ opacity: 1, y: 0 }}
      >
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Transactions</h1>
          <p className="text-gray-500 text-sm mt-0.5">Manage your income and expenses</p>
        </div>
        <motion.button
          onClick={handleAdd}
          className="flex items-center gap-2 px-5 py-2.5 bg-emerald-600 text-white rounded-xl text-sm font-semibold hover:bg-emerald-700 transition-colors shadow-sm shadow-emerald-100 self-start sm:self-auto"
          whileTap={{ scale: 0.97 }}
        >
          <FaPlus className="text-xs" />
          Add Transaction
        </motion.button>
      </motion.div>

      {/* Summary mini cards */}
      <div className="grid grid-cols-2 gap-4">
        <div className="bg-white rounded-2xl p-4 border border-gray-100 shadow-sm">
          <p className="text-xs text-gray-500 mb-1">Total Income</p>
          <p className="text-lg font-bold text-emerald-600">{formatCurrency(totalIncome, currency)}</p>
        </div>
        <div className="bg-white rounded-2xl p-4 border border-gray-100 shadow-sm">
          <p className="text-xs text-gray-500 mb-1">Total Expense</p>
          <p className="text-lg font-bold text-red-500">{formatCurrency(totalExpense, currency)}</p>
        </div>
      </div>

      {/* Filters */}
      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <FaSearch className="absolute left-3.5 top-1/2 -translate-y-1/2 text-gray-400 text-xs" />
          <input
            type="text"
            placeholder="Search transactions..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-9 pr-4 py-2.5 bg-white border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
          />
        </div>
        <div className="flex gap-2">
          {["all", "income", "expense"].map((type) => (
            <button
              key={type}
              onClick={() => setFilterType(type)}
              className={`px-4 py-2.5 rounded-xl text-sm font-medium transition-all ${
                filterType === type
                  ? "bg-emerald-600 text-white shadow-sm"
                  : "bg-white border border-gray-200 text-gray-600 hover:border-emerald-300"
              }`}
            >
              {type.charAt(0).toUpperCase() + type.slice(1)}
            </button>
          ))}
        </div>
      </div>

      {/* Error */}
      {error && (
        <div className="bg-red-50 border border-red-200 rounded-xl p-3 text-red-600 text-sm">{error}</div>
      )}

      {/* List */}
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100"
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.1 }}
      >
        {loading ? (
          <div className="flex items-center justify-center py-16">
            <div className="w-8 h-8 border-3 border-emerald-500 border-t-transparent rounded-full animate-spin" />
          </div>
        ) : filtered.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-16 text-gray-400">
            <FaExchangeAlt className="text-4xl mb-3 opacity-20" />
            <p className="text-sm font-medium">
              {search || filterType !== "all"
                ? "No transactions match your filter"
                : "No transactions yet — add your first one!"}
            </p>
          </div>
        ) : (
          <div className="divide-y divide-gray-50">
            <AnimatePresence>
              {filtered.map((t, i) => (
                <motion.div
                  key={t._id}
                  className="flex items-center justify-between px-5 py-4 hover:bg-gray-50/70 transition-colors"
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, x: -20 }}
                  transition={{ delay: i * 0.03 }}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className={`w-9 h-9 rounded-xl flex items-center justify-center flex-shrink-0 ${
                        t.type === "income" ? "bg-emerald-50" : "bg-red-50"
                      }`}
                    >
                      {t.type === "income" ? (
                        <FaArrowUp className="text-emerald-500 text-sm" />
                      ) : (
                        <FaArrowDown className="text-red-400 text-sm" />
                      )}
                    </div>
                    <div className="min-w-0">
                      <p className="font-medium text-gray-800 text-sm truncate">{t.title}</p>
                      <p className="text-xs text-gray-400">
                        {t.category} · {formatDate(t.date)}
                      </p>
                      {t.source === "sms" && (
                        <span className="inline-flex items-center gap-1 mt-0.5 px-1.5 py-0.5 bg-emerald-50 text-emerald-600 text-xs font-medium rounded-full border border-emerald-100">
                          📱 Auto detected
                        </span>
                      )}
                    </div>
                  </div>
                  <div className="flex items-center gap-3 ml-4 flex-shrink-0">
                    <span
                      className={`font-semibold text-sm ${
                        t.type === "income" ? "text-emerald-600" : "text-red-500"
                      }`}
                    >
                      {t.type === "income" ? "+" : "-"}
                      {formatCurrency(t.amount, currency)}
                    </span>
                    <div className="flex gap-1">
                      <button
                        onClick={() => handleEdit(t)}
                        className="p-2 text-gray-400 hover:text-emerald-600 hover:bg-emerald-50 rounded-lg transition-colors"
                        title="Edit"
                      >
                        <FaEdit className="text-xs" />
                      </button>
                      <button
                        onClick={() => handleDelete(t._id)}
                        className="p-2 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-colors"
                        title="Delete"
                      >
                        <FaTrash className="text-xs" />
                      </button>
                    </div>
                  </div>
                </motion.div>
              ))}
            </AnimatePresence>
          </div>
        )}
      </motion.div>

      {/* Modal */}
      <TransactionModal
        isOpen={showModal}
        onClose={() => { setShowModal(false); setEditing(null); }}
        onSubmit={handleSubmit}
        initialData={editing}
        loading={submitting}
      />
    </div>
  );
};

export default Transactions;
