import React, { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { FaTimes } from "react-icons/fa";
import { toInputDate } from "../../utils/dateHelpers.js";

const GOAL_CATEGORIES = [
  "Emergency Fund", "Travel", "Home", "Car", "Education",
  "Investment", "Wedding", "Gadget", "Health", "Other",
];

const EMPTY_FORM = {
  title: "",
  targetAmount: "",
  currentAmount: "",
  targetDate: toInputDate(new Date(Date.now() + 30 * 24 * 60 * 60 * 1000)),
  category: "",
};

const CreateGoalModal = ({ isOpen, onClose, onCreate, loading }) => {
  const [form, setForm] = useState(EMPTY_FORM);

  const handleChange = (e) =>
    setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = (e) => {
    e.preventDefault();
    onCreate({
      ...form,
      targetAmount: Number(form.targetAmount),
      currentAmount: Number(form.currentAmount) || 0,
    });
  };

  const handleClose = () => {
    setForm(EMPTY_FORM);
    onClose();
  };

  if (!isOpen) return null;

  return (
    <AnimatePresence>
      <motion.div
        className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4"
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        exit={{ opacity: 0 }}
        onClick={handleClose}
      >
        <motion.div
          className="bg-white rounded-3xl shadow-2xl w-full max-w-md"
          initial={{ scale: 0.95, opacity: 0, y: 24 }}
          animate={{ scale: 1, opacity: 1, y: 0 }}
          exit={{ scale: 0.95, opacity: 0, y: 24 }}
          onClick={(e) => e.stopPropagation()}
        >
          <div className="p-6 border-b border-gray-100 flex items-center justify-between">
            <h2 className="text-lg font-bold text-gray-900">Create New Goal</h2>
            <button
              onClick={handleClose}
              className="p-2 hover:bg-gray-100 rounded-xl transition-colors"
            >
              <FaTimes className="text-gray-400" />
            </button>
          </div>

          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            {/* Goal name */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">
                Goal Name
              </label>
              <input
                name="title"
                value={form.title}
                onChange={handleChange}
                required
                placeholder="e.g. Emergency Fund"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Target amount */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">
                Target Amount
              </label>
              <input
                name="targetAmount"
                type="number"
                min="1"
                step="any"
                value={form.targetAmount}
                onChange={handleChange}
                required
                placeholder="0.00"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Already saved */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">
                Already Saved
              </label>
              <input
                name="currentAmount"
                type="number"
                min="0"
                step="any"
                value={form.currentAmount}
                onChange={handleChange}
                placeholder="0.00"
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Target date */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">
                Target Date
              </label>
              <input
                name="targetDate"
                type="date"
                value={form.targetDate}
                onChange={handleChange}
                required
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            </div>

            {/* Category */}
            <div>
              <label className="text-sm font-medium text-gray-700 block mb-1">
                Category
              </label>
              <select
                name="category"
                value={form.category}
                onChange={handleChange}
                required
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400 bg-white"
              >
                <option value="">Select category</option>
                {GOAL_CATEGORIES.map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>

            <motion.button
              type="submit"
              disabled={loading}
              className="w-full py-3 bg-emerald-600 text-white font-semibold rounded-xl hover:bg-emerald-700 transition-colors disabled:opacity-60 shadow-sm mt-2"
              whileTap={{ scale: 0.98 }}
            >
              {loading ? "Creating..." : "Create Goal"}
            </motion.button>
          </form>
        </motion.div>
      </motion.div>
    </AnimatePresence>
  );
};

export default CreateGoalModal;
