import React, { useEffect, useState, useRef, useCallback } from "react";
import { Link } from "react-router-dom";
import {
  FaPaperPlane,
  FaHistory,
  FaTrash,
  FaCog,
  FaPlus,
  FaTimes,
  FaBroom,
} from "react-icons/fa";
import {
  fetchConversations,
  createConversation,
  fetchConversationById,
  deleteConversation,
  clearConversation,
  sendFinMessage,
} from "../api/finsageApi.js";

const QUICK_PROMPTS = [
  "Can I afford this?",
  "Where did my money go?",
  "How can I save more?",
  "Am I spending too much?",
];

const renderFormattedText = (text) => {
  return String(text || "")
    .split("\n")
    .map((line, idx) => {
      const parts = line.split(/(\*\*.*?\*\*)/g).map((part, pIdx) => {
        if (part.startsWith("**") && part.endsWith("**")) {
          return <strong key={pIdx}>{part.slice(2, -2)}</strong>;
        }
        return <span key={pIdx}>{part}</span>;
      });
      return (
        <p key={idx} className={line.trim() === "" ? "h-2" : "leading-relaxed"}>
          {parts}
        </p>
      );
    });
};

const FinCoach = () => {
  const [conversations, setConversations] = useState([]);
  const [active, setActive] = useState(null);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);
  const [error, setError] = useState("");
  const endRef = useRef(null);

  const scrollToBottom = () => {
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  const loadConversations = useCallback(async () => {
    try {
      const list = await fetchConversations();
      setConversations(list);
      return list;
    } catch {
      return [];
    }
  }, []);

  useEffect(() => {
    (async () => {
      const list = await loadConversations();
      if (list.length > 0) {
        const full = await fetchConversationById(list[0]._id);
        setActive(full);
      } else {
        const created = await createConversation("Chat with Fin");
        setActive(created);
        loadConversations();
      }
    })();
  }, [loadConversations]);

  useEffect(() => {
    scrollToBottom();
  }, [active?.messages?.length, sending]);

  const handleSend = async (promptText) => {
    const text = (promptText ?? input).trim();
    if (!text || sending) return;
    setSending(true);
    setError("");
    setInput("");

    try {
      const res = await sendFinMessage(active?._id, text);
      setActive(res.conversation);
      loadConversations();
    } catch (err) {
      setError(err.response?.data?.message || "Fin could not reply right now.");
    } finally {
      setSending(false);
    }
  };

  const handleNewChat = async () => {
    const created = await createConversation("Chat with Fin");
    setActive(created);
    setHistoryOpen(false);
    loadConversations();
  };

  const handleSelectChat = async (id) => {
    const full = await fetchConversationById(id);
    setActive(full);
    setHistoryOpen(false);
  };

  const handleClear = async () => {
    if (!active?._id || !window.confirm("Clear all messages in this conversation?")) return;
    const cleared = await clearConversation(active._id);
    setActive(cleared);
    loadConversations();
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this conversation?")) return;
    await deleteConversation(id);
    const list = await loadConversations();
    if (active?._id === id) {
      if (list.length > 0) {
        setActive(await fetchConversationById(list[0]._id));
      } else {
        const created = await createConversation("Chat with Fin");
        setActive(created);
        loadConversations();
      }
    }
  };

  return (
    <div className="flex flex-col h-[calc(100vh-4rem)] md:h-[calc(100vh-3.25rem)] max-w-4xl mx-auto bg-white md:my-2 md:rounded-3xl md:border md:border-fs-border overflow-hidden">
      {/* Chat Header */}
      <div className="flex items-center justify-between px-4 py-3.5 border-b border-fs-border bg-white flex-shrink-0">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-fs-primary text-white font-extrabold flex items-center justify-center text-sm">
            Fin
          </div>
          <div>
            <h1 className="text-sm font-bold text-fs-ink leading-tight">Fin</h1>
            <p className="text-[11px] text-fs-muted">your financially questionable bestie</p>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={handleNewChat}
            title="New conversation"
            className="p-2 rounded-xl text-fs-muted hover:bg-fs-surface hover:text-fs-ink"
          >
            <FaPlus className="text-xs" />
          </button>
          <button
            onClick={() => setHistoryOpen(true)}
            title="Chat history"
            className="p-2 rounded-xl text-fs-muted hover:bg-fs-surface hover:text-fs-ink"
          >
            <FaHistory className="text-xs" />
          </button>
          <button
            onClick={handleClear}
            title="Clear conversation"
            className="p-2 rounded-xl text-fs-muted hover:bg-fs-surface hover:text-fs-ink"
          >
            <FaBroom className="text-xs" />
          </button>
          {active?._id && (
            <button
              onClick={() => handleDelete(active._id)}
              title="Delete conversation"
              className="p-2 rounded-xl text-fs-muted hover:bg-red-50 hover:text-fs-expense"
            >
              <FaTrash className="text-xs" />
            </button>
          )}
          <Link
            to="/profile"
            title="Settings"
            className="p-2 rounded-xl text-fs-muted hover:bg-fs-surface hover:text-fs-ink"
          >
            <FaCog className="text-xs" />
          </Link>
        </div>
      </div>

      {/* Messages */}
      <div className="flex-1 overflow-y-auto px-4 py-4 space-y-4 bg-fs-surface/50">
        {error && (
          <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-fs-expense">
            {error}
          </div>
        )}

        {(active?.messages || []).map((m, i) => {
          const isUser = m.role === "user";
          return (
            <div key={m._id || i} className={`flex items-end gap-2 ${isUser ? "justify-end" : "justify-start"}`}>
              {!isUser && (
                <div className="w-7 h-7 rounded-full bg-fs-primary text-white text-[10px] font-bold flex items-center justify-center flex-shrink-0">
                  F
                </div>
              )}
              <div
                className={`max-w-[82%] sm:max-w-[75%] rounded-2xl px-4 py-3 text-sm border ${
                  isUser
                    ? "bg-fs-primary text-white border-emerald-600/20 rounded-br-sm"
                    : "bg-fs-chat text-fs-ink border-emerald-200/70 rounded-bl-sm"
                }`}
              >
                <div className="space-y-0.5 text-[13px]">{renderFormattedText(m.content)}</div>
                <p
                  className={`text-[10px] mt-1.5 ${
                    isUser ? "text-emerald-100 text-right" : "text-fs-muted"
                  }`}
                >
                  {m.timestamp
                    ? new Date(m.timestamp).toLocaleTimeString("en-IN", {
                        hour: "2-digit",
                        minute: "2-digit",
                      })
                    : ""}
                </p>
              </div>
            </div>
          );
        })}

        {sending && (
          <div className="flex items-center gap-2 text-xs text-fs-muted px-2">
            <span className="w-2 h-2 rounded-full bg-fs-primary animate-bounce" />
            Fin is running your numbers...
          </div>
        )}
        <div ref={endRef} />
      </div>

      {/* Quick Prompts */}
      <div className="px-3 pt-2.5 pb-1.5 bg-white border-t border-fs-border flex gap-2 overflow-x-auto no-scrollbar">
        {QUICK_PROMPTS.map((q) => (
          <button
            key={q}
            type="button"
            disabled={sending}
            onClick={() => handleSend(q)}
            className="flex-shrink-0 px-3 py-1.5 rounded-full bg-fs-mint text-fs-dark text-xs font-medium border border-emerald-200 hover:bg-emerald-100 transition-colors"
          >
            {q}
          </button>
        ))}
      </div>

      {/* Input */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          handleSend();
        }}
        className="flex items-center gap-2 p-3 bg-white flex-shrink-0"
      >
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask Fin anything about your money..."
          className="flex-1 px-4 py-2.5 rounded-full border border-fs-border bg-fs-surface text-sm focus:bg-white focus:outline-none focus:ring-2 focus:ring-fs-primary/30 focus:border-fs-primary"
        />
        <button
          type="submit"
          disabled={sending || !input.trim()}
          aria-label="Send message"
          className="w-10 h-10 rounded-full bg-fs-primary hover:bg-fs-dark text-white flex items-center justify-center disabled:opacity-50 transition-colors flex-shrink-0"
        >
          <FaPaperPlane className="text-xs" />
        </button>
      </form>

      {/* History Drawer */}
      {historyOpen && (
        <div className="fixed inset-0 z-50 bg-black/40 flex justify-end">
          <div className="bg-white w-80 max-w-[90vw] h-full p-4 flex flex-col border-l border-fs-border">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-fs-ink">Chat History</h2>
              <button onClick={() => setHistoryOpen(false)} className="p-2 text-fs-muted">
                <FaTimes />
              </button>
            </div>
            <button
              onClick={handleNewChat}
              className="w-full py-2.5 mb-3 rounded-xl bg-fs-primary text-white text-xs font-semibold flex items-center justify-center gap-1.5"
            >
              <FaPlus /> New Chat
            </button>
            <div className="flex-1 overflow-y-auto space-y-2">
              {conversations.map((c) => (
                <div
                  key={c._id}
                  className={`p-3 rounded-xl border cursor-pointer flex items-center justify-between gap-2 ${
                    active?._id === c._id
                      ? "bg-fs-mint border-fs-primary"
                      : "border-fs-border hover:bg-fs-surface"
                  }`}
                  onClick={() => handleSelectChat(c._id)}
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-fs-ink truncate">{c.title}</p>
                    <p className="text-[11px] text-fs-muted truncate">{c.messageCount} messages</p>
                  </div>
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      handleDelete(c._id);
                    }}
                    className="p-1.5 text-fs-muted hover:text-fs-expense"
                    aria-label="Delete conversation"
                  >
                    <FaTrash className="text-[11px]" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default FinCoach;
