package com.finpilot.app.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.finpilot.app.database.TransactionEntity;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Exports Room transactions directly into a standard CSV file for local backup / sharing.
 */
public class CsvExportHelper {

    public static void exportAndShareCsv(Context context, List<TransactionEntity> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            Toast.makeText(context, "No transactions to export", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            File exportDir = new File(context.getCacheDir(), "exports");
            if (!exportDir.exists()) {
                exportDir.mkdirs();
            }

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File csvFile = new File(exportDir, "FinPilot_Transactions_" + timestamp + ".csv");

            FileWriter writer = new FileWriter(csvFile);
            // CSV Header
            writer.append("ID,Date,Title,Amount,Type,Category,Source,Reference,Status\n");

            for (TransactionEntity t : transactions) {
                writer.append(String.valueOf(t.id)).append(",")
                        .append(escapeCsv(t.date)).append(",")
                        .append(escapeCsv(t.title)).append(",")
                        .append(String.format(Locale.US, "%.2f", t.amount)).append(",")
                        .append(escapeCsv(t.type)).append(",")
                        .append(escapeCsv(t.category)).append(",")
                        .append(escapeCsv(t.source)).append(",")
                        .append(escapeCsv(t.sourceReference)).append(",")
                        .append(escapeCsv(t.status)).append("\n");
            }
            writer.flush();
            writer.close();

            // Share via FileProvider or ACTION_SEND
            Uri fileUri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".fileprovider",
                    csvFile
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "FinPilot Transactions Export (" + timestamp + ")");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(Intent.createChooser(shareIntent, "Export Transactions CSV"));

        } catch (Exception e) {
            Toast.makeText(context, "Failed to export CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
