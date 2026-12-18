package com.compactkeys.ime;

import android.graphics.RectF;
import java.util.Locale;

public final class KeyModel {
    public static final int TYPE_CHAR = 0;
    public static final int TYPE_SHIFT = 1;
    public static final int TYPE_BACKSPACE = 2;
    public static final int TYPE_MODE_NUM = 3;
    public static final int TYPE_MODE_SYM = 4;
    public static final int TYPE_MODE_ABC = 5;
    public static final int TYPE_EMOJI = 6;
    public static final int TYPE_SPACE = 7;
    public static final int TYPE_ENTER = 8;
    public static final int TYPE_GLOBE = 9;
    public static final int TYPE_HIDE = 10;

    public final String label;
    public final String shiftLabel;
    public final int type;
    public final boolean isSpecialBg;
    public final RectF bounds = new RectF();
    public final RectF hitBounds = new RectF();

    public KeyModel(String label, String shiftLabel, int type, boolean isSpecialBg) {
        this.label = label;
        this.shiftLabel = shiftLabel;
        this.type = type;
        this.isSpecialBg = isSpecialBg;
    }

    public static KeyModel letter(String lower, Locale locale) {
        String upper = lower.toUpperCase(locale);
        return new KeyModel(lower, upper, TYPE_CHAR, false);
    }

    public static KeyModel symbol(String ch) {
        return new KeyModel(ch, ch, TYPE_CHAR, false);
    }

    public static KeyModel action(String label, int type) {
        return new KeyModel(label, label, type, true);
    }

    public String displayLabel(boolean shifted) {
        return (type == TYPE_CHAR) ? (shifted ? shiftLabel : label) : label;
    }

    public boolean showsPopup() {
        return type == TYPE_CHAR;
    }
}
