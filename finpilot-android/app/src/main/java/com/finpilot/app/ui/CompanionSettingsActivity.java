package com.finpilot.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.intelligence.coach.CompanionProfile;

import java.util.HashSet;
import java.util.Set;

/**
 * CompanionSettingsActivity: Manages the AI Companion's personal friend profile,
 * avatar emoji, custom name, friend personality (Chill, Funny, Savage, Wise, Supportive),
 * and user-specific financial context.
 */
public class CompanionSettingsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private Button btnReset;
    private TextView tvHeroEmoji;
    private TextView tvTagline;
    private EditText etCompanionName;
    private EditText etUserName;
    private EditText etPersonalizationNotes;
    private Button btnSave;

    // Quick Emoji Pickers
    private TextView optEmoji1, optEmoji2, optEmoji3, optEmoji4, optEmoji5, optEmoji6, optEmoji7;

    // Personality Cards
    private LinearLayout cardChill, cardFunny, cardSavage, cardWise, cardSupportive;

    // Current State
    private String selectedEmoji = CompanionProfile.DEFAULT_EMOJI;
    private CompanionProfile.PersonalityType selectedPersonality = CompanionProfile.PersonalityType.CHILL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_companion_settings);

        initViews();
        setupListeners();
        loadCurrentProfile();
    }

    private void initViews() {
        btnBack                = findViewById(R.id.btn_companion_back);
        btnReset               = findViewById(R.id.btn_reset_companion);
        tvHeroEmoji            = findViewById(R.id.tv_companion_hero_emoji);
        tvTagline              = findViewById(R.id.tv_companion_tagline);
        etCompanionName        = findViewById(R.id.et_companion_name);
        etUserName             = findViewById(R.id.et_user_preferred_name);
        etPersonalizationNotes = findViewById(R.id.et_personalization_notes);
        btnSave                = findViewById(R.id.btn_save_companion_settings);

        optEmoji1 = findViewById(R.id.opt_emoji_1);
        optEmoji2 = findViewById(R.id.opt_emoji_2);
        optEmoji3 = findViewById(R.id.opt_emoji_3);
        optEmoji4 = findViewById(R.id.opt_emoji_4);
        optEmoji5 = findViewById(R.id.opt_emoji_5);
        optEmoji6 = findViewById(R.id.opt_emoji_6);
        optEmoji7 = findViewById(R.id.opt_emoji_7);

        cardChill      = findViewById(R.id.card_personality_chill);
        cardFunny      = findViewById(R.id.card_personality_funny);
        cardSavage     = findViewById(R.id.card_personality_savage);
        cardWise       = findViewById(R.id.card_personality_wise);
        cardSupportive = findViewById(R.id.card_personality_supportive);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnReset.setOnClickListener(v -> resetToDefaults());
        btnSave.setOnClickListener(v -> saveProfile());

        // Emoji selectors
        View.OnClickListener emojiClick = v -> {
            if (v instanceof TextView) {
                selectedEmoji = ((TextView) v).getText().toString();
                tvHeroEmoji.setText(selectedEmoji);
            }
        };

        tvHeroEmoji.setOnClickListener(v -> openFullEmojiPicker());
        TextView btnFullEmoji = findViewById(R.id.btn_open_full_emoji_picker);
        if (btnFullEmoji != null) {
            btnFullEmoji.setOnClickListener(v -> openFullEmojiPicker());
        }

        optEmoji1.setOnClickListener(emojiClick);
        optEmoji2.setOnClickListener(emojiClick);
        optEmoji3.setOnClickListener(emojiClick);
        optEmoji4.setOnClickListener(emojiClick);
        optEmoji5.setOnClickListener(emojiClick);
        optEmoji6.setOnClickListener(emojiClick);
        optEmoji7.setOnClickListener(emojiClick);

        // Personality Card Clicks
        cardChill.setOnClickListener(v -> selectPersonality(CompanionProfile.PersonalityType.CHILL));
        cardFunny.setOnClickListener(v -> selectPersonality(CompanionProfile.PersonalityType.FUNNY));
        cardSavage.setOnClickListener(v -> selectPersonality(CompanionProfile.PersonalityType.SAVAGE));
        cardWise.setOnClickListener(v -> selectPersonality(CompanionProfile.PersonalityType.WISE));
        cardSupportive.setOnClickListener(v -> selectPersonality(CompanionProfile.PersonalityType.SUPPORTIVE));

        // Dynamic Tagline update on name change
        etCompanionName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int count, int after) {
                updateTaglinePreview();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCurrentProfile() {
        AuthManager auth = AuthManager.getInstance(this);
        CompanionProfile profile = auth.getCompanionProfile();

        selectedEmoji = profile.companionEmoji;
        selectedPersonality = profile.personalityType;

        tvHeroEmoji.setText(selectedEmoji);
        etCompanionName.setText(profile.companionName);
        etUserName.setText(profile.userPreferredName);
        etPersonalizationNotes.setText(profile.personalizationNotes);

        selectPersonality(selectedPersonality);
    }

    private void selectPersonality(CompanionProfile.PersonalityType type) {
        selectedPersonality = type;

        // Update card visual backgrounds
        cardChill.setBackgroundResource(type == CompanionProfile.PersonalityType.CHILL ? R.drawable.bg_card_selected : R.drawable.bg_card_unselected);
        cardFunny.setBackgroundResource(type == CompanionProfile.PersonalityType.FUNNY ? R.drawable.bg_card_selected : R.drawable.bg_card_unselected);
        cardSavage.setBackgroundResource(type == CompanionProfile.PersonalityType.SAVAGE ? R.drawable.bg_card_selected : R.drawable.bg_card_unselected);
        cardWise.setBackgroundResource(type == CompanionProfile.PersonalityType.WISE ? R.drawable.bg_card_selected : R.drawable.bg_card_unselected);
        cardSupportive.setBackgroundResource(type == CompanionProfile.PersonalityType.SUPPORTIVE ? R.drawable.bg_card_selected : R.drawable.bg_card_unselected);

        updateTaglinePreview();
    }

    private void updateTaglinePreview() {
        String name = etCompanionName.getText().toString().trim();
        if (name.isEmpty()) name = CompanionProfile.DEFAULT_NAME;
        tvTagline.setText("\"" + selectedPersonality.tagline + "\"");
    }

    private void openFullEmojiPicker() {
        EmojiPickerBottomSheet bottomSheet = EmojiPickerBottomSheet.newInstance(emoji -> {
            selectedEmoji = emoji;
            tvHeroEmoji.setText(selectedEmoji);
        });
        bottomSheet.show(getSupportFragmentManager(), "EmojiPickerBottomSheet");
    }

    private void resetToDefaults() {
        selectedEmoji = CompanionProfile.DEFAULT_EMOJI;
        tvHeroEmoji.setText(selectedEmoji);
        etCompanionName.setText(CompanionProfile.DEFAULT_NAME);
        etUserName.setText(AuthManager.getInstance(this).getNickname());
        etPersonalizationNotes.setText("");
        selectPersonality(CompanionProfile.PersonalityType.CHILL);
        Toast.makeText(this, "Reset to default friend profile", Toast.LENGTH_SHORT).show();
    }

    private void saveProfile() {
        String name = etCompanionName.getText().toString().trim();
        if (name.isEmpty()) name = CompanionProfile.DEFAULT_NAME;

        String userName = etUserName.getText().toString().trim();
        if (userName.isEmpty()) userName = AuthManager.getInstance(this).getNickname();

        String notes = etPersonalizationNotes.getText().toString().trim();

        Set<String> humorPrefs = new HashSet<>();
        if (selectedPersonality == CompanionProfile.PersonalityType.SAVAGE) {
            humorPrefs.add(CompanionProfile.HUMOR_SAVAGE);
            humorPrefs.add(CompanionProfile.HUMOR_SARCASTIC);
        } else if (selectedPersonality == CompanionProfile.PersonalityType.WISE) {
            humorPrefs.add(CompanionProfile.HUMOR_LIGHT);
        } else {
            humorPrefs.add(CompanionProfile.HUMOR_MEMES);
            humorPrefs.add(CompanionProfile.HUMOR_GEN_Z);
            humorPrefs.add(CompanionProfile.HUMOR_LIGHT);
        }

        CompanionProfile profile = new CompanionProfile(
                name,
                selectedEmoji,
                selectedPersonality,
                humorPrefs,
                userName,
                notes
        );

        AuthManager.getInstance(this).saveCompanionProfile(profile);

        Toast.makeText(this, name + " " + selectedEmoji + " profile saved!", Toast.LENGTH_SHORT).show();
        finish();
    }
}
