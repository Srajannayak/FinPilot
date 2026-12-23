import mongoose from "mongoose";

const paymentHistorySchema = new mongoose.Schema(
  {
    amount: { type: Number, required: true, min: 0.01 },
    paidAt: { type: Date, default: Date.now },
    dueDateSnapshot: { type: Date, required: true },
    reference: { type: String, default: "", trim: true },
  },
  { _id: true }
);

const scheduledPaymentSchema = new mongoose.Schema(
  {
    user: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
      index: true,
    },
    name: {
      type: String,
      required: true,
      trim: true,
    },
    amount: {
      type: Number,
      required: true,
      min: 0.01,
    },
    category: {
      type: String,
      default: "Bills & Utilities",
      trim: true,
    },
    kind: {
      type: String,
      enum: ["scheduled", "subscription"],
      default: "scheduled",
    },
    frequency: {
      type: String,
      enum: ["weekly", "monthly", "quarterly", "annual"],
      default: "monthly",
    },
    nextDueDate: {
      type: Date,
      required: true,
    },
    reminderDays: {
      type: Number,
      default: 2,
      min: 0,
      max: 30,
    },
    status: {
      type: String,
      enum: ["active", "inactive"],
      default: "active",
    },
    lastPaidDate: {
      type: Date,
      default: null,
    },
    note: {
      type: String,
      default: "",
      trim: true,
    },
    paymentHistory: {
      type: [paymentHistorySchema],
      default: [],
    },
  },
  { timestamps: true }
);

scheduledPaymentSchema.index({ user: 1, kind: 1, status: 1, nextDueDate: 1 });

const ScheduledPayment = mongoose.model("ScheduledPayment", scheduledPaymentSchema);

export default ScheduledPayment;
