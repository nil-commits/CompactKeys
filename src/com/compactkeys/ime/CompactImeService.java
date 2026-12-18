package com.compactkeys.ime;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public final class CompactImeService extends InputMethodService
        implements CompactKeyboardView.Listener, EmojiPanelView.Listener,
                   SharedPreferences.OnSharedPreferenceChangeListener {

    private Prefs prefs;
    private WordPredictor predictor;

    private LinearLayout rootLayout;
    private LinearLayout suggestionBar;
    private final TextView[] suggestionSlots = new TextView[3];
    private final View[] suggestionDividers = new View[2];
    private CompactKeyboardView keyboardView;
    private EmojiPanelView emojiPanelView;

    private EditorInfo lastEditorInfo;
    private boolean emojiVisible = false;
    private boolean isPasswordField = false;
    private boolean isNoSuggestionsField = false;
    private boolean isNumericField = false;
    private int currentImeAction = EditorInfo.IME_ACTION_UNSPECIFIED;
    private long lastSpaceTimeMs = 0L;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new Prefs(this);
        predictor = new WordPredictor();
        prefs.raw().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onDestroy() {
        if (prefs != null) {
            prefs.raw().unregisterOnSharedPreferenceChangeListener(this);
        }
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottomInset = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                bottomInset = insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
            }
            v.setPadding(0, 0, 0, bottomInset);
            return insets;
        });

        suggestionBar = buildSuggestionBar();
        rootLayout.addView(suggestionBar, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(38)
        ));

        keyboardView = new CompactKeyboardView(this, prefs);
        keyboardView.setListener(this);
        rootLayout.addView(keyboardView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        emojiPanelView = new EmojiPanelView(this, prefs, this);
        emojiPanelView.setVisibility(View.GONE);
        rootLayout.addView(emojiPanelView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        applyThemeAll();
        updateSuggestionBarVisibility();
        return rootLayout;
    }

    private LinearLayout buildSuggestionBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4), dp(4), dp(4), dp(2));

        for (int i = 0; i < 3; i++) {
            final int slot = i;
            TextView tv = new TextView(this);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(15f);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(dp(6), 0, dp(6), 0);
            tv.setOnClickListener(v -> onSuggestionClicked(slot));
            suggestionSlots[i] = tv;
            bar.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

            if (i < 2) {
                View div = new View(this);
                bar.addView(div, new LinearLayout.LayoutParams(dp(1), dp(18)));
                suggestionDividers[i] = div;
            }
        }
        return bar;
    }

    private boolean isSystemDark() {
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    private void applyThemeAll() {
        if (keyboardView == null) return;
        keyboardView.reloadPreferences(isSystemDark());
        int bg = keyboardView.getBackgroundThemeColor();
        boolean dark = keyboardView.isDarkTheme();

        rootLayout.setBackgroundColor(bg);
        suggestionBar.setBackgroundColor(bg);
        int fg = dark ? 0xFFF2F2F7 : 0xFF1C1C1E;
        int divColor = dark ? 0x26FFFFFF : 0x22000000;
        for (TextView tv : suggestionSlots) {
            if (tv != null) tv.setTextColor(fg);
        }
        for (View div : suggestionDividers) {
            if (div != null) div.setBackgroundColor(divColor);
        }
        if (emojiPanelView != null) {
            emojiPanelView.applyTheme(dark, bg);
        }

        Window win = getWindow() != null ? getWindow().getWindow() : null;
        if (win != null) {
            win.setNavigationBarColor(bg);
        }
        if (lastEditorInfo != null) {
            configureEnterKey(lastEditorInfo);
        }
    }

    private void updateSuggestionBarVisibility() {
        if (suggestionBar == null) return;
        boolean show = prefs.suggestionsEnabled() && !isPasswordField && !isNoSuggestionsField && !emojiVisible;
        suggestionBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onCurrentInputMethodSubtypeChanged(InputMethodSubtype newSubtype) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype);
        if (newSubtype != null && !TextUtils.isEmpty(newSubtype.getLocale())) {
            String loc = newSubtype.getLocale();
            prefs.setActiveLanguageId(loc);
            if (keyboardView != null) {
                keyboardView.setLanguage(Layouts.get(loc));
                if (lastEditorInfo != null) configureEnterKey(lastEditorInfo);
                refreshSuggestions();
            }
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        lastEditorInfo = info;
        emojiVisible = false;
        if (keyboardView != null) keyboardView.setVisibility(View.VISIBLE);
        if (emojiPanelView != null) emojiPanelView.setVisibility(View.GONE);

        int inputClass = info.inputType & InputType.TYPE_MASK_CLASS;
        int variation = info.inputType & InputType.TYPE_MASK_VARIATION;

        isPasswordField = (inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )) || (inputClass == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        isNoSuggestionsField = (inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            (info.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        ));

        isNumericField = (inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE);

        applyThemeAll();
        configureEnterKey(info);

        if (keyboardView != null) {
            keyboardView.setLayer(isNumericField ? Layouts.LAYER_NUM : Layouts.LAYER_ABC);
            updateAutoShift();
        }
        updateSuggestionBarVisibility();
        refreshSuggestions();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyThemeAll();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        applyThemeAll();
        updateSuggestionBarVisibility();
    }

    private void configureEnterKey(EditorInfo info) {
        if (keyboardView == null) return;
        LanguageLayout lang = keyboardView.getLanguage();
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean noEnterAction = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        currentImeAction = noEnterAction ? EditorInfo.IME_ACTION_NONE : action;

        String label = "↵";
        boolean highlight = false;
        switch (currentImeAction) {
            case EditorInfo.IME_ACTION_SEARCH: label = lang.searchLabel; highlight = true; break;
            case EditorInfo.IME_ACTION_SEND:   label = lang.sendLabel;   highlight = true; break;
            case EditorInfo.IME_ACTION_GO:     label = lang.goLabel;     highlight = true; break;
            case EditorInfo.IME_ACTION_NEXT:   label = lang.nextLabel;   highlight = false; break;
            case EditorInfo.IME_ACTION_DONE:   label = lang.doneLabel;   highlight = true; break;
            default:                           label = "↵";              highlight = false; break;
        }
        keyboardView.setEnterAction(label, highlight);
    }

    private void updateAutoShift() {
        if (keyboardView == null || keyboardView.getLayer() != Layouts.LAYER_ABC) return;
        if (keyboardView.getShiftState() == CompactKeyboardView.SHIFT_CAPS) return;
        if (!prefs.autoCapEnabled() || isPasswordField || isNoSuggestionsField) {
            keyboardView.setShiftState(CompactKeyboardView.SHIFT_OFF);
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(3, 0);
        if (before == null || before.length() == 0) {
            keyboardView.setShiftState(CompactKeyboardView.SHIFT_ONCE);
            return;
        }
        String s = before.toString();
        char last = s.charAt(s.length() - 1);
        if (last == '\n') {
            keyboardView.setShiftState(CompactKeyboardView.SHIFT_ONCE);
            return;
        }
        if (s.length() >= 2 && last == ' ') {
            char prev = s.charAt(s.length() - 2);
            if (prev == '.' || prev == '!' || prev == '?') {
                keyboardView.setShiftState(CompactKeyboardView.SHIFT_ONCE);
                return;
            }
        }
        keyboardView.setShiftState(CompactKeyboardView.SHIFT_OFF);
    }

    private String getCurrentWordPrefix() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return "";
        CharSequence before = ic.getTextBeforeCursor(32, 0);
        if (before == null || before.length() == 0) return "";
        int i = before.length() - 1;
        while (i >= 0 && Character.isLetter(before.charAt(i))) i--;
        return before.subSequence(i + 1, before.length()).toString();
    }

    private void refreshSuggestions() {
        if (suggestionBar == null || suggestionBar.getVisibility() != View.VISIBLE || keyboardView == null) return;
        String prefix = getCurrentWordPrefix();
        List<String> list = predictor.suggest(prefix, keyboardView.getLanguage(), 3);
        for (int i = 0; i < 3; i++) {
            suggestionSlots[i].setText(i < list.size() ? list.get(i) : "");
        }
    }

    private void onSuggestionClicked(int slot) {
        CharSequence chosen = suggestionSlots[slot].getText();
        if (TextUtils.isEmpty(chosen)) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String prefix = getCurrentWordPrefix();
        if (!prefix.isEmpty()) ic.deleteSurroundingText(prefix.length(), 0);
        ic.commitText(chosen.toString() + " ", 1);
        lastSpaceTimeMs = System.currentTimeMillis();
        updateAutoShift();
        refreshSuggestions();
    }

    @Override
    public void onChar(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(text, 1);
        lastSpaceTimeMs = 0L;
        if (keyboardView.getShiftState() == CompactKeyboardView.SHIFT_ONCE) {
            keyboardView.setShiftState(CompactKeyboardView.SHIFT_OFF);
        }
        refreshSuggestions();
    }

    @Override
    public void onShiftTap() {
        keyboardView.setShiftState(
            keyboardView.getShiftState() == CompactKeyboardView.SHIFT_OFF
                ? CompactKeyboardView.SHIFT_ONCE
                : CompactKeyboardView.SHIFT_OFF
        );
    }

    @Override
    public void onShiftDoubleTap() {
        keyboardView.setShiftState(CompactKeyboardView.SHIFT_CAPS);
    }

    @Override
    public void onBackspace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence selected = ic.getSelectedText(0);
        if (!TextUtils.isEmpty(selected)) {
            ic.commitText("", 1);
        } else {
            CharSequence before = ic.getTextBeforeCursor(2, 0);
            if (before != null && before.length() == 2
                    && Character.isLowSurrogate(before.charAt(1))
                    && Character.isHighSurrogate(before.charAt(0))) {
                ic.deleteSurroundingText(2, 0);
            } else {
                ic.deleteSurroundingText(1, 0);
            }
        }
        lastSpaceTimeMs = 0L;
        updateAutoShift();
        refreshSuggestions();
    }

    @Override
    public void onBackspaceWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(40, 0);
        if (before == null || before.length() == 0) return;
        int len = before.length();
        int i = len - 1;
        while (i >= 0 && Character.isWhitespace(before.charAt(i))) i--;
        while (i >= 0 && !Character.isWhitespace(before.charAt(i))) i--;
        int del = len - (i + 1);
        if (del > 0) ic.deleteSurroundingText(del, 0);
        updateAutoShift();
        refreshSuggestions();
    }

    @Override
    public void onModeChange(int newLayer) {
        if (keyboardView != null) {
            keyboardView.setLayer(newLayer);
            if (newLayer == Layouts.LAYER_ABC) updateAutoShift();
        }
    }

    @Override
    public void onEmojiToggle() {
        emojiVisible = !emojiVisible;
        if (keyboardView != null) keyboardView.setVisibility(emojiVisible ? View.GONE : View.VISIBLE);
        if (emojiPanelView != null) emojiPanelView.setVisibility(emojiVisible ? View.VISIBLE : View.GONE);
        updateSuggestionBarVisibility();
    }

    @Override
    public void onSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = System.currentTimeMillis();

        if (prefs.doubleSpacePeriodEnabled() && !isPasswordField && !isNoSuggestionsField && (now - lastSpaceTimeMs) < 380) {
            CharSequence before = ic.getTextBeforeCursor(3, 0);
            if (before != null && before.length() >= 2 && before.charAt(before.length() - 1) == ' ') {
                char prev = before.charAt(before.length() - 2);
                if (Character.isLetterOrDigit(prev)) {
                    ic.deleteSurroundingText(1, 0);
                    ic.commitText(". ", 1);
                    lastSpaceTimeMs = 0L;
                    if (!isNumericField && keyboardView.getLayer() != Layouts.LAYER_ABC) {
                        keyboardView.setLayer(Layouts.LAYER_ABC);
                    }
                    updateAutoShift();
                    refreshSuggestions();
                    return;
                }
            }
        }

        ic.commitText(" ", 1);
        lastSpaceTimeMs = now;
        if (!isNumericField && keyboardView.getLayer() != Layouts.LAYER_ABC) {
            keyboardView.setLayer(Layouts.LAYER_ABC);
        }
        updateAutoShift();
        refreshSuggestions();
    }

    @Override
    public void onEnter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (currentImeAction != EditorInfo.IME_ACTION_NONE && currentImeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (!ic.performEditorAction(currentImeAction)) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
            }
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }
        lastSpaceTimeMs = 0L;
        updateAutoShift();
        refreshSuggestions();
    }

    @Override
    public void onGlobeTap() {
        List<String> enabled = prefs.enabledLanguages();
        if (enabled.size() > 1) {
            String nextId = prefs.cycleNextLanguage();
            keyboardView.setLanguage(Layouts.get(nextId));
            if (lastEditorInfo != null) configureEnterKey(lastEditorInfo);
            updateAutoShift();
            refreshSuggestions();
        } else {
            onGlobeLongPress();
        }
    }

    @Override
    public void onGlobeLongPress() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }

    @Override
    public void onHide() {
        requestHideSelf(0);
    }

    @Override
    public void onCursorMove(int delta) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || delta == 0) return;
        ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
        if (et != null && et.text != null) {
            int pos = et.selectionEnd;
            int target = Math.max(0, Math.min(et.text.length(), pos + delta));
            ic.setSelection(target, target);
        } else {
            int keyCode = delta > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
            int count = Math.min(Math.abs(delta), 6);
            for (int i = 0; i < count; i++) sendDownUpKeyEvents(keyCode);
        }
        refreshSuggestions();
    }

    @Override
    public void onEmojiSelected(String emoji) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(emoji, 1);
    }

    @Override
    public void onClose() { onEmojiToggle(); }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
