import React from "react";
import { motion } from "framer-motion";
import formatCurrency from "../../utils/formatCurrency.js";
import { daysUntil } from "../../utils/dateHelpers.js";

const GoalForecast = ({ goals, currency }) => {
  const activeGoals = goals.filter((g) => g.currentAmount < g.targetAmount);

  if (activeGoals.length === 0) {
    return (
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
        initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
      >
        <h2 className="font-semibold text-gray-800 mb-2">Forecast</h2>
        <p className="text-sm text-gray-400 text-center py-6">
          {goals.length === 0
            ? "No goals yet — create one to see forecasts"
            : "All goals completed! 🎉"}
        </p>
      </motion.div>
    );
  }

  return (
    <motion.div
      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
      initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
    >
      <h2 className="font-semibold text-gray-800 mb-4">Forecast</h2>
      <div className="space-y-4">
        {activeGoals.map((goal) => {
          const remaining = goal.targetAmount - goal.currentAmount;
          const days = daysUntil(goal.targetDate);
          const dailyNeeded = days > 0 ? remaining / days : null;
          const monthlyNeeded = days > 0 ? (remaining / days) * 30 : null;

          return (
            <div key={goal._id} className="p-4 bg-gray-50 rounded-xl">
              <p className="font-medium text-gray-800 text-sm mb-2">{goal.title}</p>
              <div className="space-y-1.5 text-xs text-gray-500">
                <div className="flex justify-between">
                  <span>Remaining</span>
                  <span className="font-semibold text-gray-700">
                    {formatCurrency(remaining, currency)}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span>Days left</span>
                  <span className={`font-semibold ${days < 0 ? "text-red-500" : "text-gray-700"}`}>
                    {days < 0 ? `${Math.abs(days)} days overdue` : `${days} days`}
                  </span>
                </div>
                {dailyNeeded !== null && days > 0 && (
                  <>
                    <div className="flex justify-between">
                      <span>Save per day</span>
                      <span className="font-semibold text-emerald-600">
                        {formatCurrency(dailyNeeded, currency)}
                      </span>
                    </div>
                    <div className="flex justify-between">
                      <span>Save per month</span>
                      <span className="font-semibold text-emerald-600">
                        {formatCurrency(monthlyNeeded, currency)}
                      </span>
                    </div>
                  </>
                )}
                {days <= 0 && (
                  <p className="text-red-500 font-medium mt-1">
                    ⚠ Deadline has passed — consider updating your target date.
                  </p>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </motion.div>
  );
};

export default GoalForecast;
