package com.compactkeys.ime;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Prefs {
    public static final String FILE = "compactkeys_prefs";

    public static final String KEY_ENABLED_LANGS = "enabled_langs";
    public static final String KEY_ACTIVE_LANG = "active_lang";
    public static final String KEY_HEIGHT_DP = "key_height_dp";
    public static final String KEY_H_GAP_DP = "key_h_gap_dp";
    public static final String KEY_V_GAP_DP = "key_v_gap_dp";
    public static final String KEY_CHIN_DP = "key_chin_dp";
    public static final String KEY_HAPTIC = "haptic";
    public static final String KEY_POPUP = "popup";
    public static final String KEY_AUTO_CAP = "auto_cap";
    public static final String KEY_DOUBLE_SPACE_PERIOD = "double_space_period";
    public static final String KEY_SUGGESTIONS = "suggestions";
    public static final String KEY_SHOW_PERIOD = "show_period";
    public static final String KEY_THEME = "theme"; // 0=Auto Grey, 1=Dark Grey, 2=Light Grey, 3=OLED Black

    public static final int DEFAULT_HEIGHT_DP = 43;
    public static final float DEFAULT_H_GAP_DP = 4.6f;
    public static final float DEFAULT_V_GAP_DP = 10.5f;
    public static final int DEFAULT_CHIN_DP = 28;
    public static final int DEFAULT_THEME = 0; // Classic Grey (follows Dark/Light mode)

    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() {
        return sp;
    }

    public List<String> enabledLanguages() {
        String raw = sp.getString(KEY_ENABLED_LANGS, "de_DE,en_US");
        List<String> out = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String s : raw.split(",")) {
                String t = s.trim();
                if (!t.isEmpty() && !out.contains(t)) {
                    out.add(t);
                }
            }
        }
        if (out.isEmpty()) {
            out.addAll(Arrays.asList("de_DE", "en_US"));
        }
        return out;
    }

    public void setEnabledLanguages(List<String> langs) {
        if (langs == null || langs.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < langs.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(langs.get(i));
        }
        String active = activeLanguageId();
        SharedPreferences.Editor ed = sp.edit().putString(KEY_ENABLED_LANGS, sb.toString());
        if (!langs.contains(active)) {
            ed.putString(KEY_ACTIVE_LANG, langs.get(0));
        }
        ed.apply();
    }

    public String activeLanguageId() {
        String id = sp.getString(KEY_ACTIVE_LANG, "de_DE");
        List<String> enabled = enabledLanguages();
        if (!enabled.contains(id)) {
            return enabled.get(0);
        }
        return id;
    }

    public void setActiveLanguageId(String id) {
        sp.edit().putString(KEY_ACTIVE_LANG, id).apply();
    }

    public String cycleNextLanguage() {
        List<String> enabled = enabledLanguages();
        if (enabled.size() <= 1) return enabled.get(0);
        String cur = activeLanguageId();
        int idx = enabled.indexOf(cur);
        String next = enabled.get((idx + 1) % enabled.size());
        setActiveLanguageId(next);
        return next;
    }

    public int keyHeightDp() { return sp.getInt(KEY_HEIGHT_DP, DEFAULT_HEIGHT_DP); }
    public float keyHGapDp() { return sp.getFloat(KEY_H_GAP_DP, DEFAULT_H_GAP_DP); }
    public float keyVGapDp() { return sp.getFloat(KEY_V_GAP_DP, DEFAULT_V_GAP_DP); }
    public int chinHeightDp() { return sp.getInt(KEY_CHIN_DP, DEFAULT_CHIN_DP); }
    public boolean hapticEnabled() { return sp.getBoolean(KEY_HAPTIC, true); }
    public boolean popupEnabled() { return sp.getBoolean(KEY_POPUP, true); }
    public boolean autoCapEnabled() { return sp.getBoolean(KEY_AUTO_CAP, true); }
    public boolean doubleSpacePeriodEnabled() { return sp.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true); }
    public boolean suggestionsEnabled() { return sp.getBoolean(KEY_SUGGESTIONS, true); }
    public boolean showPeriodKey() { return sp.getBoolean(KEY_SHOW_PERIOD, false); }
    public int themeMode() { return sp.getInt(KEY_THEME, DEFAULT_THEME); }

    public void resetDefaults() {
        sp.edit()
            .putString(KEY_ENABLED_LANGS, "de_DE,en_US")
            .putString(KEY_ACTIVE_LANG, "de_DE")
            .putInt(KEY_HEIGHT_DP, DEFAULT_HEIGHT_DP)
            .putFloat(KEY_H_GAP_DP, DEFAULT_H_GAP_DP)
            .putFloat(KEY_V_GAP_DP, DEFAULT_V_GAP_DP)
            .putInt(KEY_CHIN_DP, DEFAULT_CHIN_DP)
            .putBoolean(KEY_HAPTIC, true)
            .putBoolean(KEY_POPUP, true)
            .putBoolean(KEY_AUTO_CAP, true)
            .putBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
            .putBoolean(KEY_SUGGESTIONS, true)
            .putBoolean(KEY_SHOW_PERIOD, false)
            .putInt(KEY_THEME, DEFAULT_THEME)
            .apply();
    }
}
