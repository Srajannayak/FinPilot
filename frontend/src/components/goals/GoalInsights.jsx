import React from "react";
import { motion } from "framer-motion";
import { daysUntil } from "../../utils/dateHelpers.js";

const getInsights = (goals) => {
  if (goals.length === 0) {
    return [{ type: "info", text: "Create your first financial goal to get personalized insights." }];
  }

  const insights = [];

  goals.forEach((goal) => {
    const pct =
      goal.targetAmount > 0
        ? (goal.currentAmount / goal.targetAmount) * 100
        : 0;
    const days = daysUntil(goal.targetDate);
    const isComplete = goal.currentAmount >= goal.targetAmount;

    if (isComplete) {
      insights.push({
        type: "success",
        text: `🎉 "${goal.title}" is complete! Great work.`,
      });
    } else if (pct >= 75) {
      insights.push({
        type: "success",
        text: `"${goal.title}" is ${Math.round(pct)}% done — almost there!`,
      });
    } else if (pct >= 50) {
      insights.push({
        type: "info",
        text: `"${goal.title}" is halfway to its target. Keep it up!`,
      });
    } else if (days < 30 && !isComplete) {
      insights.push({
        type: "warning",
        text: `"${goal.title}" deadline is in ${days > 0 ? days : 0} days but only ${Math.round(pct)}% saved.`,
      });
    } else if (days < 0 && !isComplete) {
      insights.push({
        type: "danger",
        text: `"${goal.title}" deadline has passed. Consider updating the target date.`,
      });
    } else if (pct < 25) {
      insights.push({
        type: "info",
        text: `"${goal.title}" needs more consistent saving to stay on track.`,
      });
    }
  });

  return insights.length > 0
    ? insights
    : [{ type: "info", text: "Your goals are progressing well. Keep saving!" }];
};

const typeStyles = {
  success: "bg-emerald-50 border-emerald-200 text-emerald-700",
  info: "bg-blue-50 border-blue-200 text-blue-700",
  warning: "bg-amber-50 border-amber-200 text-amber-700",
  danger: "bg-red-50 border-red-200 text-red-700",
};

const GoalInsights = ({ goals }) => {
  const insights = getInsights(goals);

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }}
      animate={{ opacity: 1, y: 0 }}
    >
      <h2 className="font-semibold text-gray-800 mb-4">Insights</h2>
      <div className="space-y-2.5">
        {insights.map((insight, i) => (
          <motion.div
            key={i}
            className={`text-sm px-4 py-3 rounded-xl border ${typeStyles[insight.type] || typeStyles.info}`}
            initial={{ opacity: 0, x: -8 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: i * 0.06 }}
          >
            {insight.text}
          </motion.div>
        ))}
      </div>
    </motion.div>
  );
};

export default GoalInsights;
