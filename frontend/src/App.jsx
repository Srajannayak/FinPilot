import React from "react";
import { BrowserRouter as Router, Routes, Route, Navigate } from "react-router-dom";
import { AuthProvider } from "./context/AuthContext.jsx";
import PrivateRoute from "./components/layout/PrivateRoute.jsx";
import Layout from "./components/layout/Layout.jsx";

import Login from "./pages/Login.jsx";
import Register from "./pages/Register.jsx";
import Dashboard from "./pages/Dashboard.jsx";
import Transactions from "./pages/Transactions.jsx";
import Analytics from "./pages/Analytics.jsx";
import Budget from "./pages/Budget.jsx";
import Goals from "./pages/Goals.jsx";
import Profile from "./pages/Profile.jsx";
import MoneyOutThere from "./pages/MoneyOutThere.jsx";
import Accounts from "./pages/Accounts.jsx";
import ScheduledPayments from "./pages/ScheduledPayments.jsx";
import FinCoach from "./pages/FinCoach.jsx";

const Protected = ({ children }) => (
  <PrivateRoute>
    <Layout>{children}</Layout>
  </PrivateRoute>
);

const App = () => {
  return (
    <AuthProvider>
      <Router>
        <Routes>
          {/* Public routes */}
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />

          {/* Protected FinSage routes */}
          <Route path="/dashboard" element={<Protected><Dashboard /></Protected>} />
          <Route path="/transactions" element={<Protected><Transactions /></Protected>} />
          <Route path="/analytics" element={<Protected><Analytics /></Protected>} />
          <Route path="/fin" element={<Protected><FinCoach /></Protected>} />
          <Route path="/money-out-there" element={<Protected><MoneyOutThere /></Protected>} />
          <Route path="/accounts" element={<Protected><Accounts /></Protected>} />
          <Route path="/scheduled" element={<Protected><ScheduledPayments kind="scheduled" /></Protected>} />
          <Route path="/subscriptions" element={<Protected><ScheduledPayments kind="subscription" /></Protected>} />
          <Route path="/budget" element={<Protected><Budget /></Protected>} />
          <Route path="/goals" element={<Protected><Goals /></Protected>} />
          <Route path="/profile" element={<Protected><Profile /></Protected>} />

          {/* Default redirects */}
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </Router>
    </AuthProvider>
  );
};

export default App;
