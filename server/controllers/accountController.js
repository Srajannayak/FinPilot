import Account from "../models/Account.js";

// GET /api/accounts
export const getAccounts = async (req, res) => {
  try {
    const includeArchived = req.query.includeArchived === "true";
    const filter = { user: req.user.id };
    if (!includeArchived) filter.status = "active";

    const accounts = await Account.find(filter).sort({ createdAt: -1 });
    res.json(accounts);
  } catch (error) {
    console.error("Get accounts error:", error.message);
    res.status(500).json({ message: "Server error fetching accounts" });
  }
};

// POST /api/accounts
export const createAccount = async (req, res) => {
  try {
    const { name, type, openingBalance, currentBalance, currency, note } = req.body;
    if (!name || !String(name).trim()) {
      return res.status(400).json({ message: "Account name is required" });
    }

    const opening = Number(openingBalance) || 0;
    const current = currentBalance !== undefined ? Number(currentBalance) : opening;

    const account = await Account.create({
      user: req.user.id,
      name: String(name).trim(),
      type: ["bank", "cash", "upi", "wallet", "other"].includes(type) ? type : "bank",
      openingBalance: opening,
      currentBalance: current,
      currency: currency || req.user.currency || "INR",
      note: note ? String(note).trim() : "",
    });

    res.status(201).json(account);
  } catch (error) {
    console.error("Create account error:", error.message);
    res.status(500).json({ message: "Server error creating account" });
  }
};

// PUT /api/accounts/:id
export const updateAccount = async (req, res) => {
  try {
    const account = await Account.findOne({ _id: req.params.id, user: req.user.id });
    if (!account) return res.status(404).json({ message: "Account not found" });

    const { name, type, openingBalance, currentBalance, currency, status, note } = req.body;
    if (name !== undefined && String(name).trim()) account.name = String(name).trim();
    if (type && ["bank", "cash", "upi", "wallet", "other"].includes(type)) account.type = type;
    if (openingBalance !== undefined) account.openingBalance = Number(openingBalance);
    if (currentBalance !== undefined) account.currentBalance = Number(currentBalance);
    if (currency) account.currency = currency;
    if (status && ["active", "archived"].includes(status)) account.status = status;
    if (note !== undefined) account.note = String(note).trim();

    const updated = await account.save();
    res.json(updated);
  } catch (error) {
    console.error("Update account error:", error.message);
    res.status(500).json({ message: "Server error updating account" });
  }
};

// DELETE /api/accounts/:id (or archive via status)
export const deleteAccount = async (req, res) => {
  try {
    const account = await Account.findOne({ _id: req.params.id, user: req.user.id });
    if (!account) return res.status(404).json({ message: "Account not found" });

    await account.deleteOne();
    res.json({ message: "Account deleted successfully" });
  } catch (error) {
    console.error("Delete account error:", error.message);
    res.status(500).json({ message: "Server error deleting account" });
  }
};
