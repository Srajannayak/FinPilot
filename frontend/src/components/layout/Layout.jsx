import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import Sidebar from "./Sidebar.jsx";
import BottomNav from "./BottomNav.jsx";
import QuickAddModal from "../transactions/QuickAddModal.jsx";

const Layout = ({ children }) => {
  const [quickAddOpen, setQuickAddOpen] = useState(false);
  const navigate = useNavigate();

  const handleTransactionCreated = () => {
    setQuickAddOpen(false);
    // Notify active pages to refresh their data cleanly
    window.dispatchEvent(new CustomEvent("finsage:data-updated"));
    if (window.location.pathname === "/dashboard" || window.location.pathname === "/transactions") {
      return;
    }
    navigate("/transactions");
  };

  return (
    <div className="flex min-h-screen bg-fs-surface text-fs-ink">
      <Sidebar />
      <div className="flex-1 min-w-0 flex flex-col">
        <main className="flex-1 min-w-0 overflow-x-hidden pb-20 md:pb-6">
          {children}
        </main>
        <footer className="hidden md:block px-6 py-3 border-t border-fs-border bg-white text-center text-xs text-fs-muted">
          © {new Date().getFullYear()} FinSage – AI-Powered Autonomous Expense Tracker
        </footer>
      </div>
      <BottomNav onAddClick={() => setQuickAddOpen(true)} />
      {quickAddOpen && (
        <QuickAddModal
          onClose={() => setQuickAddOpen(false)}
          onSaved={handleTransactionCreated}
        />
      )}
    </div>
  );
};

export default Layout;
