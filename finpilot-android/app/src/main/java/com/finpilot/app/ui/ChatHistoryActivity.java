package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.ChatConversationEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * ChatHistoryActivity: Displays persisted AI Coach conversations.
 * Supports resuming previous sessions, creating new chats, renaming, and deleting.
 */
public class ChatHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_CONVERSATION_ID = "extra_conversation_id";

    private ImageButton btnBack, btnClearAll;
    private RecyclerView rvHistory;
    private LinearLayout layoutEmptyHistory;
    private ExtendedFloatingActionButton fabNewChat;

    private ChatHistoryAdapter adapter;
    private List<ChatConversationEntity> conversationList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_history);

        initViews();
        setupListeners();
        loadHistory();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        btnClearAll = findViewById(R.id.btn_clear_all);
        rvHistory = findViewById(R.id.rv_chat_history);
        layoutEmptyHistory = findViewById(R.id.layout_empty_history);
        fabNewChat = findViewById(R.id.fab_new_chat);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChatHistoryAdapter();
        rvHistory.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnClearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Clear All Chat History")
                    .setMessage("Are you sure you want to permanently delete all past AI Coach conversations?")
                    .setPositiveButton("Clear All", (d, w) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            LocalTransactionDatabase.getInstance(this).chatHistoryDao().deleteAllConversations();
                            LocalTransactionDatabase.getInstance(this).chatHistoryDao().deleteAllMessages();
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Chat history cleared", Toast.LENGTH_SHORT).show();
                                loadHistory();
                            });
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        fabNewChat.setOnClickListener(v -> {
            String newId = UUID.randomUUID().toString();
            Intent intent = new Intent(this, AssistantActivity.class);
            intent.putExtra(EXTRA_CONVERSATION_ID, newId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<ChatConversationEntity> list =
                    LocalTransactionDatabase.getInstance(this).chatHistoryDao().getAllConversations();
            this.conversationList = list;

            runOnUiThread(() -> {
                if (list == null || list.isEmpty()) {
                    rvHistory.setVisibility(View.GONE);
                    layoutEmptyHistory.setVisibility(View.VISIBLE);
                } else {
                    rvHistory.setVisibility(View.VISIBLE);
                    layoutEmptyHistory.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private void showConversationOptions(ChatConversationEntity convo) {
        String[] options = {"Open Conversation", "Rename", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle(convo.title)
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(this, AssistantActivity.class);
                        intent.putExtra(EXTRA_CONVERSATION_ID, convo.id);
                        startActivity(intent);
                    } else if (which == 1) {
                        showRenameDialog(convo);
                    } else if (which == 2) {
                        deleteConversation(convo);
                    }
                })
                .show();
    }

    private void showRenameDialog(ChatConversationEntity convo) {
        EditText input = new EditText(this);
        input.setText(convo.title);
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Rename Conversation")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String newTitle = input.getText().toString().trim();
                    if (!newTitle.isEmpty()) {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            LocalTransactionDatabase.getInstance(this).chatHistoryDao().renameConversation(convo.id, newTitle);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Renamed", Toast.LENGTH_SHORT).show();
                                loadHistory();
                            });
                        });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteConversation(ChatConversationEntity convo) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase.getInstance(this).chatHistoryDao().deleteConversation(convo.id);
            LocalTransactionDatabase.getInstance(this).chatHistoryDao().deleteMessagesForConversation(convo.id);
            runOnUiThread(() -> {
                Toast.makeText(this, "Conversation deleted", Toast.LENGTH_SHORT).show();
                loadHistory();
            });
        });
    }

    private class ChatHistoryAdapter extends RecyclerView.Adapter<ChatHistoryAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ChatConversationEntity convo = conversationList.get(position);

            holder.tvTitle.setText(convo.title);

            SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault());
            holder.tvDate.setText(fmt.format(new Date(convo.lastMessageAt)));

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(ChatHistoryActivity.this, AssistantActivity.class);
                intent.putExtra(EXTRA_CONVERSATION_ID, convo.id);
                startActivity(intent);
            });

            holder.btnOptions.setOnClickListener(v -> showConversationOptions(convo));
        }

        @Override
        public int getItemCount() {
            return conversationList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvDate;
            ImageButton btnOptions;

            ViewHolder(View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tv_conversation_title);
                tvDate = itemView.findViewById(R.id.tv_conversation_date);
                btnOptions = itemView.findViewById(R.id.btn_convo_options);
            }
        }
    }
}
