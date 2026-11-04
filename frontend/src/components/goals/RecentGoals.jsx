import React from "react";
import { motion } from "framer-motion";
import { FaBullseye } from "react-icons/fa";
import formatCurrency from "../../utils/formatCurrency.js";
import { formatDate } from "../../utils/dateHelpers.js";

const RecentGoals = ({ goals, currency }) => {
  const recent = [...goals]
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    .slice(0, 4);

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
    >
      <h2 className="font-semibold text-gray-800 mb-4">Recently Added</h2>
      {recent.length === 0 ? (
        <p className="text-sm text-gray-400 text-center py-4">No goals yet</p>
      ) : (
        <div className="space-y-3">
          {recent.map((goal, i) => {
            const pct = goal.targetAmount > 0
              ? Math.min((goal.currentAmount / goal.targetAmount) * 100, 100)
              : 0;
            return (
              <motion.div
                key={goal._id}
                className="flex items-center gap-3"
                initial={{ opacity: 0, x: -8 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: i * 0.06 }}
              >
                <div className="w-8 h-8 rounded-xl bg-emerald-50 flex items-center justify-center flex-shrink-0">
                  <FaBullseye className="text-emerald-600 text-xs" />
                </div>
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium text-gray-800 truncate">{goal.title}</p>
                  <p className="text-xs text-gray-400">
                    {formatCurrency(goal.currentAmount, currency)} / {formatCurrency(goal.targetAmount, currency)}
                  </p>
                </div>
                <span className="text-xs font-semibold text-emerald-600 flex-shrink-0">
                  {Math.round(pct)}%
                </span>
              </motion.div>
            );
          })}
        </div>
      )}
    </motion.div>
  );
};

export default RecentGoals;
