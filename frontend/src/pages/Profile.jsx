import React, { useState } from "react";
import { motion } from "framer-motion";
import { FaUser, FaEnvelope, FaEdit, FaSave, FaTimes, FaSignOutAlt } from "react-icons/fa";
import { useAuth } from "../context/AuthContext.jsx";
import { useNavigate } from "react-router-dom";
import api from "../api/axios.js";

const Profile = () => {
  const { user, logout, updateUser } = useAuth();
  const navigate = useNavigate();

  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({
    name: user?.name || "",
    email: user?.email || "",
    currency: user?.currency || "INR",
  });
  const [saving, setSaving] = useState(false);
  const [success, setSuccess] = useState("");
  const [error, setError] = useState("");

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
    setError("");
    setSuccess("");
  };

  const handleSave = async () => {
    setSaving(true);
    setError("");
    try {
      const { data } = await api.put("/auth/profile", form);
      if (data.token) {
        localStorage.setItem("token", data.token);
      }
      updateUser({
        _id: data._id,
        name: data.name,
        email: data.email,
        currency: data.currency,
      });
      setSuccess("Profile updated successfully!");
      setEditing(false);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update profile.");
    } finally {
      setSaving(false);
    }
  };

  const handleCancel = () => {
    setForm({
      name: user?.name || "",
      email: user?.email || "",
      currency: user?.currency || "INR",
    });
    setEditing(false);
    setError("");
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <div className="p-6 md:p-8 max-w-2xl mx-auto">
      <motion.div
        initial={{ opacity: 0, y: -12 }}
        animate={{ opacity: 1, y: 0 }}
        className="mb-6"
      >
        <h1 className="text-2xl font-bold text-gray-900">Profile</h1>
        <p className="text-gray-500 text-sm mt-0.5">Manage your account details</p>
      </motion.div>

      {/* Avatar + name block */}
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 mb-5"
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
      >
        <div className="flex items-center gap-4 mb-6">
          <div className="w-16 h-16 rounded-2xl bg-emerald-100 flex items-center justify-center text-emerald-600 text-2xl font-bold">
            {user?.name?.charAt(0).toUpperCase()}
          </div>
          <div>
            <h2 className="text-lg font-bold text-gray-900">{user?.name}</h2>
            <p className="text-gray-500 text-sm">{user?.email}</p>
          </div>
        </div>

        {success && (
          <div className="mb-4 p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-emerald-600 text-sm">
            {success}
          </div>
        )}
        {error && (
          <div className="mb-4 p-3 bg-red-50 border border-red-200 rounded-xl text-red-600 text-sm">
            {error}
          </div>
        )}

        {/* Fields */}
        <div className="space-y-4">
          {/* Name */}
          <div>
            <label className="text-sm font-medium text-gray-700 flex items-center gap-1.5 mb-1.5">
              <FaUser className="text-gray-400 text-xs" />
              Full Name
            </label>
            {editing ? (
              <input
                name="name"
                value={form.name}
                onChange={handleChange}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            ) : (
              <p className="px-4 py-2.5 bg-gray-50 rounded-xl text-sm text-gray-800">
                {user?.name}
              </p>
            )}
          </div>

          {/* Email */}
          <div>
            <label className="text-sm font-medium text-gray-700 flex items-center gap-1.5 mb-1.5">
              <FaEnvelope className="text-gray-400 text-xs" />
              Email Address
            </label>
            {editing ? (
              <input
                name="email"
                type="email"
                value={form.email}
                onChange={handleChange}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400"
              />
            ) : (
              <p className="px-4 py-2.5 bg-gray-50 rounded-xl text-sm text-gray-800">
                {user?.email}
              </p>
            )}
          </div>

          {/* Currency */}
          <div>
            <label className="text-sm font-medium text-gray-700 block mb-1.5">
              Currency
            </label>
            {editing ? (
              <select
                name="currency"
                value={form.currency}
                onChange={handleChange}
                className="w-full px-4 py-2.5 border border-gray-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-emerald-400 bg-white"
              >
                <option value="INR">INR – Indian Rupee</option>
                <option value="USD">USD – US Dollar</option>
                <option value="EUR">EUR – Euro</option>
                <option value="GBP">GBP – British Pound</option>
                <option value="JPY">JPY – Japanese Yen</option>
              </select>
            ) : (
              <p className="px-4 py-2.5 bg-gray-50 rounded-xl text-sm text-gray-800">
                {user?.currency || "INR"}
              </p>
            )}
          </div>
        </div>

        {/* Action buttons */}
        <div className="flex gap-3 mt-6">
          {editing ? (
            <>
              <motion.button
                onClick={handleSave}
                disabled={saving}
                className="flex items-center gap-2 px-5 py-2.5 bg-emerald-600 text-white rounded-xl text-sm font-semibold hover:bg-emerald-700 transition-colors disabled:opacity-60"
                whileTap={{ scale: 0.97 }}
              >
                <FaSave className="text-xs" />
                {saving ? "Saving..." : "Save Changes"}
              </motion.button>
              <motion.button
                onClick={handleCancel}
                className="flex items-center gap-2 px-5 py-2.5 bg-gray-100 text-gray-700 rounded-xl text-sm font-semibold hover:bg-gray-200 transition-colors"
                whileTap={{ scale: 0.97 }}
              >
                <FaTimes className="text-xs" />
                Cancel
              </motion.button>
            </>
          ) : (
            <motion.button
              onClick={() => setEditing(true)}
              className="flex items-center gap-2 px-5 py-2.5 bg-gray-100 text-gray-700 rounded-xl text-sm font-semibold hover:bg-gray-200 transition-colors"
              whileTap={{ scale: 0.97 }}
            >
              <FaEdit className="text-xs" />
              Edit Profile
            </motion.button>
          )}
        </div>
      </motion.div>

      {/* Android Companion */}
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.15 }}
      >
        <div className="flex items-start gap-3 mb-3">
          <span className="text-2xl">📱</span>
          <div>
            <h3 className="font-semibold text-gray-800">Android Companion App</h3>
            <p className="text-sm text-gray-400 mt-0.5">Automatic SMS transaction detection</p>
          </div>
        </div>
        <div className="space-y-2 text-sm text-gray-600">
          <p>
            The FinPilot Android app can detect eligible bank and UPI transaction SMS messages
            and automatically add them to your transaction history.
          </p>
          <ul className="list-disc list-inside space-y-1 text-gray-500 text-xs mt-2">
            <li>Only financial SMS are processed — OTPs and promotions are ignored</li>
            <li>Raw SMS content is never uploaded to the server</li>
            <li>All detection happens locally on your device</li>
            <li>You control whether to confirm each transaction or auto-add</li>
          </ul>
        </div>
        <div className="mt-4 p-3 bg-emerald-50 rounded-xl border border-emerald-100">
          <p className="text-xs text-emerald-700 font-medium">
            📂 Android project: <code className="bg-emerald-100 px-1 rounded">finpilot-android/</code> in your repository
          </p>
          <p className="text-xs text-emerald-600 mt-1">
            Open in Android Studio → Build → Run on emulator or physical device
          </p>
        </div>
      </motion.div>

      {/* Logout */}
      <motion.div
        className="bg-white rounded-2xl shadow-sm border border-gray-100 p-5"
        initial={{ opacity: 0, y: 16 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.2 }}
      >
        <h3 className="font-semibold text-gray-800 mb-1">Sign Out</h3>
        <p className="text-sm text-gray-400 mb-4">
          You will be redirected to the login page.
        </p>
        <motion.button
          onClick={handleLogout}
          className="flex items-center gap-2 px-5 py-2.5 bg-red-50 text-red-600 border border-red-100 rounded-xl text-sm font-semibold hover:bg-red-100 transition-colors"
          whileTap={{ scale: 0.97 }}
        >
          <FaSignOutAlt className="text-xs" />
          Logout
        </motion.button>
      </motion.div>
    </div>
  );
};

export default Profile;
