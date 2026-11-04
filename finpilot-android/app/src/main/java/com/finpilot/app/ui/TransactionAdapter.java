package com.finpilot.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;
import com.finpilot.app.util.IconHelper;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(TransactionEntity transaction);
    }

    private List<TransactionEntity> transactions = new ArrayList<>();
    private final OnTransactionClickListener listener;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void setTransactions(List<TransactionEntity> newTransactions) {
        this.transactions = newTransactions != null ? newTransactions : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void submitList(List<TransactionEntity> newTransactions) {
        setTransactions(newTransactions);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TransactionEntity txn = transactions.get(position);
        holder.bind(txn, listener);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle, tvSubtitle, tvNeedsCat, tvAmount, tvStatus;
        private final ImageView ivCatIcon;
        private final FrameLayout layoutIconContainer;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle             = itemView.findViewById(R.id.tv_item_title);
            tvSubtitle          = itemView.findViewById(R.id.tv_item_subtitle);
            tvNeedsCat          = itemView.findViewById(R.id.tv_item_needs_category);
            tvAmount            = itemView.findViewById(R.id.tv_item_amount);
            tvStatus            = itemView.findViewById(R.id.tv_item_status);
            ivCatIcon           = itemView.findViewById(R.id.iv_cat_icon);
            layoutIconContainer = itemView.findViewById(R.id.layout_icon_container);
        }

        void bind(TransactionEntity txn, OnTransactionClickListener listener) {
            String cp = txn.counterpartyName != null && !txn.counterpartyName.isEmpty() ? txn.counterpartyName : txn.title;
            tvTitle.setText(cp != null && !cp.isEmpty() ? cp : "Bank Transaction");

            String category = txn.category != null ? txn.category : "Uncategorized";
            String date = txn.date != null ? txn.date : "";
            tvSubtitle.setText(category + (date.isEmpty() ? "" : " • " + date));

            // Amber badge for uncategorized
            if (txn.needsReview || "Uncategorized".equalsIgnoreCase(category)) {
                tvNeedsCat.setVisibility(View.VISIBLE);
            } else {
                tvNeedsCat.setVisibility(View.GONE);
            }

            boolean isIncome = "income".equalsIgnoreCase(txn.type) || "INCOME".equalsIgnoreCase(txn.eventType);
            boolean isRefund = "REFUND".equalsIgnoreCase(txn.eventType) || "REVERSAL".equalsIgnoreCase(txn.eventType) || "Refund".equalsIgnoreCase(category);
            boolean isRd = "RD_CONTRIBUTION".equalsIgnoreCase(txn.eventType);
            boolean isSip = "SIP_CONTRIBUTION".equalsIgnoreCase(txn.eventType);
            boolean isInvest = "INVESTMENT_CONTRIBUTION".equalsIgnoreCase(txn.eventType);
            boolean isSavings = "SAVINGS_CONTRIBUTION".equalsIgnoreCase(txn.eventType) || "SAVINGS_TRANSFER".equalsIgnoreCase(txn.eventType);
            boolean isTransfer = "INTERNAL_TRANSFER".equalsIgnoreCase(txn.eventType);

            if (isRefund) {
                tvAmount.setText("+" + CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.income_color));
                tvStatus.setText("Refund ↩️");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.income_color));
                tvStatus.setBackgroundResource(R.drawable.bg_badge_income);
            } else if (isIncome) {
                tvAmount.setText("+" + CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.income_color));
                tvStatus.setText("Income 💰");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.income_color));
                tvStatus.setBackgroundResource(R.drawable.bg_badge_income);
            } else if (isRd) {
                tvAmount.setText(CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setText("🏦 RD Contribution");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setBackgroundResource(R.drawable.bg_pill_accent);
            } else if (isSip) {
                tvAmount.setText(CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setText("📈 SIP Investment");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setBackgroundResource(R.drawable.bg_pill_accent);
            } else if (isInvest) {
                tvAmount.setText(CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setText("💼 Investment");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setBackgroundResource(R.drawable.bg_pill_accent);
            } else if (isSavings) {
                tvAmount.setText(CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setText("💰 Savings Goal");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                tvStatus.setBackgroundResource(R.drawable.bg_pill_accent);
            } else if (isTransfer) {
                tvAmount.setText(CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
                tvStatus.setText("↔️ Self Transfer");
                tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
                tvStatus.setBackgroundResource(R.drawable.bg_card_unselected);
            } else {
                tvAmount.setText("-" + CurrencyHelper.formatRupee(txn.amount));
                tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.expense_color));

                if (txn.needsReview || "Uncategorized".equalsIgnoreCase(category)) {
                    tvStatus.setText("Review ✍️");
                    tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.gold_intelligence));
                    tvStatus.setBackgroundResource(R.drawable.bg_badge_pending);
                } else {
                    tvStatus.setText("Expense");
                    tvStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.dark_heading));
                    tvStatus.setBackgroundResource(R.drawable.bg_badge_synced);
                }
            }

            // Category Icon
            ivCatIcon.setImageResource(IconHelper.getCategoryIconRes(category));
            if (isIncome || isRefund) {
                ivCatIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                layoutIconContainer.setBackgroundResource(R.drawable.bg_badge_income);
            } else {
                ivCatIcon.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.primary_dark));
                layoutIconContainer.setBackgroundResource(R.drawable.bg_badge_synced);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTransactionClick(txn);
                }
            });
        }
    }
}
