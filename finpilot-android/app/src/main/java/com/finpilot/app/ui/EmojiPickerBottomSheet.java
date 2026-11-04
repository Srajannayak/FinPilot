package com.finpilot.app.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Full Unicode Emoji Picker Bottom Sheet allowing users to pick companion avatars
 * from organized Unicode categories or directly type/paste any system emoji.
 */
public class EmojiPickerBottomSheet extends BottomSheetDialogFragment {

    public interface OnEmojiSelectedListener {
        void onEmojiSelected(String emoji);
    }

    private OnEmojiSelectedListener listener;
    private RecyclerView rvEmojiGrid;
    private EmojiGridAdapter adapter;
    private EditText etCustomInput;

    private static final String[] SMILEYS = {
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "🥹",
            "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗",
            "😚", "😋", "😛", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸",
            "🤩", "🥳", "😏", "😒", "😔", "🥺", "😢", "😭", "😤", "😠",
            "🤯", "🥵", "🥶", "😱", "🫡", "🤫", "🫠", "😐", "🫨", "😬",
            "🥱", "😴", "🤤", "😵", "🤐", "🤑", "🤠", "😈", "🤡", "💩",
            "👻", "💀", "👽", "🤖", "😺", "😸", "😹", "😻"
    };

    private static final String[] PEOPLE = {
            "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞",
            "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️", "👍",
            "👎", "✊", "👊", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏",
            "✍️", "💅", "🤳", "💪", "🧠", "👀", "👁️"
    };

    private static final String[] ANIMALS = {
            "🐼", "🦊", "🐱", "🐶", "🐰", "🐻", "🐨", "🐯", "🦁", "🐮",
            "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🐤", "🦆", "🦅", "🦉",
            "🐺", "🐗", "🐴", "🦄", "🐝", "🐛", "🦋", "🐌", "🐞", "🐙",
            "🦐", "🐠", "🐬", "🐳", "🦈", "🐊", "🐘", "🦏", "🐪", "🦒",
            "🦘", "🐎", "🐕", "🐈", "🌴", "🌸", "🍀", "🍁"
    };

    private static final String[] FOOD = {
            "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐",
            "🍒", "🍑", "🥭", "🍍", "🥥", "🥑", "🥦", "🌶️", "🌽", "🥕",
            "🥔", "🥐", "🍞", "🧀", "🍳", "🥞", "🥓", "🥩", "🍗", "🍔",
            "🍟", "🍕", "🥪", "🌮", "🥗", "🍝", "🍜", "🍲", "🍛", "🍣",
            "🍱", "🥟", "🍦", "🍰", "🎂", "🍫", "🍿", "🍩", "☕", "🍵",
            "🧋", "🍺", "🍻", "🥂", "🍷"
    };

    private static final String[] FINANCE = {
            "💰", "🪙", "💵", "💴", "💶", "💷", "💸", "💳", "🧾", "💹",
            "📈", "📉", "🏍️", "🛵", "🚗", "🏎️", "🚲", "🚌", "✈️", "🚀",
            "🛳️", "🏖️", "🏝️", "🏠", "🏢", "💻", "📱", "⌚", "🎧", "🎮",
            "🎯", "🏆", "🥇", "💎", "🔑", "🔒", "🎁", "🛍️"
    };

    private static final String[] SYMBOLS = {
            "🔥", "⭐", "🌟", "✨", "💯", "💚", "❤️", "🧡", "💛", "💙",
            "💜", "🖤", "🤍", "🤎", "💔", "❣️", "💕", "💞", "💓", "💗",
            "💖", "💘", "🛡️", "⚙️", "🔔", "📣", "💡", "🏷️", "📌", "📍",
            "🇮🇳", "🌐", "🚩"
    };

