package com.finpilot.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.notification.PaymentAppPrivacyRegistry;

import java.util.List;

/**
 * Screen enabling granular per-app tracking toggles for supported UPI & banking apps.
 */
public class SupportedPaymentAppsActivity extends AppCompatActivity {

    private RecyclerView rvApps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supported_payment_apps);

        Toolbar toolbar = findViewById(R.id.toolbar_supported_apps);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rvApps = findViewById(R.id.rv_supported_apps);
        rvApps.setLayoutManager(new LinearLayoutManager(this));

        List<PaymentAppPrivacyRegistry.AppInfo> apps = PaymentAppPrivacyRegistry.getAllAllowedApps();
        rvApps.setAdapter(new PaymentAppAdapter(apps));
    }

    private class PaymentAppAdapter extends RecyclerView.Adapter<PaymentAppAdapter.ViewHolder> {

        private final List<PaymentAppPrivacyRegistry.AppInfo> list;

        PaymentAppAdapter(List<PaymentAppPrivacyRegistry.AppInfo> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_payment_app, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PaymentAppPrivacyRegistry.AppInfo app = list.get(position);
            holder.tvName.setText(app.getDisplayName());
            holder.tvCategory.setText(app.getCategory());
            holder.tvIcon.setText(app.isBankApp() ? "🏦" : "⚡");

            boolean isEnabled = PaymentAppPrivacyRegistry.isAppTrackingEnabled(holder.itemView.getContext(), app.getPackageName());
            holder.switchTracking.setOnCheckedChangeListener(null);
            holder.switchTracking.setChecked(isEnabled);

            holder.switchTracking.setOnCheckedChangeListener((btn, isChecked) -> {
                PaymentAppPrivacyRegistry.setAppTrackingEnabled(holder.itemView.getContext(), app.getPackageName(), isChecked);
                String msg = app.getDisplayName() + (isChecked ? " tracking enabled" : " tracking disabled");
                Toast.makeText(holder.itemView.getContext(), msg, Toast.LENGTH_SHORT).show();
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvIcon, tvName, tvCategory;
            SwitchCompat switchTracking;

            ViewHolder(View itemView) {
                super(itemView);
                tvIcon         = itemView.findViewById(R.id.tv_app_icon_emoji);
                tvName         = itemView.findViewById(R.id.tv_app_display_name);
                tvCategory     = itemView.findViewById(R.id.tv_app_category);
                switchTracking = itemView.findViewById(R.id.switch_app_tracking);
            }
        }
    }
}
