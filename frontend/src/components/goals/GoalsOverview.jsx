import React from "react";
import { motion } from "framer-motion";
import formatCurrency from "../../utils/formatCurrency.js";

const GoalsOverview = ({ goals, currency }) => {
  const totalGoals = goals.length;
  const completedGoals = goals.filter(
    (g) => g.currentAmount >= g.targetAmount
  ).length;
  const activeGoals = totalGoals - completedGoals;
  const totalSaved = goals.reduce((s, g) => s + g.currentAmount, 0);
  const totalTarget = goals.reduce((s, g) => s + g.targetAmount, 0);

  const rows = [
    { label: "Total Goals", value: totalGoals },
    { label: "Active Goals", value: activeGoals },
    { label: "Completed Goals", value: completedGoals },
    { label: "Total Saved", value: formatCurrency(totalSaved, currency) },
    { label: "Total Target", value: formatCurrency(totalTarget, currency) },
  ];

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
    >
      <h2 className="font-semibold text-gray-800 mb-4">Overview</h2>
      <div className="space-y-3">
        {rows.map(({ label, value }) => (
          <div key={label} className="flex items-center justify-between py-2 border-b border-gray-50 last:border-0">
            <span className="text-sm text-gray-500">{label}</span>
            <span className="text-sm font-semibold text-gray-900">{value}</span>
          </div>
        ))}
      </div>
    </motion.div>
  );
};

export default GoalsOverview;