    public static EmojiPickerBottomSheet newInstance(OnEmojiSelectedListener listener) {
        EmojiPickerBottomSheet fragment = new EmojiPickerBottomSheet();
        fragment.listener = listener;
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_emoji_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageButton btnClose = view.findViewById(R.id.btn_close_emoji_picker);
        btnClose.setOnClickListener(v -> dismiss());

        etCustomInput = view.findViewById(R.id.et_custom_emoji_input);
        Button btnApply = view.findViewById(R.id.btn_apply_custom_emoji);

        btnApply.setOnClickListener(v -> {
            String input = etCustomInput.getText().toString().trim();
            if (isValidEmoji(input)) {
                if (listener != null) listener.onEmojiSelected(input);
                dismiss();
            } else {
                Toast.makeText(requireContext(), "Please enter a valid emoji", Toast.LENGTH_SHORT).show();
            }
        });

        rvEmojiGrid = view.findViewById(R.id.rv_emoji_grid);
        rvEmojiGrid.setLayoutManager(new GridLayoutManager(requireContext(), 7));

        adapter = new EmojiGridAdapter(new ArrayList<>(Arrays.asList(SMILEYS)), emoji -> {
            if (listener != null) listener.onEmojiSelected(emoji);
            dismiss();
        });
        rvEmojiGrid.setAdapter(adapter);

        setupTabs(view);
    }

    private void setupTabs(View root) {
        TextView tabSmileys = root.findViewById(R.id.tab_smileys);
        TextView tabPeople = root.findViewById(R.id.tab_people);
        TextView tabAnimals = root.findViewById(R.id.tab_animals);
        TextView tabFood = root.findViewById(R.id.tab_food);
        TextView tabFinance = root.findViewById(R.id.tab_finance);
        TextView tabSymbols = root.findViewById(R.id.tab_symbols);

        List<TextView> tabs = Arrays.asList(tabSmileys, tabPeople, tabAnimals, tabFood, tabFinance, tabSymbols);

        tabSmileys.setOnClickListener(v -> selectTab(tabSmileys, tabs, SMILEYS));
        tabPeople.setOnClickListener(v -> selectTab(tabPeople, tabs, PEOPLE));
        tabAnimals.setOnClickListener(v -> selectTab(tabAnimals, tabs, ANIMALS));
        tabFood.setOnClickListener(v -> selectTab(tabFood, tabs, FOOD));
        tabFinance.setOnClickListener(v -> selectTab(tabFinance, tabs, FINANCE));
        tabSymbols.setOnClickListener(v -> selectTab(tabSymbols, tabs, SYMBOLS));
    }

    private void selectTab(TextView selected, List<TextView> allTabs, String[] emojis) {
        for (TextView tab : allTabs) {
            if (tab == selected) {
                tab.setBackgroundResource(R.drawable.bg_card_selected);
                tab.setTextColor(getResources().getColor(R.color.primary_dark));
                tab.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tab.setBackgroundResource(R.drawable.bg_card_unselected);
                tab.setTextColor(getResources().getColor(R.color.text_secondary));
                tab.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
        adapter.setEmojis(new ArrayList<>(Arrays.asList(emojis)));
    }

    public static boolean isValidEmoji(String str) {
        if (str == null || str.trim().isEmpty()) return false;
        // Allows single or compound grapheme cluster emojis
        int codePoints = str.codePointCount(0, str.length());
        return codePoints >= 1 && codePoints <= 6;
    }

    private static class EmojiGridAdapter extends RecyclerView.Adapter<EmojiGridAdapter.ViewHolder> {
        private List<String> list;
        private final OnEmojiClickListener clickListener;

        interface OnEmojiClickListener {
            void onClick(String emoji);
        }

        EmojiGridAdapter(List<String> list, OnEmojiClickListener clickListener) {
            this.list = list;
            this.clickListener = clickListener;
        }

        void setEmojis(List<String> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView tv = new TextView(parent.getContext());
            int size = (int) (parent.getContext().getResources().getDisplayMetrics().density * 44);
            tv.setLayoutParams(new ViewGroup.LayoutParams(size, size));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextSize(22);
            tv.setBackgroundResource(R.drawable.bg_card_unselected);
            return new ViewHolder(tv);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String emoji = list.get(position);
            holder.tv.setText(emoji);
            holder.tv.setOnClickListener(v -> clickListener.onClick(emoji));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tv;
            ViewHolder(View itemView) {
                super(itemView);
                tv = (TextView) itemView;
            }
        }
    }
}
