import React from "react";
import { NavLink } from "react-router-dom";
import {
  FaHome,
  FaExchangeAlt,
  FaPlus,
  FaChartPie,
  FaCommentDots,
} from "react-icons/fa";

const BottomNav = ({ onAddClick }) => {
  const linkClass = ({ isActive }) =>
    `flex flex-col items-center justify-center gap-1 py-2 px-3 rounded-xl text-[11px] font-medium transition-colors ${
      isActive ? "text-fs-primary font-semibold" : "text-fs-muted hover:text-fs-ink"
    }`;

  return (
    <nav
      aria-label="Mobile navigation"
      className="md:hidden fixed bottom-0 left-0 right-0 z-40 bg-white border-t border-fs-border px-2 pb-[env(safe-area-inset-bottom)]"
    >
      <div className="grid grid-cols-5 items-center max-w-lg mx-auto h-16">
        <NavLink to="/dashboard" className={linkClass}>
          <FaHome className="text-lg" />
          <span>Home</span>
        </NavLink>

        <NavLink to="/transactions" className={linkClass}>
          <FaExchangeAlt className="text-lg" />
          <span>Activity</span>
        </NavLink>

        <div className="flex items-center justify-center">
          <button
            type="button"
            onClick={onAddClick}
            aria-label="Add transaction"
            className="-mt-5 w-13 h-13 p-3.5 rounded-full bg-fs-primary hover:bg-fs-dark text-white shadow-md shadow-emerald-200 transition-colors flex items-center justify-center border-4 border-white"
          >
            <FaPlus className="text-lg" />
          </button>
        </div>

        <NavLink to="/analytics" className={linkClass}>
          <FaChartPie className="text-lg" />
          <span>Insights</span>
        </NavLink>

        <NavLink to="/fin" className={linkClass}>
          <FaCommentDots className="text-lg" />
          <span>Fin</span>
        </NavLink>
      </div>
    </nav>
  );
};

export default BottomNav;
