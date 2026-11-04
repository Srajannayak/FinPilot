import React from "react";
import { motion } from "framer-motion";
import { FaBullseye, FaArrowUp, FaCheck, FaPiggyBank } from "react-icons/fa";
import formatCurrency from "../../utils/formatCurrency.js";

const GoalsHero = ({ goals, currency }) => {
  const totalGoals = goals.length;
  const totalTarget = goals.reduce((s, g) => s + g.targetAmount, 0);
  const totalSaved = goals.reduce((s, g) => s + g.currentAmount, 0);
  const overallProgress = totalTarget > 0 ? Math.min((totalSaved / totalTarget) * 100, 100) : 0;

  const stats = [
    {
      label: "Total Goals",
      value: totalGoals,
      icon: FaBullseye,
      color: "text-emerald-600",
      bg: "bg-emerald-50",
      isNumber: true,
    },
    {
      label: "Total Target",
      value: formatCurrency(totalTarget, currency),
      icon: FaArrowUp,
      color: "text-blue-600",
      bg: "bg-blue-50",
    },
    {
      label: "Total Saved",
      value: formatCurrency(totalSaved, currency),
      icon: FaPiggyBank,
      color: "text-amber-500",
      bg: "bg-amber-50",
    },
    {
      label: "Overall Progress",
      value: `${Math.round(overallProgress)}%`,
      icon: FaCheck,
      color: "text-purple-600",
      bg: "bg-purple-50",
      isNumber: true,
    },
  ];

  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
      {stats.map((stat, i) => (
        <motion.div
          key={stat.label}
          className="bg-white rounded-2xl p-5 shadow-sm border border-gray-100"
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: i * 0.05 }}
        >
          <div className="flex items-center justify-between mb-3">
            <p className="text-sm text-gray-500">{stat.label}</p>
            <div className={`w-8 h-8 rounded-xl ${stat.bg} flex items-center justify-center`}>
              <stat.icon className={`text-xs ${stat.color}`} />
            </div>
          </div>
          <p className="text-xl font-bold text-gray-900">{stat.value}</p>
        </motion.div>
      ))}
    </div>
  );
};

export default GoalsHero;
