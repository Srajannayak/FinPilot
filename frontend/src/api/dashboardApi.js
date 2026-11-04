import api from "./axios.js";

export const getDashboard = () => api.get("/dashboard");
export const getAnalyticsSummary = () => api.get("/analytics/summary");
export const getAnalyticsByCategory = () => api.get("/analytics/by-category");
export const getAnalyticsMonthly = () => api.get("/analytics/monthly");
