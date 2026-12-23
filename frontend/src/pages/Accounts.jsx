import React, { useEffect, useState, useCallback } from "react";
import { FaPlus, FaUniversity, FaArchive, FaTrash, FaTimes, FaInfoCircle } from "react-icons/fa";
import { fetchAccounts, createAccount, updateAccount, deleteAccount } from "../api/finsageApi.js";

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(val) || 0);

const Accounts = () => {
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [form, setForm] = useState({
    name: "",
    type: "bank",
    openingBalance: "",
    currentBalance: "",
    note: "",
  });

  const load = useCallback(async () => {
    try {
      const data = await fetchAccounts(false);
      setAccounts(data);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const totalBalance = accounts.reduce((s, a) => s + (a.currentBalance || 0), 0);

  const handleSave = async (e) => {
    e.preventDefault();
    await createAccount({
      ...form,
      openingBalance: Number(form.openingBalance) || 0,
      currentBalance: form.currentBalance !== "" ? Number(form.currentBalance) : Number(form.openingBalance) || 0,
    });
    setShowAdd(false);
    setForm({ name: "", type: "bank", openingBalance: "", currentBalance: "", note: "" });
    load();
  };

  const handleArchive = async (id) => {
    await updateAccount(id, { status: "archived" });
    load();
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this account?")) return;
    await deleteAccount(id);
    load();
  };

  return (
    <div className="p-4 sm:p-6 max-w-4xl mx-auto space-y-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink">Accounts</h1>
          <p className="text-xs sm:text-sm text-fs-muted">
            Bank, Cash, UPI & Wallet balances
          </p>
        </div>
        <button
          onClick={() => setShowAdd(true)}
          className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-fs-primary hover:bg-fs-dark text-white text-sm font-semibold"
        >
          <FaPlus className="text-xs" />
          Add Account
        </button>
      </div>

      <div className="fs-card p-5 bg-fs-mint border-emerald-200">
        <p className="text-xs font-medium text-fs-dark">Combined Active Balance</p>
        <p className="text-2xl sm:text-3xl font-extrabold text-fs-ink mt-1">
          {formatINR(totalBalance)}
        </p>
      </div>

      <div className="flex items-start gap-2.5 p-3.5 rounded-2xl bg-white border border-fs-border text-xs text-fs-muted">
        <FaInfoCircle className="text-fs-primary mt-0.5 flex-shrink-0" />
        <p>
          Balances are manually entered or estimated from recorded transactions. FinSage never asks for or stores bank login credentials, PINs, or OTPs.
        </p>
      </div>

      {loading ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">Loading...</div>
      ) : accounts.length === 0 ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">
          No accounts added yet. Add your bank, cash, or UPI wallet to track balances cleanly.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          {accounts.map((acc) => (
            <div key={acc._id} className="fs-card p-4 flex flex-col justify-between gap-3">
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-xl bg-fs-mint text-fs-dark flex items-center justify-center">
                    <FaUniversity />
                  </div>
                  <div>
                    <h3 className="text-sm font-bold text-fs-ink">{acc.name}</h3>
                    <span className="fs-pill bg-fs-surface text-fs-muted border border-fs-border uppercase mt-0.5">
                      {acc.type}
                    </span>
                  </div>
                </div>
                <div className="text-right">
                  <p className="text-base font-bold text-fs-ink">{formatINR(acc.currentBalance)}</p>
                  <p className="text-[11px] text-fs-muted">Opening: {formatINR(acc.openingBalance)}</p>
                </div>
              </div>
              <div className="flex items-center justify-end gap-2 pt-2 border-t border-fs-border">
                <button
                  onClick={() => handleArchive(acc._id)}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs text-fs-muted hover:bg-fs-surface"
                >
                  <FaArchive className="text-[10px]" />
                  Archive
                </button>
                <button
                  onClick={() => handleDelete(acc._id)}
                  className="p-1.5 rounded-lg text-fs-muted hover:text-fs-expense hover:bg-red-50"
                  aria-label="Delete account"
                >
                  <FaTrash className="text-xs" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {showAdd && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="bg-white w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl border border-fs-border p-5">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-fs-ink">Add Account</h2>
              <button onClick={() => setShowAdd(false)} className="p-2 text-fs-muted">
                <FaTimes />
              </button>
            </div>
            <form onSubmit={handleSave} className="space-y-3">
              <input
                required
                placeholder="Account name (e.g., HDFC Savings)"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
              />
              <select
                value={form.type}
                onChange={(e) => setForm({ ...form, type: e.target.value })}
                className="w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm bg-white"
              >
                <option value="bank">Bank Account</option>
                <option value="upi">UPI</option>
                <option value="cash">Cash</option>
                <option value="wallet">Wallet</option>
                <option value="other">Other</option>
              </select>
              <div className="grid grid-cols-2 gap-3">
                <input
                  type="number"
                  step="0.01"
                  placeholder="Opening balance (₹)"
                  value={form.openingBalance}
                  onChange={(e) => setForm({ ...form, openingBalance: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                />
                <input
                  type="number"
                  step="0.01"
                  placeholder="Current balance (₹)"
                  value={form.currentBalance}
                  onChange={(e) => setForm({ ...form, currentBalance: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                />
              </div>
              <input
                placeholder="Note (optional)"
                value={form.note}
                onChange={(e) => setForm({ ...form, note: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
              />
              <button
                type="submit"
                className="w-full py-3 rounded-xl bg-fs-primary hover:bg-fs-dark text-white font-semibold text-sm"
              >
                Save Account
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default Accounts;
