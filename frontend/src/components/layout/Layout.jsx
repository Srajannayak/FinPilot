import React from "react";
import Sidebar from "./Sidebar.jsx";

const Layout = ({ children }) => {
  return (
    <div className="flex min-h-screen bg-gray-50">
      <Sidebar />
      <div className="flex-1 min-w-0 flex flex-col">
        <main className="flex-1 min-w-0 overflow-x-hidden">{children}</main>
        <footer className="px-6 py-4 border-t border-gray-100 text-center text-xs text-gray-400">
          © {new Date().getFullYear()} FinSage – AI-Powered Autonomous Expense Tracker
        </footer>
      </div>
    </div>
  );
};

export default Layout;
