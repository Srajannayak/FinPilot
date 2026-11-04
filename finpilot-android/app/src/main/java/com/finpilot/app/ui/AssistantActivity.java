package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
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
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.ChatConversationEntity;
import com.finpilot.app.database.ChatMessageEntity;
import com.finpilot.app.database.LocalTransactionDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * AssistantActivity: FinPilot AI Coach with full conversation memory persistence.
 * Conversations & messages are stored locally in Room SQLite database.
 */
public class AssistantActivity extends AppCompatActivity {

    public static class ChatMessage {
        public final boolean isBot;
        public final String message;
        public final String time;

        public ChatMessage(boolean isBot, String message, String time) {
            this.isBot = isBot;
            this.message = message;
            this.time = time;
        }
    }

    private ImageButton btnBack, btnChatHistory, btnClearChat, btnSend, btnCompanionSettings;
    private EditText etInput;
    private RecyclerView rvMessages;
    private LinearLayout layoutCompanionHeader;
    private TextView tvCompanionChatTitle, tvCompanionChatStatus;

    // Suggestion Chips
    private TextView chipAfford, chipMoneyGo, chipHelpSave, chipOverspend,
            chipPlanMonth, chipHowMuchSave, chipLargestTxn, chipImproving;

    private ChatAdapter adapter;
    private final List<ChatMessage> messageList = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);

    // Active Session & Conversational Memory
    private String currentConversationId;
    private String sessionTargetItem = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assistant);

        initViews();
        setupListeners();
        initConversationSession();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCompanionHeader();
    }

    private void refreshCompanionHeader() {
        com.finpilot.app.intelligence.coach.CompanionProfile profile =
                AuthManager.getInstance(this).getCompanionProfile();
        if (tvCompanionChatTitle != null) {
            tvCompanionChatTitle.setText(profile.getDisplayName());
        }
        if (tvCompanionChatStatus != null) {
            tvCompanionChatStatus.setText(profile.getTagline());
        }
    }

    private void initViews() {
        btnBack                = findViewById(R.id.btn_coach_back);
        btnChatHistory         = findViewById(R.id.btn_chat_history);
        btnClearChat           = findViewById(R.id.btn_clear_chat);
        btnSend                = findViewById(R.id.btn_send_chat);
        btnCompanionSettings   = findViewById(R.id.btn_companion_settings);
        layoutCompanionHeader  = findViewById(R.id.layout_companion_header);
        tvCompanionChatTitle   = findViewById(R.id.tv_companion_chat_title);
        tvCompanionChatStatus  = findViewById(R.id.tv_companion_chat_status);
        etInput                = findViewById(R.id.et_chat_input);
        rvMessages             = findViewById(R.id.rv_chat_messages);

        chipAfford      = findViewById(R.id.chip_afford);
        chipMoneyGo     = findViewById(R.id.chip_money_go);
        chipHelpSave    = findViewById(R.id.chip_help_save);
        chipOverspend   = findViewById(R.id.chip_overspend);
        chipPlanMonth   = findViewById(R.id.chip_plan_month);
        chipHowMuchSave = findViewById(R.id.chip_how_much_save);
        chipLargestTxn  = findViewById(R.id.chip_largest_txn);
        chipImproving   = findViewById(R.id.chip_improving);

        adapter = new ChatAdapter(messageList);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);

        refreshCompanionHeader();
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnChatHistory.setOnClickListener(v -> startActivity(new Intent(this, ChatHistoryActivity.class)));
        btnClearChat.setOnClickListener(v -> confirmClearChat());
        btnSend.setOnClickListener(v -> processUserInput());

        View.OnClickListener openCompanionSettings = v ->
                startActivity(new Intent(this, CompanionSettingsActivity.class));
        if (btnCompanionSettings != null) {
            btnCompanionSettings.setOnClickListener(openCompanionSettings);
        }
        if (layoutCompanionHeader != null) {
            layoutCompanionHeader.setOnClickListener(openCompanionSettings);
        }

        // Quick prompts
        chipAfford.setOnClickListener(v -> submitPrompt("Can I afford to buy a GT650?"));
        chipMoneyGo.setOnClickListener(v -> submitPrompt("Where did my money go?"));
        chipHelpSave.setOnClickListener(v -> submitPrompt("Help me save"));
        chipOverspend.setOnClickListener(v -> submitPrompt("Why did I overspend?"));
        chipPlanMonth.setOnClickListener(v -> submitPrompt("Plan next month with my salary"));
        chipHowMuchSave.setOnClickListener(v -> submitPrompt("How much should I keep as savings?"));
        chipLargestTxn.setOnClickListener(v -> submitPrompt("What was my largest transaction?"));
        chipImproving.setOnClickListener(v -> submitPrompt("Am I improving financially?"));
    }

    private void initConversationSession() {
        String passedId = getIntent().getStringExtra(ChatHistoryActivity.EXTRA_CONVERSATION_ID);
        if (passedId != null && !passedId.isEmpty()) {
            this.currentConversationId = passedId;
        } else {
            this.currentConversationId = UUID.randomUUID().toString();
        }

        loadConversationMessages();
    }

    private void loadConversationMessages() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            // Ensure conversation record exists
            ChatConversationEntity convo = db.chatHistoryDao().getConversation(currentConversationId);
            if (convo == null) {
                convo = new ChatConversationEntity(currentConversationId, "New Conversation");
                db.chatHistoryDao().insertConversation(convo);
            }

            List<ChatMessageEntity> stored = db.chatHistoryDao().getMessagesForConversation(currentConversationId);

            runOnUiThread(() -> {
                messageList.clear();
                if (stored != null && !stored.isEmpty()) {
                    for (ChatMessageEntity entity : stored) {
                        boolean isBot = "AI".equalsIgnoreCase(entity.sender);
                        String timeStr = timeFormat.format(new Date(entity.timestamp));
                        messageList.add(new ChatMessage(isBot, entity.content, timeStr));
                    }
                    adapter.notifyDataSetChanged();
                    rvMessages.scrollToPosition(messageList.size() - 1);
                } else {
                    sendInitialGreeting();
                }
            });
        });
    }

    private void sendInitialGreeting() {
        com.finpilot.app.intelligence.coach.CompanionProfile profile =
                AuthManager.getInstance(this).getCompanionProfile();
        String userName = profile.userPreferredName;
        String initial = "Yo " + userName + "! " + profile.companionEmoji + " I'm " + profile.companionName + ".\n\n" +
                "Ask me anything about your money, recent spending, or whether that 2 AM impulse buy is actually a good idea.";
        messageList.add(new ChatMessage(true, initial, getCurrentTime()));
        adapter.notifyItemInserted(messageList.size() - 1);

        Executors.newSingleThreadExecutor().execute(() -> {
            ChatMessageEntity botMsg = new ChatMessageEntity(currentConversationId, "AI", initial, "GREETING", "FRIEND");
            LocalTransactionDatabase.getInstance(this).chatHistoryDao().insertMessage(botMsg);
        });
    }

    private void submitPrompt(String prompt) {
        etInput.setText(prompt);
        processUserInput();
    }

    private void processUserInput() {
        String text = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;

        etInput.setText("");
        String time = getCurrentTime();

        // Add user message to UI
        messageList.add(new ChatMessage(false, text, time));
        adapter.notifyItemInserted(messageList.size() - 1);
        rvMessages.scrollToPosition(messageList.size() - 1);

        // Persist user message to Room
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            ChatMessageEntity userMsg = new ChatMessageEntity(currentConversationId, "USER", text, null, null);
            db.chatHistoryDao().insertMessage(userMsg);

            // Update conversation title if still default
            ChatConversationEntity convo = db.chatHistoryDao().getConversation(currentConversationId);
            if (convo != null && "New Conversation".equals(convo.title)) {
                String newTitle = text.length() > 32 ? text.substring(0, 32) + "..." : text;
                db.chatHistoryDao().renameConversation(currentConversationId, newTitle);
            }
        });

        // Generate response via CoachTools & LocalDeterministicCoachProvider
        generateCoachResponse(text);
    }

    private void generateCoachResponse(String userPrompt) {
        Executors.newSingleThreadExecutor().execute(() -> {
            com.finpilot.app.intelligence.coach.FinancialContextData ctx =
                    com.finpilot.app.intelligence.coach.FinancialContextProvider.buildContext(this);

            // Use Continuous Conversation Context Engine to resolve multi-turn state & anaphora
            com.finpilot.app.intelligence.coach.ConversationContextEngine.ContextualQuery resolved =
                    com.finpilot.app.intelligence.coach.ConversationContextEngine.resolveQuery(currentConversationId, userPrompt, ctx);

            String promptToProcess = resolved.enrichedQuery;

            com.finpilot.app.intelligence.coach.CoachIntentDetector.DetectionResult detection =
                    com.finpilot.app.intelligence.coach.CoachIntentDetector.detect(promptToProcess);
            com.finpilot.app.intelligence.coach.CoachPromptBuilder.CoachPrompt prompt =
                    com.finpilot.app.intelligence.coach.CoachPromptBuilder.build(ctx, promptToProcess, detection, ctx.languagePreference);

            com.finpilot.app.intelligence.coach.CoachModelProvider provider =
                    new com.finpilot.app.intelligence.coach.LocalDeterministicCoachProvider();
            com.finpilot.app.intelligence.coach.CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

            // Persist AI message to Room
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            ChatMessageEntity botMsg = new ChatMessageEntity(currentConversationId, "AI", result.rawText, result.intentName, result.styleName);
            db.chatHistoryDao().insertMessage(botMsg);

            ChatConversationEntity convo = db.chatHistoryDao().getConversation(currentConversationId);
            if (convo != null) {
                convo.lastMessageAt = System.currentTimeMillis();
                db.chatHistoryDao().updateConversation(convo);
            }

            try { Thread.sleep(200); } catch (InterruptedException ignored) {}

            runOnUiThread(() -> {
                messageList.add(new ChatMessage(true, result.rawText, getCurrentTime()));
                adapter.notifyItemInserted(messageList.size() - 1);
                rvMessages.smoothScrollToPosition(messageList.size() - 1);
            });
        });
    }

    private void confirmClearChat() {
        new AlertDialog.Builder(this)
                .setTitle("Clear Chat Session")
                .setMessage("Are you sure you want to clear messages in this conversation?")
                .setPositiveButton("Clear", (d, w) -> {
                    messageList.clear();
                    adapter.notifyDataSetChanged();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).chatHistoryDao().deleteMessagesForConversation(currentConversationId);
                    });
                    Toast.makeText(this, "Session cleared", Toast.LENGTH_SHORT).show();
                    sendInitialGreeting();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String getCurrentTime() {
        return timeFormat.format(new Date());
    }

    // ── RecyclerView Adapter ──────────────────────────────────────────────────

    private static class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
        private final List<ChatMessage> messages;

        ChatAdapter(List<ChatMessage> messages) {
            this.messages = messages;
        }

        @NonNull
        @Override
        public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
            return new ChatViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
            ChatMessage msg = messages.get(position);
            if (msg.isBot) {
                holder.layoutBot.setVisibility(View.VISIBLE);
                holder.layoutUser.setVisibility(View.GONE);
                holder.tvBotText.setText(msg.message);
                holder.tvBotTime.setText(msg.time);
            } else {
                holder.layoutBot.setVisibility(View.GONE);
                holder.layoutUser.setVisibility(View.VISIBLE);
                holder.tvUserText.setText(msg.message);
                holder.tvUserTime.setText(msg.time);
            }
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        static class ChatViewHolder extends RecyclerView.ViewHolder {
            LinearLayout layoutBot, layoutUser;
            TextView tvBotText, tvBotTime;
            TextView tvUserText, tvUserTime;

            ChatViewHolder(View itemView) {
                super(itemView);
                layoutBot = itemView.findViewById(R.id.layout_bot_message);
                layoutUser = itemView.findViewById(R.id.layout_user_message);
                tvBotText = itemView.findViewById(R.id.tv_bot_text);
                tvBotTime = itemView.findViewById(R.id.tv_bot_time);
                tvUserText = itemView.findViewById(R.id.tv_user_text);
                tvUserTime = itemView.findViewById(R.id.tv_user_time);
            }
        }
    }
}
