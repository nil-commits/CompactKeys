package com.compactkeys.ime;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class EmojiPanelView extends LinearLayout {

    public interface Listener {
        void onEmojiSelected(String emoji);
        void onBackspace();
        void onClose();
    }

    private static final String[] TAB_ICONS = {"😀", "👋", "❤️", "🐶", "🍕", "⚽", "💡", "✅"};

    private static final String[][] CATEGORIES = {
        {
            "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩",
            "😘","😗","😚","😙","🥲","😋","😛","😜","🤪","😝","🤑","🤗","🤭","🤫","🤔","🫡",
            "🤐","🤨","😐","😑","😶","😏","😒","🙄","😬","😮‍💨","🤥","😌","😔","😪","🤤","😴",
            "😷","🤒","🤕","🤢","🤮","🤧","🥵","🥶","🥴","😵","🤯","🤠","🥳","🥸","😎","🤓",
            "🧐","😕","🫤","😟","🙁","☹️","😮","😯","😲","😳","🥺","🥹","😦","😧","😨","😰",
            "😥","😢","😭","😱","😖","😣","😞","😓","😩","😫","🥱","😤","😡","😠","🤬","😈"
        },
        {
            "👋","🤚","🖐️","✋","🖖","👌","🤌","🤏","✌️","🤞","🫰","🤟","🤘","🤙","👈","👉",
            "👆","🖕","👇","☝️","🫵","👍","👎","✊","👊","🤛","🤜","👏","🙌","🫶","👐","🤲",
            "🤝","🙏","✍️","💅","💪","🦾","👀","👁️","🧠","🗣️","👤","👥","🫂","🔥","✨","💯"
        },
        {
            "❤️","🩷","🧡","💛","💚","💙","🩵","💜","🤎","🖤","🩶","🤍","💔","❤️‍🔥","❤️‍🩹","❣️",
            "💕","💞","💓","💗","💖","💘","💝","💟","☮️","✝️","☪️","🕉️","☸️","✡️","🔯","🌹",
            "🥀","🌺","🌸","💐","🌷","🌻","💋","💌","💍","💎","🎉","🎊","🎈","🎁","🥂","🍾"
        },
        {
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐻‍❄️","🐨","🐯","🦁","🐮","🐷","🐸","🐵",
            "🙈","🙉","🙊","🐔","🐧","🐦","🦆","🦅","🦉","🦇","🐺","🐗","🐴","🦄","🐝","🦋",
            "🐌","🐞","🐢","🐍","🦎","🦖","🦕","🐙","🦑","🐬","🐳","🦈","🌍","🌙","☀️","⭐",
            "🌈","☁️","🌧️","⛈️","❄️","⚡","🌊","🌲","🌳","🌴","🌵","🍀"
        },
        {
            "🍏","🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🫐","🍒","🍑","🥭","🍍","🥥","🥝",
            "🍅","🥑","🥦","🥒","🌶️","🌽","🥕","🧄","🧅","🥔","🍞","🥐","🥖","🥨","🧀","🥚",
            "🍳","🥞","🧇","🥓","🥩","🍗","🍖","🌭","🍔","🍟","🍕","🥪","🌮","🌯","🥗","🍝",
            "🍜","🍲","🍛","🍣","🍱","🥟","🍦","🍰","🎂","🧁","🍫","🍿","☕","🍵","🍺","🍷"
        },
        {
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🏓","🏸","🏒","🥊","🥋","⛳",
            "⛸️","🎿","🛷","🛹","🛼","🎯","🎮","🕹️","🎲","🧩","♟️","🎭","🎨","🎬","🎤","🎧",
            "🎼","🎹","🥁","🎸","🎻","🎺","🚗","🚕","🚌","🚆","✈️","🚀","🛸","⛵","🚲","🏍️"
        },
        {
            "⌚","📱","💻","⌨️","🖥️","🖨️","🖱️","📷","📸","📹","🎥","📞","☎️","📺","📻","🧭",
            "⏰","⏳","🔋","🔌","💡","🔦","🕯️","💸","💵","💶","💷","💳","💰","📦","✉️","📧",
            "📝","📁","📅","📌","📎","✂️","🔒","🔓","🔑","🔨","🔧","⚙️","🧪","💊","🩺","🏠"
        },
        {
            "✅","☑️","✔️","❌","❎","➕","➖","✖️","➗","♾️","‼️","⁉️","❓","❔","❕","❗",
            "⭕","🛑","⛔","🚫","💯","💢","♨️","🚷","⚠️","🚸","🔱","⚜️","🔰","♻️","❇️","✳️",
            "⬆️","↗️","➡️","↘️","⬇️","↙️","⬅️","↖️","↕️","↔️","↩️","↪️","🔄","🎵","🎶","©️"
        }
    };

    private final Prefs prefs;
    private final Listener listener;
    private final GridLayout grid;
    private final LinearLayout tabBar;
    private final TextView[] tabViews = new TextView[TAB_ICONS.length];
    private final ScrollView scrollView;
    private int currentTab = 0;
    private boolean darkMode = true;

    public EmojiPanelView(Context context, Prefs prefs, Listener listener) {
        super(context);
        this.prefs = prefs;
        this.listener = listener;
        setOrientation(VERTICAL);

        scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);

        grid = new GridLayout(context);
        grid.setColumnCount(8);
        int pad = dp(6);
        grid.setPadding(pad, pad, pad, pad);
        scrollView.addView(grid, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, dp(224)));

        tabBar = new LinearLayout(context);
        tabBar.setOrientation(HORIZONTAL);
        tabBar.setGravity(Gravity.CENTER_VERTICAL);
        tabBar.setPadding(dp(6), dp(4), dp(6), dp(6));

        TextView abcBtn = makeActionBtn(context, "ABC");
        abcBtn.setOnClickListener(v -> { haptic(); listener.onClose(); });
        tabBar.addView(abcBtn, new LayoutParams(dp(48), dp(36)));

        for (int i = 0; i < TAB_ICONS.length; i++) {
            final int idx = i;
            TextView tv = new TextView(context);
            tv.setText(TAB_ICONS[i]);
            tv.setTextSize(17f);
            tv.setGravity(Gravity.CENTER);
            tv.setOnClickListener(v -> { haptic(); selectTab(idx); });
            tabViews[i] = tv;
            tabBar.addView(tv, new LayoutParams(0, dp(36), 1f));
        }

        TextView bsBtn = makeActionBtn(context, "⌫");
        bsBtn.setOnClickListener(v -> { haptic(); listener.onBackspace(); });
        tabBar.addView(bsBtn, new LayoutParams(dp(44), dp(36)));

        addView(tabBar, new LayoutParams(LayoutParams.MATCH_PARENT, dp(46)));

        applyTheme(true, 0xFF1C1C1E);
        selectTab(0);
    }

    private TextView makeActionBtn(Context ctx, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(14f);
        tv.setGravity(Gravity.CENTER);
        return tv;
    }

    public void applyTheme(boolean dark, int bgColor) {
        this.darkMode = dark;
        setBackgroundColor(bgColor);
        int fg = dark ? Color.WHITE : Color.BLACK;
        boolean isOled = (bgColor == 0xFF000000);
        int btnBg = isOled ? 0xFF000000 : (dark ? 0xFF2E2E30 : 0xFFADB3BE);

        for (int i = 0; i < tabBar.getChildCount(); i++) {
            View child = tabBar.getChildAt(i);
            if (child instanceof TextView && (i == 0 || i == tabBar.getChildCount() - 1)) {
                ((TextView) child).setTextColor(fg);
                GradientDrawable gd = new GradientDrawable();
                gd.setColor(btnBg);
                gd.setCornerRadius(dp(6));
                if (isOled) gd.setStroke(dp(1), 0xFF3E3E44);
                child.setBackground(gd);
            }
        }
        updateTabHighlights();
    }

    private void selectTab(int index) {
        currentTab = index;
        scrollView.scrollTo(0, 0);
        grid.removeAllViews();
        for (final String e : CATEGORIES[index]) {
            TextView tv = new TextView(getContext());
            tv.setText(e);
            tv.setTextSize(25f);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(4), 0, dp(4));
            tv.setOnClickListener(v -> { haptic(); listener.onEmojiSelected(e); });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = dp(42);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            grid.addView(tv, lp);
        }
        updateTabHighlights();
    }

    private void updateTabHighlights() {
        for (int i = 0; i < tabViews.length; i++) {
            if (i == currentTab) {
                GradientDrawable gd = new GradientDrawable();
                gd.setColor(darkMode ? 0x33FFFFFF : 0x22000000);
                gd.setCornerRadius(dp(8));
                tabViews[i].setBackground(gd);
                tabViews[i].setAlpha(1f);
            } else {
                tabViews[i].setBackground(null);
                tabViews[i].setAlpha(0.55f);
            }
        }
    }

    private void haptic() {
        if (prefs.hapticEnabled()) {
            performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            );
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
