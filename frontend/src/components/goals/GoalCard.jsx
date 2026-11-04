import React from "react";
import { motion } from "framer-motion";
import { FaEdit, FaTrash, FaBullseye } from "react-icons/fa";
import formatCurrency from "../../utils/formatCurrency.js";
import { formatDate } from "../../utils/dateHelpers.js";

const GoalCard = ({ goal, onEdit, onDelete, currency }) => {
  const pct = goal.targetAmount > 0
    ? Math.min((goal.currentAmount / goal.targetAmount) * 100, 100)
    : 0;
  const isComplete = goal.currentAmount >= goal.targetAmount;

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
      layout
    >
      <div className="flex items-start justify-between mb-3">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-emerald-50 flex items-center justify-center">
            <FaBullseye className="text-emerald-600 text-sm" />
          </div>
          <div>
            <h3 className="font-semibold text-gray-900 text-sm">{goal.title}</h3>
            <span className="text-xs text-gray-400">{goal.category}</span>
          </div>
        </div>
        <div className="flex gap-1">
          <button
            onClick={() => onEdit(goal)}
            className="p-2 text-gray-400 hover:text-emerald-600 hover:bg-emerald-50 rounded-lg transition-colors"
          >
            <FaEdit className="text-xs" />
          </button>
          <button
            onClick={() => onDelete(goal._id)}
            className="p-2 text-gray-400 hover:text-red-500 hover:bg-red-50 rounded-lg transition-colors"
          >
            <FaTrash className="text-xs" />
          </button>
        </div>
      </div>

      {/* Progress bar */}
      <div className="mb-3">
        <div className="flex justify-between text-sm mb-1.5">
          <span className="text-gray-500">Progress</span>
          <span className="font-semibold text-gray-700">{Math.round(pct)}%</span>
        </div>
        <div className="h-2.5 bg-gray-100 rounded-full overflow-hidden">
          <motion.div
            className={`h-full rounded-full ${isComplete ? "bg-emerald-400" : "bg-emerald-500"}`}
            initial={{ width: 0 }}
            animate={{ width: `${pct}%` }}
            transition={{ duration: 0.7 }}
          />
        </div>
      </div>

      {/* Amounts */}
      <div className="flex justify-between items-center mb-2">
        <div>
          <p className="text-xs text-gray-400">Saved</p>
          <p className="text-sm font-bold text-emerald-600">
            {formatCurrency(goal.currentAmount, currency)}
          </p>
        </div>
        <div className="text-right">
          <p className="text-xs text-gray-400">Target</p>
          <p className="text-sm font-bold text-gray-700">
            {formatCurrency(goal.targetAmount, currency)}
          </p>
        </div>
      </div>

      <div className="flex items-center justify-between">
        <span className="text-xs text-gray-400">
          By {formatDate(goal.targetDate)}
        </span>
        {isComplete && (
          <span className="text-xs bg-emerald-50 text-emerald-600 font-semibold px-2.5 py-1 rounded-full">
            ✓ Completed
          </span>
        )}
      </div>
    </motion.div>
  );
};

export default GoalCard;
