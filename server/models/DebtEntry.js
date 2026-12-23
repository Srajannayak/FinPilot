import mongoose from "mongoose";

const repaymentSchema = new mongoose.Schema(
  {
    amount: { type: Number, required: true, min: 0.01 },
    date: { type: Date, default: Date.now },
    note: { type: String, default: "", trim: true },
  },
  { _id: true }
);

const debtEntrySchema = new mongoose.Schema(
  {
    user: {
      type: mongoose.Schema.Types.ObjectId,
      ref: "User",
      required: true,
      index: true,
    },
    personName: {
      type: String,
      required: true,
      trim: true,
    },
    amount: {
      type: Number,
      required: true,
      min: 0.01,
    },
    repaidAmount: {
      type: Number,
      default: 0,
      min: 0,
    },
    direction: {
      type: String,
      enum: ["lent", "borrowed"],
      required: true,
    },
    date: {
      type: Date,
      default: Date.now,
    },
    dueDate: {
      type: Date,
      default: null,
    },
    reason: {
      type: String,
      default: "",
      trim: true,
    },
    notes: {
      type: String,
      default: "",
      trim: true,
    },
    status: {
      type: String,
      enum: ["open", "partial", "settled"],
      default: "open",
    },
    repayments: {
      type: [repaymentSchema],
      default: [],
    },
  },
  { timestamps: true }
);

debtEntrySchema.index({ user: 1, direction: 1, status: 1 });

const DebtEntry = mongoose.model("DebtEntry", debtEntrySchema);

export default DebtEntry;
