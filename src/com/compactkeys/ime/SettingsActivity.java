package com.compactkeys.ime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SettingsActivity extends Activity {

    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF141416);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        final int p = dp(18);
        root.setPadding(p, dp(42), p, dp(36));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(p, Math.max(dp(18), sys.top + dp(14)), p, Math.max(dp(24), sys.bottom + dp(16)));
            }
            return insets;
        });
        scroll.addView(root, new ScrollView.LayoutParams(
            ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(this);
        title.setText("CompactKeys");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Compact narrow-key keyboard with classic grey themes · Multi-language (DE, EN, FR, ES, IT, NL, PT, PL, TR, SV, RU)");
        sub.setTextColor(0xFFA0A0A8);
        sub.setTextSize(13.5f);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        // Quick actions
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button enableBtn = makePillButton("Manage Keyboards", true);
        enableBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        Button pickBtn = makePillButton("Select Keyboard", false);
        pickBtn.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(42), 1f);
        b1.setMargins(0, 0, dp(8), 0);
        btnRow.addView(enableBtn, b1);
        btnRow.addView(pickBtn, new LinearLayout.LayoutParams(0, dp(42), 1f));
        root.addView(btnRow);

        // Test box
        addSectionHeader(root, "TEST AREA");
        EditText testBox = new EditText(this);
        testBox.setHint("Type here to test layouts (tap 🌐 to switch languages)...");
        testBox.setHintTextColor(0xFF7A7A82);
        testBox.setTextColor(Color.WHITE);
        testBox.setTextSize(16f);
        testBox.setMinLines(2);
        testBox.setGravity(Gravity.TOP | Gravity.START);
        testBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(0xFF1E1E22);
        boxBg.setCornerRadius(dp(12));
        boxBg.setStroke(dp(1), 0xFF34343B);
        testBox.setBackground(boxBg);
        root.addView(testBox, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        // Languages checklist
        addSectionHeader(root, "LANGUAGES (TAP 🌐 ON KEYBOARD TO CYCLE)");
        LinearLayout langCard = makeCard();
        final List<String> enabled = new ArrayList<>(prefs.enabledLanguages());
        for (final LanguageLayout lang : Layouts.allLanguages()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(4), 0, dp(4));

            CheckBox cb = new CheckBox(this);
            cb.setText("  " + lang.displayName);
            cb.setTextColor(Color.WHITE);
            cb.setTextSize(14.5f);
            cb.setChecked(enabled.contains(lang.id));
            cb.setOnCheckedChangeListener((btn, isChecked) -> {
                if (isChecked) {
                    if (!enabled.contains(lang.id)) enabled.add(lang.id);
                    prefs.setEnabledLanguages(enabled);
                } else {
                    if (enabled.size() <= 1) {
                        btn.setChecked(true);
                        Toast.makeText(this, "Keep at least one language enabled", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    enabled.remove(lang.id);
                    prefs.setEnabledLanguages(enabled);
                }
            });

            TextView useBtn = new TextView(this);
            useBtn.setText(lang.id.equals(prefs.activeLanguageId()) ? "Active" : "Use");
            useBtn.setTextColor(lang.id.equals(prefs.activeLanguageId()) ? 0xFF0A84FF : 0xFF8E8E96);
            useBtn.setTextSize(13f);
            useBtn.setPadding(dp(12), dp(6), dp(4), dp(6));
            useBtn.setOnClickListener(v -> {
                if (!enabled.contains(lang.id)) {
                    enabled.add(lang.id);
                    prefs.setEnabledLanguages(enabled);
                }
                prefs.setActiveLanguageId(lang.id);
                recreate();
            });

            row.addView(cb, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(useBtn);
            langCard.addView(row);
        }
        root.addView(langCard);

        // Theme selector (Classic Grey default)
        addSectionHeader(root, "APPEARANCE");
        LinearLayout themeCard = makeCard();
        String[] themeNames = {"Auto Grey", "Dark Grey", "Light Grey", "OLED"};
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button[] themeBtns = new Button[themeNames.length];
        for (int i = 0; i < themeNames.length; i++) {
            final int idx = i;
            Button tb = makePillButton(themeNames[i], prefs.themeMode() == idx);
            tb.setTextSize(12f);
            tb.setOnClickListener(v -> {
                prefs.raw().edit().putInt(Prefs.KEY_THEME, idx).apply();
                for (int j = 0; j < themeBtns.length; j++) {
                    stylePillButton(themeBtns[j], j == idx);
                }
            });
            themeBtns[i] = tb;
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            tlp.setMargins(i == 0 ? 0 : dp(5), 0, 0, 0);
            themeRow.addView(tb, tlp);
        }
        themeCard.addView(themeRow);
        root.addView(themeCard);

        // Key sizing
        addSectionHeader(root, "KEY DIMENSIONS & SPACING");
        LinearLayout sizeCard = makeCard();
        addIntSlider(sizeCard, "Key Height", "dp", 36, 54, prefs.keyHeightDp(), v ->
            prefs.raw().edit().putInt(Prefs.KEY_HEIGHT_DP, v).apply()
        );
        addFloatSlider(sizeCard, "Horizontal Gap (Key Width)", "dp", 2.0f, 8.0f, prefs.keyHGapDp(), v ->
            prefs.raw().edit().putFloat(Prefs.KEY_H_GAP_DP, v).apply()
        );
        addFloatSlider(sizeCard, "Vertical Row Gap", "dp", 6.0f, 15.0f, prefs.keyVGapDp(), v ->
            prefs.raw().edit().putFloat(Prefs.KEY_V_GAP_DP, v).apply()
        );
        addIntSlider(sizeCard, "Bottom Globe Chin", "dp", 0, 48, prefs.chinHeightDp(), v ->
            prefs.raw().edit().putInt(Prefs.KEY_CHIN_DP, v).apply()
        );
        root.addView(sizeCard);

        // Behavior toggles
        addSectionHeader(root, "TYPING & BEHAVIOR");
        LinearLayout optCard = makeCard();
        addToggle(optCard, "Haptic Feedback", prefs.hapticEnabled(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_HAPTIC, b).apply()
        );
        addToggle(optCard, "Key Press Preview Popup", prefs.popupEnabled(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_POPUP, b).apply()
        );
        addToggle(optCard, "Auto-Capitalization", prefs.autoCapEnabled(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_AUTO_CAP, b).apply()
        );
        addToggle(optCard, "Double-Space for Period (. )", prefs.doubleSpacePeriodEnabled(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_DOUBLE_SPACE_PERIOD, b).apply()
        );
        addToggle(optCard, "Word Suggestion Bar", prefs.suggestionsEnabled(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_SUGGESTIONS, b).apply()
        );
        addToggle(optCard, "Dedicated Period Key next to Space", prefs.showPeriodKey(), b ->
            prefs.raw().edit().putBoolean(Prefs.KEY_SHOW_PERIOD, b).apply()
        );
        root.addView(optCard);

        Button resetBtn = makePillButton("Reset to Defaults", false);
        resetBtn.setOnClickListener(v -> {
            prefs.resetDefaults();
            recreate();
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)
        );
        rlp.setMargins(0, dp(18), 0, 0);
        root.addView(resetBtn, rlp);

        setContentView(scroll);
    }

    private void addSectionHeader(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF8E8E96);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setPadding(dp(4), dp(18), 0, dp(6));
        parent.addView(tv);
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0xFF1E1E22);
        gd.setCornerRadius(dp(14));
        gd.setStroke(dp(1), 0xFF303036);
        card.setBackground(gd);
        return card;
    }

    private Button makePillButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13.5f);
        b.setPadding(dp(8), 0, dp(8), 0);
        stylePillButton(b, primary);
        return b;
    }

    private void stylePillButton(Button b, boolean primary) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(10));
        if (primary) {
            gd.setColor(0xFF0A84FF);
            b.setTextColor(Color.WHITE);
        } else {
            gd.setColor(0xFF2E2E33);
            b.setTextColor(Color.WHITE);
        }
        b.setBackground(gd);
    }

    private interface IntConsumer { void accept(int v); }
    private interface FloatConsumer { void accept(float v); }
    private interface BoolConsumer { void accept(boolean v); }

    private void addIntSlider(LinearLayout parent, String label, String unit, int min, int max, int cur, IntConsumer onChange) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(Color.WHITE);
        l.setTextSize(14f);
        TextView val = new TextView(this);
        val.setText(cur + " " + unit);
        val.setTextColor(0xFFA0A0A8);
        val.setTextSize(13.5f);
        header.addView(l, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(val);
        parent.addView(header);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, cur - min)));
        sb.setPadding(0, dp(6), 0, dp(12));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                val.setText(v + " " + unit);
                if (fromUser) onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        parent.addView(sb);
    }

    private void addFloatSlider(LinearLayout parent, String label, String unit, float min, float max, float cur, FloatConsumer onChange) {
        int steps = Math.round((max - min) * 2f);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(Color.WHITE);
        l.setTextSize(14f);
        TextView val = new TextView(this);
        val.setText(String.format(Locale.US, "%.1f %s", cur, unit));
        val.setTextColor(0xFFA0A0A8);
        val.setTextSize(13.5f);
        header.addView(l, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(val);
        parent.addView(header);

        SeekBar sb = new SeekBar(this);
        sb.setMax(steps);
        sb.setProgress(Math.max(0, Math.min(steps, Math.round((cur - min) * 2f))));
        sb.setPadding(0, dp(6), 0, dp(12));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float v = min + progress * 0.5f;
                val.setText(String.format(Locale.US, "%.1f %s", v, unit));
                if (fromUser) onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        parent.addView(sb);
    }

    private void addToggle(LinearLayout parent, String label, boolean checked, BoolConsumer onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(Color.WHITE);
        l.setTextSize(14.5f);

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((btn, isChecked) -> onChange.accept(isChecked));

        row.addView(l, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(sw);
        parent.addView(row);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
