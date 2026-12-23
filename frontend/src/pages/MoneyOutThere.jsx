import React, { useEffect, useState, useCallback } from "react";
import { FaPlus, FaTrash, FaCheckCircle, FaTimes, FaMoneyBillWave } from "react-icons/fa";
import { fetchDebts, createDebt, repayDebt, deleteDebt } from "../api/finsageApi.js";

const formatINR = (val) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(val) || 0);

const MoneyOutThere = () => {
  const [tab, setTab] = useState("lent");
  const [entries, setEntries] = useState([]);
  const [summary, setSummary] = useState({ owedToMe: 0, iOwe: 0 });
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [repayTarget, setRepayTarget] = useState(null);
  const [repayAmount, setRepayAmount] = useState("");
  const [repayNote, setRepayNote] = useState("");
  const [error, setError] = useState("");

  const [form, setForm] = useState({
    personName: "",
    amount: "",
    direction: "lent",
    date: new Date().toISOString().slice(0, 10),
    dueDate: "",
    reason: "",
    notes: "",
  });

  const load = useCallback(async () => {
    try {
      const res = await fetchDebts();
      setEntries(res.entries || []);
      setSummary(res.summary || { owedToMe: 0, iOwe: 0 });
    } catch {
      setError("Could not load entries.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = entries.filter((e) => e.direction === tab);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError("");
    try {
      await createDebt({ ...form, amount: Number(form.amount) });
      setShowAdd(false);
      setForm({
        personName: "",
        amount: "",
        direction: tab,
        date: new Date().toISOString().slice(0, 10),
        dueDate: "",
        reason: "",
        notes: "",
      });
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to add entry.");
    }
  };

  const handleRepay = async (markSettled = false) => {
    if (!repayTarget) return;
    setError("");
    try {
      await repayDebt(repayTarget._id, {
        amount: markSettled ? repayTarget.remainingAmount : Number(repayAmount),
        note: repayNote,
        markSettled,
      });
      setRepayTarget(null);
      setRepayAmount("");
      setRepayNote("");
      load();
    } catch (err) {
      setError(err.response?.data?.message || "Repayment failed.");
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this entry?")) return;
    try {
      await deleteDebt(id);
      load();
    } catch {
      setError("Delete failed.");
    }
  };

  return (
    <div className="p-4 sm:p-6 max-w-4xl mx-auto space-y-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-fs-ink">Money Out There</h1>
          <p className="text-xs sm:text-sm text-fs-muted">
            Track money lent & borrowed separately from regular expenses
          </p>
        </div>
        <button
          onClick={() => {
            setForm((f) => ({ ...f, direction: tab }));
            setShowAdd(true);
          }}
          className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-fs-primary hover:bg-fs-dark text-white text-sm font-semibold"
        >
          <FaPlus className="text-xs" />
          Add Entry
        </button>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-2 gap-3">
        <div className="fs-card p-4 bg-fs-mint border-emerald-200">
          <p className="text-xs font-medium text-fs-dark">Owed to Me</p>
          <p className="text-xl sm:text-2xl font-extrabold text-fs-income mt-1">
            {formatINR(summary.owedToMe)}
          </p>
        </div>
        <div className="fs-card p-4">
          <p className="text-xs font-medium text-fs-muted">I Owe</p>
          <p className="text-xl sm:text-2xl font-extrabold text-fs-expense mt-1">
            {formatINR(summary.iOwe)}
          </p>
        </div>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
          {error}
        </div>
      )}

      {/* Tabs */}
      <div className="grid grid-cols-2 gap-2 p-1 bg-white rounded-2xl border border-fs-border">
        {[
          { key: "lent", label: "Owed to Me" },
          { key: "borrowed", label: "I Owe" },
        ].map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key)}
            className={`py-2.5 rounded-xl text-sm font-semibold transition-colors ${
              tab === t.key ? "bg-fs-primary text-white" : "text-fs-muted hover:text-fs-ink"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Entries */}
      {loading ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">Loading...</div>
      ) : filtered.length === 0 ? (
        <div className="fs-card p-8 text-center text-sm text-fs-muted">
          No {tab === "lent" ? "lent" : "borrowed"} entries yet.
        </div>
      ) : (
        <div className="space-y-3">
          {filtered.map((entry) => {
            const pct = Math.min(100, Math.round((entry.repaidAmount / entry.amount) * 100));
            return (
              <div key={entry._id} className="fs-card p-4 space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="text-sm font-bold text-fs-ink">{entry.personName}</h3>
                      <span
                        className={`fs-pill ${
                          entry.status === "settled"
                            ? "bg-fs-mint text-fs-dark"
                            : entry.status === "partial"
                            ? "bg-fs-warning text-amber-900"
                            : "bg-slate-100 text-fs-muted"
                        }`}
                      >
                        {entry.status}
                      </span>
                    </div>
                    {entry.reason && <p className="text-xs text-fs-muted mt-0.5">{entry.reason}</p>}
                    <p className="text-[11px] text-fs-muted mt-0.5">
                      {new Date(entry.date).toLocaleDateString("en-IN")}
                      {entry.dueDate ? ` · Due ${new Date(entry.dueDate).toLocaleDateString("en-IN")}` : ""}
                    </p>
                  </div>
                  <div className="text-right">
                    <p className={`text-base font-bold ${tab === "lent" ? "text-fs-income" : "text-fs-expense"}`}>
                      {formatINR(entry.remainingAmount)}
                    </p>
                    <p className="text-[11px] text-fs-muted">
                      of {formatINR(entry.amount)}
                    </p>
                  </div>
                </div>

                {/* Repayment Progress */}
                <div>
                  <div className="h-2 bg-fs-surface rounded-full overflow-hidden border border-fs-border">
                    <div className="h-full bg-fs-primary rounded-full" style={{ width: `${pct}%` }} />
                  </div>
                  <p className="text-[11px] text-fs-muted mt-1">
                    Repaid: {formatINR(entry.repaidAmount)} · Remaining: {formatINR(entry.remainingAmount)}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2 pt-1">
                  {entry.status !== "settled" && (
                    <>
                      <button
                        onClick={() => {
                          setRepayTarget(entry);
                          setRepayAmount("");
                        }}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-fs-mint text-fs-dark text-xs font-semibold hover:bg-emerald-100"
                      >
                        <FaMoneyBillWave />
                        Record Repayment
                      </button>
                      <button
                        onClick={() => {
                          setRepayTarget(entry);
                          repayDebt(entry._id, { markSettled: true }).then(load);
                        }}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-fs-primary text-white text-xs font-semibold hover:bg-fs-dark"
                      >
                        <FaCheckCircle />
                        Mark Settled
                      </button>
                    </>
                  )}
                  <button
                    onClick={() => handleDelete(entry._id)}
                    className="ml-auto p-1.5 rounded-lg text-fs-muted hover:text-fs-expense hover:bg-red-50"
                    aria-label="Delete entry"
                  >
                    <FaTrash className="text-xs" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Add Modal */}
      {showAdd && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="bg-white w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl border border-fs-border p-5">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-fs-ink">Add Entry</h2>
              <button onClick={() => setShowAdd(false)} className="p-2 text-fs-muted">
                <FaTimes />
              </button>
            </div>
            <form onSubmit={handleCreate} className="space-y-3">
              <input
                required
                placeholder="Person's name"
                value={form.personName}
                onChange={(e) => setForm({ ...form, personName: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
              />
              <div className="grid grid-cols-2 gap-3">
                <input
                  required
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="Amount (₹)"
                  value={form.amount}
                  onChange={(e) => setForm({ ...form, amount: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                />
                <select
                  value={form.direction}
                  onChange={(e) => setForm({ ...form, direction: e.target.value })}
                  className="w-full px-3 py-2.5 rounded-xl border border-fs-border text-sm bg-white"
                >
                  <option value="lent">Lent (Owed to Me)</option>
                  <option value="borrowed">Borrowed (I Owe)</option>
                </select>
              </div>
              <input
                placeholder="Reason (e.g., Dinner split)"
                value={form.reason}
                onChange={(e) => setForm({ ...form, reason: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
              />
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-[11px] text-fs-muted">Date</label>
                  <input
                    type="date"
                    value={form.date}
                    onChange={(e) => setForm({ ...form, date: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-fs-border text-sm"
                  />
                </div>
                <div>
                  <label className="text-[11px] text-fs-muted">Due Date (optional)</label>
                  <input
                    type="date"
                    value={form.dueDate}
                    onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl border border-fs-border text-sm"
                  />
                </div>
              </div>
              <textarea
                placeholder="Notes (optional)"
                value={form.notes}
                onChange={(e) => setForm({ ...form, notes: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
                rows={2}
              />
              <button
                type="submit"
                className="w-full py-3 rounded-xl bg-fs-primary hover:bg-fs-dark text-white font-semibold text-sm"
              >
                Save Entry
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Repayment Modal */}
      {repayTarget && (
        <div className="fixed inset-0 z-50 bg-black/40 flex items-end sm:items-center justify-center p-0 sm:p-4">
          <div className="bg-white w-full sm:max-w-sm rounded-t-3xl sm:rounded-3xl border border-fs-border p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-fs-ink">Record Repayment</h2>
              <button onClick={() => setRepayTarget(null)} className="p-2 text-fs-muted">
                <FaTimes />
              </button>
            </div>
            <p className="text-xs text-fs-muted">
              {repayTarget.personName} · Remaining: <strong>{formatINR(repayTarget.remainingAmount)}</strong>
            </p>
            <input
              type="number"
              step="0.01"
              min="0.01"
              max={repayTarget.remainingAmount}
              placeholder="Repayment amount (₹)"
              value={repayAmount}
              onChange={(e) => setRepayAmount(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
            />
            <input
              placeholder="Note (optional)"
              value={repayNote}
              onChange={(e) => setRepayNote(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-fs-border text-sm"
            />
            <div className="flex gap-2">
              <button
                onClick={() => handleRepay(false)}
                className="flex-1 py-2.5 rounded-xl bg-fs-primary text-white text-sm font-semibold"
              >
                Save Payment
              </button>
              <button
                onClick={() => handleRepay(true)}
                className="px-4 py-2.5 rounded-xl bg-fs-mint text-fs-dark text-sm font-semibold"
              >
                Full
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default MoneyOutThere;
