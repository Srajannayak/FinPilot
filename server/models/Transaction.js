import mongoose from "mongoose";

const transactionSchema = new mongoose.Schema(
  {
    user: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
      index: true,
    },
    type: {
      type: String,
      enum: ["income", "expense"],
      required: true,
    },
    title: {
      type: String,
      required: true,
      trim: true,
    },
    merchant: {
      type: String,
      default: "",
      trim: true,
    },
    amount: {
      type: Number,
      required: true,
    },
    category: {
      type: String,
      required: true,
      trim: true,
    },
    date: {
      type: Date,
      default: Date.now,
      index: true,
    },
    note: {
      type: String,
      default: "",
    },
    // Source tracking (backward-compatible with existing manual and Android SMS records)
    source: {
      type: String,
      enum: ["manual", "sms", "upi", "card", "bank"],
      default: "manual",
    },
    sourceReference: {
      type: String,
      default: null,
    },
    account: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "Account",
      default: null,
    },
    needsAttention: {
      type: Boolean,
      default: false,
    },
    reviewed: {
      type: Boolean,
      default: true,
    },
  },
  { timestamps: true }
);

// Compound index for fast and safe deduplication of SMS/auto transactions per user
transactionSchema.index({ user: 1, sourceReference: 1 }, { sparse: true });
transactionSchema.index({ user: 1, date: -1 });

const Transaction = mongoose.model("Transaction", transactionSchema);

export default Transaction;
