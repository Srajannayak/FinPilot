import React from "react";
import { NavLink, useNavigate } from "react-router-dom";
import {
  FaHome,
  FaExchangeAlt,
  FaChartPie,
  FaCommentDots,
  FaBullseye,
  FaHandHoldingUsd,
  FaUniversity,
  FaCalendarAlt,
  FaSyncAlt,
  FaWallet,
  FaCog,
  FaSignOutAlt,
} from "react-icons/fa";
import { useAuth } from "../../context/AuthContext.jsx";

const primaryNav = [
  { label: "Home", path: "/dashboard", icon: FaHome },
  { label: "Activity", path: "/transactions", icon: FaExchangeAlt },
  { label: "Insights", path: "/analytics", icon: FaChartPie },
  { label: "Fin Coach", path: "/fin", icon: FaCommentDots },
];

const financeNav = [
  { label: "Savings Plans", path: "/goals", icon: FaBullseye },
  { label: "Money Out There", path: "/money-out-there", icon: FaHandHoldingUsd },
  { label: "Accounts", path: "/accounts", icon: FaUniversity },
  { label: "Scheduled", path: "/scheduled", icon: FaCalendarAlt },
  { label: "Subscriptions", path: "/subscriptions", icon: FaSyncAlt },
  { label: "Budget", path: "/budget", icon: FaWallet },
  { label: "Settings", path: "/profile", icon: FaCog },
];

const Sidebar = () => {
  const { logout, user } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const renderItem = ({ label, path, icon: Icon }) => (
    <NavLink
      key={path}
      to={path}
      className={({ isActive }) =>
        `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors ${
          isActive
            ? "bg-fs-mint text-fs-dark font-semibold"
            : "text-fs-muted hover:bg-fs-surface hover:text-fs-ink"
        }`
      }
    >
      <Icon className="text-sm flex-shrink-0" />
      <span>{label}</span>
    </NavLink>
  );

  return (
    <aside className="hidden md:flex flex-col w-64 flex-shrink-0 bg-white border-r border-fs-border h-screen sticky top-0">
      {/* Brand */}
      <div className="px-5 py-5 border-b border-fs-border">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-fs-primary flex items-center justify-center font-extrabold text-white text-sm tracking-tight">
            FS
          </div>
          <div>
            <h1 className="text-fs-ink font-bold text-lg leading-tight">FinSage</h1>
            <p className="text-fs-muted text-[11px] leading-tight">AI Expense Tracker</p>
          </div>
        </div>
      </div>

      {/* Nav */}
      <nav className="flex-1 px-3 py-4 overflow-y-auto space-y-5">
        <div className="space-y-1">
          <p className="px-3 text-[10px] font-semibold uppercase tracking-wider text-fs-muted mb-1">
            Overview
          </p>
          {primaryNav.map(renderItem)}
        </div>
        <div className="space-y-1">
          <p className="px-3 text-[10px] font-semibold uppercase tracking-wider text-fs-muted mb-1">
            Money Management
          </p>
          {financeNav.map(renderItem)}
        </div>
      </nav>

      {/* User + Logout */}
      <div className="px-3 py-4 border-t border-fs-border">
        {user && (
          <div className="flex items-center gap-2.5 px-2 mb-3">
            <div className="w-8 h-8 rounded-full bg-fs-mint text-fs-dark flex items-center justify-center font-bold text-xs flex-shrink-0">
              {user.name?.charAt(0).toUpperCase()}
            </div>
            <div className="min-w-0">
              <p className="text-fs-ink text-sm font-semibold truncate">{user.name}</p>
              <p className="text-fs-muted text-xs truncate">{user.email}</p>
            </div>
          </div>
        )}
        <button
          onClick={handleLogout}
          className="flex items-center gap-2 w-full px-3.5 py-2 rounded-xl text-fs-muted hover:bg-red-50 hover:text-fs-expense text-sm font-medium transition-colors"
        >
          <FaSignOutAlt className="text-xs" />
          Sign Out
        </button>
      </div>
    </aside>
  );
};

export default Sidebar;
