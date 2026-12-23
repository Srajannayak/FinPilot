import api from "./axios.js";

// Dashboard
export const fetchDashboard = () => api.get("/dashboard").then((r) => r.data);

// Analytics
export const fetchAnalyticsInsights = (month) =>
  api.get("/analytics/insights", { params: month ? { month } : {} }).then((r) => r.data);

// Transactions (with filters)
export const fetchTransactionsFiltered = (params = {}) =>
  api.get("/transactions", { params }).then((r) => r.data);

// Accounts
export const fetchAccounts = (includeArchived = false) =>
  api.get("/accounts", { params: { includeArchived } }).then((r) => r.data);
export const createAccount = (data) => api.post("/accounts", data).then((r) => r.data);
export const updateAccount = (id, data) => api.put(`/accounts/${id}`, data).then((r) => r.data);
export const deleteAccount = (id) => api.delete(`/accounts/${id}`).then((r) => r.data);

// Money Out There (Debts)
export const fetchDebts = (direction) =>
  api.get("/debts", { params: direction ? { direction } : {} }).then((r) => r.data);
export const createDebt = (data) => api.post("/debts", data).then((r) => r.data);
export const updateDebt = (id, data) => api.put(`/debts/${id}`, data).then((r) => r.data);
export const repayDebt = (id, data) => api.post(`/debts/${id}/repay`, data).then((r) => r.data);
export const deleteDebt = (id) => api.delete(`/debts/${id}`).then((r) => r.data);

// Scheduled Payments & Subscriptions
export const fetchScheduled = (kind) =>
  api.get("/scheduled", { params: kind ? { kind } : {} }).then((r) => r.data);
export const createScheduled = (data) => api.post("/scheduled", data).then((r) => r.data);
export const updateScheduled = (id, data) => api.put(`/scheduled/${id}`, data).then((r) => r.data);
export const markScheduledPaid = (id, data = {}) =>
  api.post(`/scheduled/${id}/pay`, data).then((r) => r.data);
export const deleteScheduled = (id) => api.delete(`/scheduled/${id}`).then((r) => r.data);

// Goals contribution
export const contributeGoal = (id, data) => api.post(`/goals/${id}/contribute`, data).then((r) => r.data);

// Fin AI Coach
export const fetchConversations = () => api.get("/chat/conversations").then((r) => r.data);
export const createConversation = (title) =>
  api.post("/chat/conversations", { title }).then((r) => r.data);
export const fetchConversationById = (id) =>
  api.get(`/chat/conversations/${id}`).then((r) => r.data);
export const deleteConversation = (id) =>
  api.delete(`/chat/conversations/${id}`).then((r) => r.data);
export const clearConversation = (id) =>
  api.post(`/chat/conversations/${id}/clear`).then((r) => r.data);
export const sendFinMessage = (conversationId, message) =>
  api.post("/chat/message", { conversationId, message }).then((r) => r.data);
