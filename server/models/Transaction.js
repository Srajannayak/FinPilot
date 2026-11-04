import mongoose from "mongoose";

const transactionSchema = new mongoose.Schema(
  {
    user: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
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
    amount: {
      type: Number,
      required: true,
    },
    category: {
      type: String,
      required: true,
    },
    date: {
      type: Date,
      default: Date.now,
    },
    note: {
      type: String,
      default: "",
    },
    // SMS auto-detection fields (optional — existing manual transactions are unaffected)
    source: {
      type: String,
      enum: ["manual", "sms"],
      default: "manual",
    },
    sourceReference: {
      type: String,
      default: null,
    },
  },
  { timestamps: true }
);

// Compound index for fast and safe deduplication of SMS transactions per user
transactionSchema.index({ user: 1, sourceReference: 1 }, { sparse: true });

const Transaction = mongoose.model("Transaction", transactionSchema);

export default Transaction;
