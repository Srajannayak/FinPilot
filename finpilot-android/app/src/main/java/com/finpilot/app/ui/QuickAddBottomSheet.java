package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.finpilot.app.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * QuickAddBottomSheet: Fast 1-tap modal offering direct creation routes
 * (Expense, Income, Transfer, Debt, Savings Plan, Scheduled Payment, Subscription, Account).
 */
public class QuickAddBottomSheet extends BottomSheetDialogFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_quick_add, container, false);

        view.findViewById(R.id.qa_add_expense).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), AddTransactionActivity.class));
        });

        view.findViewById(R.id.qa_add_income).setOnClickListener(v -> {
            dismiss();
            Intent intent = new Intent(requireContext(), AddTransactionActivity.class);
            intent.putExtra("default_type", "income");
            startActivity(intent);
        });

        view.findViewById(R.id.qa_add_transfer).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), AccountsActivity.class));
        });

        view.findViewById(R.id.qa_add_they_owe_me).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), MoneyOutThereActivity.class));
        });

        view.findViewById(R.id.qa_add_savings).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), PlansActivity.class));
        });

        view.findViewById(R.id.qa_add_scheduled).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), ScheduledPaymentsActivity.class));
        });

        view.findViewById(R.id.qa_add_subscription).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), SubscriptionsActivity.class));
        });

        view.findViewById(R.id.qa_add_account).setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), AccountsActivity.class));
        });

        return view;
    }
}
