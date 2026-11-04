import React, { useEffect, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { FaPlus, FaBullseye } from "react-icons/fa";
import { getGoals, createGoal, updateGoal, deleteGoal } from "../api/goalApi.js";
import { useAuth } from "../context/AuthContext.jsx";
import GoalsHero from "../components/goals/GoalsHero.jsx";
import GoalsOverview from "../components/goals/GoalsOverview.jsx";
import GoalCard from "../components/goals/GoalCard.jsx";
import GoalProgress from "../components/goals/GoalProgress.jsx";
import GoalForecast from "../components/goals/GoalForecast.jsx";
import GoalInsights from "../components/goals/GoalInsights.jsx";
import RecentGoals from "../components/goals/RecentGoals.jsx";
import CreateGoalModal from "../components/goals/CreateGoalModal.jsx";
import EditGoalModal from "../components/goals/EditGoalModal.jsx";

const Goals = () => {
  const { user } = useAuth();
  const [goals, setGoals] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [showModal, setShowModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [selectedGoal, setSelectedGoal] = useState(null);
  const [error, setError] = useState("");

  const currency = user?.currency || "INR";

  useEffect(() => {
    fetchGoals();
  }, []);

  const fetchGoals = async () => {
    try {
      const { data } = await getGoals();
      setGoals(data);
    } catch {
      setError("Failed to load goals.");
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = async (formData) => {
    setSubmitting(true);
    try {
      const { data } = await createGoal(formData);
      setGoals((prev) => [data, ...prev]);
      setShowModal(false);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to create goal.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleUpdate = async (id, formData) => {
    setSubmitting(true);
    try {
      const { data } = await updateGoal(id, formData);
      setGoals((prev) => prev.map((g) => (g._id === id ? data : g)));
      setShowEditModal(false);
      setSelectedGoal(null);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update goal.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this goal?")) return;
    try {
      await deleteGoal(id);
      setGoals((prev) => prev.filter((g) => g._id !== id));
    } catch {
      setError("Failed to delete goal.");
    }
  };

  const handleEdit = (goal) => {
    setSelectedGoal(goal);
    setShowEditModal(true);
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
      {/* Header */}
      <motion.div
        className="flex flex-col sm:flex-row sm:items-center justify-between gap-4"
        initial={{ opacity: 0, y: -12 }}
        animate={{ opacity: 1, y: 0 }}
      >
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Financial Goals</h1>
          <p className="text-gray-500 text-sm mt-0.5">Track and achieve your dreams.</p>
        </div>
        <motion.button
          onClick={() => setShowModal(true)}
          className="flex items-center gap-2 px-5 py-2.5 bg-emerald-600 text-white rounded-xl text-sm font-semibold hover:bg-emerald-700 transition-colors shadow-sm self-start sm:self-auto"
          whileTap={{ scale: 0.97 }}
        >
          <FaPlus className="text-xs" />
          Create Goal
        </motion.button>
      </motion.div>

      {error && (
        <div className="bg-red-50 border border-red-200 rounded-xl p-3 text-red-600 text-sm">
          {error}
        </div>
      )}

      {/* Hero stats */}
      <GoalsHero goals={goals} currency={currency} />

      {/* Overview + Recent */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <GoalsOverview goals={goals} currency={currency} />
        <div className="lg:col-span-2">
          <RecentGoals goals={goals} currency={currency} />
        </div>
      </div>

      {/* Progress */}
      <GoalProgress goals={goals} currency={currency} />

      {/* Goal cards */}
      <div>
        <h2 className="font-semibold text-gray-800 mb-4">My Goals</h2>
        {goals.length === 0 ? (
          <motion.div
            className="bg-white rounded-2xl shadow-sm border border-gray-100 p-16 text-center"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
          >
            <FaBullseye className="mx-auto text-5xl text-gray-200 mb-4" />
            <p className="text-gray-500 font-medium">No goals created yet.</p>
            <p className="text-gray-400 text-sm mt-1">
              Click "Create Goal" to start tracking your financial dreams.
            </p>
          </motion.div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
            <AnimatePresence>
              {goals.map((goal) => (
                <GoalCard
                  key={goal._id}
                  goal={goal}
                  onEdit={handleEdit}
                  onDelete={handleDelete}
                  currency={currency}
                />
              ))}
            </AnimatePresence>
          </div>
        )}
      </div>

      {/* Forecast + Insights */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <GoalForecast goals={goals} currency={currency} />
        <GoalInsights goals={goals} />
      </div>

      {/* Modals */}
      <CreateGoalModal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        onCreate={handleCreate}
        loading={submitting}
      />
      <EditGoalModal
        isOpen={showEditModal}
        onClose={() => { setShowEditModal(false); setSelectedGoal(null); }}
        goal={selectedGoal}
        onUpdate={handleUpdate}
        loading={submitting}
      />
    </div>
  );
};

export default Goals;
