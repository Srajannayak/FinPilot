import React from "react";
import { motion } from "framer-motion";
import formatCurrency from "../../utils/formatCurrency.js";

const GoalProgress = ({ goals, currency }) => {
  if (goals.length === 0) {
    return (
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
        initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
      >
        <h2 className="font-semibold text-gray-800 mb-3">Goal Progress</h2>
        <p className="text-sm text-gray-400 text-center py-6">No goals to display</p>
      </motion.div>
    );
  }

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
    >
      <h2 className="font-semibold text-gray-800 mb-4">Goal Progress</h2>
      <div className="space-y-4">
        {goals.map((goal, i) => {
          const pct = goal.targetAmount > 0
            ? Math.min((goal.currentAmount / goal.targetAmount) * 100, 100)
            : 0;
          return (
            <div key={goal._id}>
              <div className="flex justify-between text-sm mb-1.5">
                <span className="font-medium text-gray-700 truncate mr-2">{goal.title}</span>
                <span className="text-gray-400 flex-shrink-0">
                  {formatCurrency(goal.currentAmount, currency)} / {formatCurrency(goal.targetAmount, currency)}
                </span>
              </div>
              <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                <motion.div
                  className="h-full rounded-full bg-emerald-500"
                  initial={{ width: 0 }}
                  animate={{ width: `${pct}%` }}
                  transition={{ duration: 0.6, delay: i * 0.05 }}
                />
              </div>
              <p className="text-xs text-gray-400 mt-0.5 text-right">{Math.round(pct)}%</p>
            </div>
          );
        })}
      </div>
    </motion.div>
  );
};

export default GoalProgress;
