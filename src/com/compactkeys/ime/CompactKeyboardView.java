package com.compactkeys.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.PopupWindow;

public final class CompactKeyboardView extends View {

    public interface Listener {
        void onChar(String text);
        void onShiftTap();
        void onShiftDoubleTap();
        void onBackspace();
        void onBackspaceWord();
        void onModeChange(int newLayer);
        void onEmojiToggle();
        void onSpace();
        void onEnter();
        void onGlobeTap();
        void onGlobeLongPress();
        void onHide();
        void onCursorMove(int delta);
    }

    public static final int SHIFT_OFF = 0;
    public static final int SHIFT_ONCE = 1;
    public static final int SHIFT_CAPS = 2;

    private final Prefs prefs;
    private Listener listener;

    private LanguageLayout language;
    private int currentLayer = Layouts.LAYER_ABC;
    private KeyModel[][] rows;
    private KeyModel globeChinKey;
    private KeyModel hideChinKey;

    private int shiftState = SHIFT_OFF;
    private String enterLabel = "↵";
    private boolean enterHighlighted = false;

    // Theme colors (Classic light and dark grey palette by default)
    private boolean darkMode = true;
    private boolean oledMode = false;
    private int bgColor;
    private int keyBg;
    private int keyPressedBg;
    private int keyShadow;
    private int specialBg;
    private int specialPressedBg;
    private int keyBorderColor;
    private int specialBorderColor;
    private int shiftActiveBg;
    private int shiftActiveFg;
    private int enterHighlightBg;
    private int enterHighlightFg;
    private int textColor;
    private int subIconColor;
    private int popupBg;
    private int popupBorder;
    private int popupHighlightBg;
    private int popupHighlightFg;

    // Paints
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint actionTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    // Touch state
    private int activePointerId = -1;
    private KeyModel pressedKey = null;
    private float downX, downY;
    private long lastShiftTapMs = 0L;

    // Spacebar trackpad cursor drag
    private boolean cursorDragActive = false;
    private float cursorAnchorX = 0f;

    // Repeating backspace
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean backspaceRepeating = false;
    private long backspaceStartMs = 0L;

    // Long press popup / globe long-press
    private boolean longPressActive = false;
    private boolean globeLongPressed = false;
    private String[] longPressOptions = null;
    private int longPressSelectedIdx = 0;
    private float accentPopupLeftInView = 0f;
    private float accentCellWidthPx = 0f;

    // Popups
    private PopupWindow previewPopup;
    private PreviewPopupView previewView;
    private PopupWindow accentPopup;
    private AccentPopupView accentView;

    private final Runnable backspaceRunnable = new Runnable() {
        @Override
        public void run() {
            if (pressedKey != null && pressedKey.type == KeyModel.TYPE_BACKSPACE && listener != null) {
                backspaceRepeating = true;
                long held = System.currentTimeMillis() - backspaceStartMs;
                if (held > 1400) {
                    listener.onBackspaceWord();
                    triggerHaptic();
                    handler.postDelayed(this, 140);
                } else {
                    listener.onBackspace();
                    triggerHaptic();
                    handler.postDelayed(this, 55);
                }
            }
        }
    };

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (pressedKey == null) return;
            if (pressedKey.type == KeyModel.TYPE_GLOBE) {
                globeLongPressed = true;
                triggerHaptic();
                if (listener != null) listener.onGlobeLongPress();
                return;
            }
            if (pressedKey.type == KeyModel.TYPE_SPACE) {
                cursorDragActive = true;
                cursorAnchorX = downX;
                triggerHaptic();
                invalidate();
                return;
            }
            if (pressedKey.type == KeyModel.TYPE_CHAR) {
                String[] opts = Layouts.longPressFor(pressedKey.label, isShifted(), language.locale);
                if (opts != null && opts.length > 0) {
                    longPressActive = true;
                    longPressOptions = opts;
                    longPressSelectedIdx = 0;
                    dismissPreviewPopup();
                    showAccentPopup(pressedKey, opts, 0);
                    triggerHaptic();
                }
            }
        }
    };

    public CompactKeyboardView(Context context, Prefs prefs) {
        super(context);
        this.prefs = prefs;
        this.language = Layouts.get(prefs.activeLanguageId());
        setHapticFeedbackEnabled(true);
        setWillNotDraw(false);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

        actionTextPaint.setTextAlign(Paint.Align.CENTER);
        actionTextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);

        iconFillPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);

        globeChinKey = KeyModel.action("🌐", KeyModel.TYPE_GLOBE);
        hideChinKey = KeyModel.action("⌨", KeyModel.TYPE_HIDE);

        rebuildLayout();
        applyTheme(true);
    }

    public void setListener(Listener listener) { this.listener = listener; }

    public void setLanguage(LanguageLayout lang) {
        this.language = lang;
        rebuildLayout();
        layoutKeys(getWidth(), getHeight());
        invalidate();
    }

    public LanguageLayout getLanguage() { return language; }

    public void setShiftState(int state) {
        if (this.shiftState != state) {
            this.shiftState = state;
            invalidate();
        }
    }

    public int getShiftState() { return shiftState; }
    public boolean isShifted() { return shiftState != SHIFT_OFF; }

    public void setLayer(int layer) {
        this.currentLayer = layer;
        rebuildLayout();
        layoutKeys(getWidth(), getHeight());
        invalidate();
    }

    public int getLayer() { return currentLayer; }

    public void setEnterAction(String label, boolean highlighted) {
        this.enterLabel = label;
        this.enterHighlighted = highlighted;
        invalidate();
    }

    public void reloadPreferences(boolean systemDark) {
        this.language = Layouts.get(prefs.activeLanguageId());
        applyTheme(systemDark);
        rebuildLayout();
        requestLayout();
        invalidate();
    }

    public void applyTheme(boolean systemDark) {
        int mode = prefs.themeMode();
        if (mode == 1) { darkMode = true; oledMode = false; }
        else if (mode == 2) { darkMode = false; oledMode = false; }
        else if (mode == 3) { darkMode = true; oledMode = true; }
        else { darkMode = systemDark; oledMode = false; }

        if (darkMode) {
            // Classic Dark Grey (or optional OLED Black)
            bgColor = oledMode ? 0xFF000000 : 0xFF1C1C1E;
            keyBg = oledMode ? 0xFF000000 : 0xFF47474A;
            keyPressedBg = oledMode ? 0xFF202024 : 0xFF6B6B70;
            keyShadow = oledMode ? 0x00000000 : 0xFF0D0D0F;
            specialBg = oledMode ? 0xFF000000 : 0xFF2E2E30;
            specialPressedBg = oledMode ? 0xFF242428 : 0xFF525257;
            keyBorderColor = oledMode ? 0xFF46464C : 0x00000000;
            specialBorderColor = oledMode ? 0xFF34343A : 0x00000000;
            shiftActiveBg = 0xFFFFFFFF;
            shiftActiveFg = 0xFF111113;
            enterHighlightBg = oledMode ? 0xFFFFFFFF : 0xFF0A84FF;
            enterHighlightFg = oledMode ? 0xFF000000 : 0xFFFFFFFF;
            textColor = 0xFFFFFFFF;
            subIconColor = 0xFFAEAEB2;
            popupBg = oledMode ? 0xFF000000 : 0xFF5A5A5E;
            popupBorder = oledMode ? 0xFFFFFFFF : 0x2EFFFFFF;
            popupHighlightBg = oledMode ? 0xFFFFFFFF : 0xFF0A84FF;
            popupHighlightFg = oledMode ? 0xFF000000 : 0xFFFFFFFF;
        } else {
            // Classic Light Grey
            bgColor = 0xFFD1D4D9;
            keyBg = 0xFFFFFFFF;
            keyPressedBg = 0xFFE5E7EC;
            keyShadow = 0xFF8A8C91;
            specialBg = 0xFFADB3BE;
            specialPressedBg = 0xFFFFFFFF;
            keyBorderColor = 0x00000000;
            specialBorderColor = 0x00000000;
            shiftActiveBg = 0xFFFFFFFF;
            shiftActiveFg = 0xFF000000;
            enterHighlightBg = 0xFF007AFF;
            enterHighlightFg = 0xFFFFFFFF;
            textColor = 0xFF000000;
            subIconColor = 0xFF50555C;
            popupBg = 0xFFFFFFFF;
            popupBorder = 0x22000000;
            popupHighlightBg = 0xFF007AFF;
            popupHighlightFg = 0xFFFFFFFF;
        }
        bgPaint.setColor(bgColor);
    }

    public int getBackgroundThemeColor() { return bgColor; }
    public boolean isDarkTheme() { return darkMode; }

    private boolean showGlobeOnRow4() {
        // Put Globe right on Row 4 when chin is collapsed and multiple languages are enabled
        return prefs.chinHeightDp() < 20 && prefs.enabledLanguages().size() > 1;
    }

    private void rebuildLayout() {
        boolean globeRow4 = showGlobeOnRow4();
        if (currentLayer == Layouts.LAYER_NUM) {
            rows = Layouts.buildNumbers(language, globeRow4);
        } else if (currentLayer == Layouts.LAYER_SYM) {
            rows = Layouts.buildSymbols(language, globeRow4);
        } else {
            rows = Layouts.buildAbc(language, prefs.showPeriodKey(), globeRow4);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        float topPad = dp(8f);
        float keyH = dp(prefs.keyHeightDp());
        float vGap = dp(prefs.keyVGapDp());
        float chin = dp(prefs.chinHeightDp());
        float bottomPad = dp(4f);
        int totalH = Math.round(topPad + 4 * keyH + 3 * vGap + chin + bottomPad);
        setMeasuredDimension(width, totalH);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutKeys(w, h);
    }

    private void layoutKeys(int width, int height) {
        if (width <= 0 || rows == null) return;

        float sidePad = dp(3.5f);
        float topPad = dp(8f);
        float keyH = dp(prefs.keyHeightDp());
        float hGap = dp(prefs.keyHGapDp());
        float vGap = dp(prefs.keyVGapDp());
        float usableW = width - 2f * sidePad;

        int baseCols = (currentLayer == Layouts.LAYER_ABC) ? language.baseColumns() : 10;
        float unitKeyW = (usableW - (baseCols - 1) * hGap) / baseCols;

        for (int r = 0; r < rows.length; r++) {
            KeyModel[] row = rows[r];
            float yTop = topPad + r * (keyH + vGap);
            float yBot = yTop + keyH;

            if (r == 0) {
                int n = row.length;
                float kw = (usableW - (n - 1) * hGap) / n;
                float x = sidePad;
                for (int i = 0; i < n; i++) {
                    row[i].bounds.set(x, yTop, x + kw, yBot);
                    x += kw + hGap;
                }
            } else if (r == 1) {
                int n = row.length;
                if (currentLayer == Layouts.LAYER_ABC && n < baseCols) {
                    // Indented 9-key middle row (English, Italian, Dutch, Polish, Portuguese)
                    float span = n * unitKeyW + (n - 1) * hGap;
                    float x = (width - span) * 0.5f;
                    for (int i = 0; i < n; i++) {
                        row[i].bounds.set(x, yTop, x + unitKeyW, yBot);
                        x += unitKeyW + hGap;
                    }
                } else {
                    float kw = (usableW - (n - 1) * hGap) / n;
                    float x = sidePad;
                    for (int i = 0; i < n; i++) {
                        row[i].bounds.set(x, yTop, x + kw, yBot);
                        x += kw + hGap;
                    }
                }
            } else if (r == 2) {
                if (currentLayer == Layouts.LAYER_ABC) {
                    int letterCount = row.length - 2;
                    float kw = unitKeyW;
                    // For 9-letter row 3 (Russian / Turkish), ensure Shift & Backspace stay comfortably tappable
                    float minActionW = dp(38f);
                    float maxLettersSpan = usableW - 2f * minActionW - 2f * hGap;
                    float desiredSpan = letterCount * kw + (letterCount - 1) * hGap;
                    if (desiredSpan > maxLettersSpan) {
                        kw = (maxLettersSpan - (letterCount - 1) * hGap) / letterCount;
                        desiredSpan = letterCount * kw + (letterCount - 1) * hGap;
                    }
                    float lettersStartX = (width - desiredSpan) * 0.5f;
                    float availEachSide = lettersStartX - sidePad;
                    float outerGap = (availEachSide > dp(52f)) ? Math.max(hGap * 2.1f, dp(10f)) : hGap;
                    float shiftRight = lettersStartX - outerGap;
                    if (shiftRight - sidePad < dp(34f)) {
                        outerGap = hGap;
                        shiftRight = lettersStartX - outerGap;
                    }
                    row[0].bounds.set(sidePad, yTop, shiftRight, yBot);

                    float x = lettersStartX;
                    for (int i = 1; i <= letterCount; i++) {
                        row[i].bounds.set(x, yTop, x + kw, yBot);
                        x += kw + hGap;
                    }

                    float bsLeft = lettersStartX + desiredSpan + outerGap;
                    row[row.length - 1].bounds.set(bsLeft, yTop, width - sidePad, yBot);
                } else {
                    float actionW = usableW * 0.132f;
                    float outerGap = hGap * 1.9f;
                    row[0].bounds.set(sidePad, yTop, sidePad + actionW, yBot);
                    row[row.length - 1].bounds.set(width - sidePad - actionW, yTop, width - sidePad, yBot);

                    int midCount = row.length - 2;
                    float midLeft = sidePad + actionW + outerGap;
                    float midRight = width - sidePad - actionW - outerGap;
                    float midW = (midRight - midLeft - (midCount - 1) * hGap) / midCount;
                    float x = midLeft;
                    for (int i = 1; i <= midCount; i++) {
                        row[i].bounds.set(x, yTop, x + midW, yBot);
                        x += midW + hGap;
                    }
                }
            } else if (r == 3) {
                float modeW = usableW * 0.145f;
                float secondW = usableW * 0.118f;
                float enterW = usableW * 0.232f;
                boolean hasPeriod = row.length == 5;
                float periodW = hasPeriod ? unitKeyW * 1.12f : 0f;
                int gaps = row.length - 1;
                float spaceW = usableW - modeW - secondW - enterW - periodW - gaps * hGap;

                float x = sidePad;
                row[0].bounds.set(x, yTop, x + modeW, yBot);
                x += modeW + hGap;
                row[1].bounds.set(x, yTop, x + secondW, yBot);
                x += secondW + hGap;
                row[2].bounds.set(x, yTop, x + spaceW, yBot);
                x += spaceW + hGap;

                if (hasPeriod) {
                    row[3].bounds.set(x, yTop, x + periodW, yBot);
                    x += periodW + hGap;
                    row[4].bounds.set(x, yTop, width - sidePad, yBot);
                } else {
                    row[3].bounds.set(x, yTop, width - sidePad, yBot);
                }
            }

            // Expand hitBounds halfway into gaps for forgiving tap targets
            float vSlop = vGap * 0.5f;
            for (int i = 0; i < row.length; i++) {
                RectF b = row[i].bounds;
                float hLeft = (i == 0) ? 0f : (row[i - 1].bounds.right + b.left) * 0.5f;
                float hRight = (i == row.length - 1) ? width : (b.right + row[i + 1].bounds.left) * 0.5f;
                row[i].hitBounds.set(hLeft, b.top - vSlop, hRight, b.bottom + vSlop);
            }
        }

        // Bottom utility chin (Globe bottom-left to cycle languages, Hide bottom-right)
        float chinH = dp(prefs.chinHeightDp());
        if (chinH >= dp(20f)) {
            float chinTop = topPad + 4 * keyH + 3 * vGap + dp(2f);
            float chinBot = Math.min(height, chinTop + chinH);
            float btnW = dp(52f);
            globeChinKey.bounds.set(dp(12f), chinTop, dp(12f) + btnW, chinBot);
            globeChinKey.hitBounds.set(0f, chinTop, dp(76f), height);
            hideChinKey.bounds.set(width - dp(12f) - btnW, chinTop, width - dp(12f), chinBot);
            hideChinKey.hitBounds.set(width - dp(76f), chinTop, width, height);
        } else {
            globeChinKey.bounds.setEmpty();
            globeChinKey.hitBounds.setEmpty();
            hideChinKey.bounds.setEmpty();
            hideChinKey.hitBounds.setEmpty();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawRect(0, 0, getWidth(), getHeight(), bgPaint);
        if (rows == null) return;

        float radius = dp(5.5f);
        float shadowOff = dp(1.1f);
        boolean shifted = isShifted();

        for (KeyModel[] row : rows) {
            for (KeyModel key : row) {
                boolean isPressed = (key == pressedKey) && !cursorDragActive;
                drawKey(canvas, key, isPressed, shifted, radius, shadowOff);
            }
        }

        if (!globeChinKey.bounds.isEmpty()) {
            drawGlobeIcon(canvas, globeChinKey.bounds.centerX(), globeChinKey.bounds.centerY(), dp(9.5f),
                pressedKey == globeChinKey ? textColor : subIconColor);
            drawHideIcon(canvas, hideChinKey.bounds.centerX(), hideChinKey.bounds.centerY(), dp(9.5f),
                pressedKey == hideChinKey ? textColor : subIconColor);
        }
    }

    private void drawKey(Canvas canvas, KeyModel key, boolean isPressed, boolean shifted, float radius, float shadowOff) {
        RectF b = key.bounds;
        if (b.isEmpty()) return;

        int fill;
        int fg = textColor;

        if (key.type == KeyModel.TYPE_SHIFT && shifted) {
            fill = shiftActiveBg;
            fg = shiftActiveFg;
        } else if (key.type == KeyModel.TYPE_ENTER && enterHighlighted) {
            fill = isPressed ? specialPressedBg : enterHighlightBg;
            fg = isPressed ? textColor : enterHighlightFg;
        } else if (key.isSpecialBg) {
            fill = isPressed ? specialPressedBg : specialBg;
        } else {
            fill = isPressed ? keyPressedBg : keyBg;
        }

        if (!oledMode && keyShadow != 0) {
            tmpRect.set(b.left, b.top + shadowOff, b.right, b.bottom + shadowOff);
            shadowPaint.setColor(keyShadow);
            canvas.drawRoundRect(tmpRect, radius, radius, shadowPaint);
        }

        keyPaint.setColor(fill);
        canvas.drawRoundRect(b, radius, radius, keyPaint);

        if (oledMode && !(key.type == KeyModel.TYPE_SHIFT && shifted) && !(key.type == KeyModel.TYPE_ENTER && enterHighlighted)) {
            borderPaint.setStrokeWidth(dp(isPressed ? 1.25f : 0.9f));
            borderPaint.setColor(isPressed ? 0xFFFFFFFF : (key.isSpecialBg ? specialBorderColor : keyBorderColor));
            float ins = dp(0.5f);
            tmpRect.set(b.left + ins, b.top + ins, b.right - ins, b.bottom - ins);
            canvas.drawRoundRect(tmpRect, radius, radius, borderPaint);
        }

        float cx = b.centerX();
        float cy = b.centerY();

        switch (key.type) {
            case KeyModel.TYPE_SHIFT:
                drawShiftIcon(canvas, cx, cy, dp(9.5f), fg, shifted, shiftState == SHIFT_CAPS);
                break;
            case KeyModel.TYPE_BACKSPACE:
                drawBackspaceIcon(canvas, cx, cy, dp(10.5f), fg);
                break;
            case KeyModel.TYPE_EMOJI:
                drawSmileyIcon(canvas, cx, cy, dp(9.5f), fg);
                break;
            case KeyModel.TYPE_GLOBE:
                drawGlobeIcon(canvas, cx, cy, dp(9.5f), fg);
                break;
            case KeyModel.TYPE_ENTER:
                if ("↵".equals(enterLabel)) {
                    drawReturnIcon(canvas, cx, cy, dp(9f), fg);
                } else {
                    actionTextPaint.setColor(fg);
                    actionTextPaint.setTextSize(dp(14.5f));
                    drawCenteredText(canvas, enterLabel, cx, cy, actionTextPaint);
                }
                break;
            case KeyModel.TYPE_SPACE:
                actionTextPaint.setColor(cursorDragActive ? textColor : (darkMode ? 0xFFD4D4DA : 0xFF3A3A3E));
                actionTextPaint.setTextSize(dp(14f));
                String spText = cursorDragActive ? "◀  Cursor  ▶" : language.spaceLabel;
                drawCenteredText(canvas, spText, cx, cy, actionTextPaint);
                break;
            case KeyModel.TYPE_MODE_NUM:
            case KeyModel.TYPE_MODE_SYM:
            case KeyModel.TYPE_MODE_ABC:
                actionTextPaint.setColor(fg);
                actionTextPaint.setTextSize(dp(15f));
                drawCenteredText(canvas, key.label, cx, cy, actionTextPaint);
                break;
            default:
                String txt = key.displayLabel(shifted);
                textPaint.setColor(fg);
                float sz = (currentLayer == Layouts.LAYER_ABC)
                    ? (language.baseColumns() >= 11 ? (shifted ? dp(19f) : dp(20.5f)) : (shifted ? dp(20.5f) : dp(22f)))
                    : dp(19.5f);
                textPaint.setTextSize(sz);
                float yNudge = (currentLayer == Layouts.LAYER_ABC && !shifted) ? -dp(1f) : 0f;
                drawCenteredText(canvas, txt, cx, cy + yNudge, textPaint);
                break;
        }
    }

    private void drawCenteredText(Canvas canvas, String text, float cx, float cy, Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(text, cx, baseline, paint);
    }

    private void drawShiftIcon(Canvas canvas, float cx, float cy, float r, int color, boolean filled, boolean capsLock) {
        float yOff = capsLock ? -dp(2f) : 0f;
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - r * 0.92f + yOff);
        tmpPath.lineTo(cx + r * 0.95f, cy + r * 0.05f + yOff);
        tmpPath.lineTo(cx + r * 0.42f, cy + r * 0.05f + yOff);
        tmpPath.lineTo(cx + r * 0.42f, cy + r * 0.78f + yOff);
        tmpPath.lineTo(cx - r * 0.42f, cy + r * 0.78f + yOff);
        tmpPath.lineTo(cx - r * 0.42f, cy + r * 0.05f + yOff);
        tmpPath.lineTo(cx - r * 0.95f, cy + r * 0.05f + yOff);
        tmpPath.close();

        if (filled) {
            iconFillPaint.setColor(color);
            canvas.drawPath(tmpPath, iconFillPaint);
        } else {
            iconPaint.setColor(color);
            iconPaint.setStrokeWidth(dp(1.65f));
            canvas.drawPath(tmpPath, iconPaint);
        }
        if (capsLock) {
            iconPaint.setColor(color);
            iconPaint.setStrokeWidth(dp(2.0f));
            float barY = cy + r * 0.95f;
            canvas.drawLine(cx - r * 0.48f, barY, cx + r * 0.48f, barY, iconPaint);
        }
    }

    private void drawBackspaceIcon(Canvas canvas, float cx, float cy, float r, int color) {
        iconPaint.setColor(color);
        iconPaint.setStrokeWidth(dp(1.6f));
        float left = cx - r * 1.05f;
        float tip = cx - r * 0.48f;
        float right = cx + r * 1.02f;
        float top = cy - r * 0.65f;
        float bot = cy + r * 0.65f;

        tmpPath.reset();
        tmpPath.moveTo(left, cy);
        tmpPath.lineTo(tip, top);
        tmpPath.lineTo(right, top);
        tmpPath.lineTo(right, bot);
        tmpPath.lineTo(tip, bot);
        tmpPath.close();
        canvas.drawPath(tmpPath, iconPaint);

        float xCx = cx + r * 0.24f;
        float xr = r * 0.30f;
        canvas.drawLine(xCx - xr, cy - xr, xCx + xr, cy + xr, iconPaint);
        canvas.drawLine(xCx + xr, cy - xr, xCx - xr, cy + xr, iconPaint);
    }

    private void drawReturnIcon(Canvas canvas, float cx, float cy, float r, int color) {
        iconPaint.setColor(color);
        iconPaint.setStrokeWidth(dp(1.75f));
        float right = cx + r * 0.8f;
        float left = cx - r * 0.8f;
        float top = cy - r * 0.55f;
        float mid = cy + r * 0.25f;

        tmpPath.reset();
        tmpPath.moveTo(right, top);
        tmpPath.lineTo(right, mid);
        tmpPath.lineTo(left, mid);
        canvas.drawPath(tmpPath, iconPaint);

        float ah = r * 0.38f;
        canvas.drawLine(left + ah, mid - ah, left, mid, iconPaint);
        canvas.drawLine(left + ah, mid + ah, left, mid, iconPaint);
    }

    private void drawSmileyIcon(Canvas canvas, float cx, float cy, float r, int color) {
        iconPaint.setColor(color);
        iconPaint.setStrokeWidth(dp(1.55f));
        canvas.drawCircle(cx, cy, r, iconPaint);
        iconFillPaint.setColor(color);
        canvas.drawCircle(cx - r * 0.34f, cy - r * 0.2f, dp(1.3f), iconFillPaint);
        canvas.drawCircle(cx + r * 0.34f, cy - r * 0.2f, dp(1.3f), iconFillPaint);
        tmpRect.set(cx - r * 0.52f, cy - r * 0.42f, cx + r * 0.52f, cy + r * 0.52f);
        canvas.drawArc(tmpRect, 22f, 136f, false, iconPaint);
    }

    private void drawGlobeIcon(Canvas canvas, float cx, float cy, float r, int color) {
        iconPaint.setColor(color);
        iconPaint.setStrokeWidth(dp(1.35f));
        canvas.drawCircle(cx, cy, r, iconPaint);
        tmpRect.set(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r);
        canvas.drawOval(tmpRect, iconPaint);
        canvas.drawLine(cx - r, cy, cx + r, cy, iconPaint);
        canvas.drawLine(cx - r * 0.82f, cy - r * 0.48f, cx + r * 0.82f, cy - r * 0.48f, iconPaint);
        canvas.drawLine(cx - r * 0.82f, cy + r * 0.48f, cx + r * 0.82f, cy + r * 0.48f, iconPaint);
    }

    private void drawHideIcon(Canvas canvas, float cx, float cy, float r, int color) {
        iconPaint.setColor(color);
        iconPaint.setStrokeWidth(dp(1.45f));
        tmpRect.set(cx - r * 0.95f, cy - r * 0.72f, cx + r * 0.95f, cy + r * 0.22f);
        canvas.drawRoundRect(tmpRect, dp(2f), dp(2f), iconPaint);
        float chevY = cy + r * 0.58f;
        canvas.drawLine(cx - r * 0.36f, chevY - dp(1.8f), cx, chevY + dp(2.2f), iconPaint);
        canvas.drawLine(cx + r * 0.36f, chevY - dp(1.8f), cx, chevY + dp(2.2f), iconPaint);
    }

    private KeyModel findKeyAt(float x, float y) {
        if (rows != null) {
            for (KeyModel[] row : rows) {
                for (KeyModel k : row) {
                    if (k.hitBounds.contains(x, y)) return k;
                }
            }
        }
        if (globeChinKey.hitBounds.contains(x, y)) return globeChinKey;
        if (hideChinKey.hitBounds.contains(x, y)) return hideChinKey;
        return null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int idx = event.getActionIndex();
        int pid = event.getPointerId(idx);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                handlePointerDown(pid, event.getX(idx), event.getY(idx));
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:
                if (pressedKey != null && !longPressActive && !cursorDragActive && !globeLongPressed) {
                    if (pressedKey.type != KeyModel.TYPE_BACKSPACE || !backspaceRepeating) {
                        commitKey(pressedKey);
                    }
                    clearTouchState();
                }
                handlePointerDown(pid, event.getX(idx), event.getY(idx));
                return true;

            case MotionEvent.ACTION_MOVE: {
                int pIdx = event.findPointerIndex(activePointerId);
                if (pIdx < 0) return true;
                float x = event.getX(pIdx);
                float y = event.getY(pIdx);

                if (longPressActive && longPressOptions != null && accentCellWidthPx > 0f) {
                    int newIdx = (int) Math.floor((x - accentPopupLeftInView) / accentCellWidthPx);
                    newIdx = Math.max(0, Math.min(longPressOptions.length - 1, newIdx));
                    if (newIdx != longPressSelectedIdx) {
                        longPressSelectedIdx = newIdx;
                        if (accentView != null) accentView.setSelectedIndex(newIdx);
                        triggerHaptic();
                    }
                    return true;
                }

                if (pressedKey != null && pressedKey.type == KeyModel.TYPE_SPACE) {
                    float dxFromDown = x - downX;
                    if (!cursorDragActive && Math.abs(dxFromDown) > dp(20f)) {
                        handler.removeCallbacks(longPressRunnable);
                        cursorDragActive = true;
                        cursorAnchorX = x;
                        triggerHaptic();
                        invalidate();
                    }
                    if (cursorDragActive) {
                        float step = dp(11f);
                        float dx = x - cursorAnchorX;
                        if (Math.abs(dx) >= step) {
                            int steps = (int) (dx / step);
                            cursorAnchorX += steps * step;
                            if (listener != null) listener.onCursorMove(steps);
                            triggerHaptic();
                        }
                    }
                    return true;
                }

                if (pressedKey != null && pressedKey.type != KeyModel.TYPE_BACKSPACE && pressedKey.type != KeyModel.TYPE_GLOBE) {
                    KeyModel hovered = findKeyAt(x, y);
                    if (hovered != null && hovered != pressedKey && hovered.type == KeyModel.TYPE_CHAR) {
                        handler.removeCallbacks(longPressRunnable);
                        pressedKey = hovered;
                        downX = x;
                        downY = y;
                        updatePreviewPopup(pressedKey);
                        scheduleLongPress(pressedKey);
                        invalidate();
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_POINTER_UP:
                if (pid == activePointerId) handlePointerUp();
                return true;

            case MotionEvent.ACTION_UP:
                handlePointerUp();
                return true;

            case MotionEvent.ACTION_CANCEL:
                clearTouchState();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void handlePointerDown(int pid, float x, float y) {
        activePointerId = pid;
        downX = x;
        downY = y;
        cursorDragActive = false;
        longPressActive = false;
        globeLongPressed = false;
        backspaceRepeating = false;

        KeyModel key = findKeyAt(x, y);
        pressedKey = key;
        if (key == null) return;

        triggerHaptic();

        if (key.type == KeyModel.TYPE_BACKSPACE) {
            backspaceStartMs = System.currentTimeMillis();
            handler.postDelayed(backspaceRunnable, 380);
        } else {
            updatePreviewPopup(key);
            scheduleLongPress(key);
        }
        invalidate();
    }

    private void scheduleLongPress(KeyModel key) {
        handler.removeCallbacks(longPressRunnable);
        if (key.type == KeyModel.TYPE_SPACE) {
            handler.postDelayed(longPressRunnable, 280);
        } else if (key.type == KeyModel.TYPE_GLOBE) {
            handler.postDelayed(longPressRunnable, 420);
        } else if (key.type == KeyModel.TYPE_CHAR) {
            String[] opts = Layouts.longPressFor(key.label, isShifted(), language.locale);
            if (opts != null && opts.length > 0) {
                handler.postDelayed(longPressRunnable, 320);
            }
        }
    }

    private void handlePointerUp() {
        if (longPressActive && longPressOptions != null && listener != null) {
            String chosen = longPressOptions[Math.max(0, Math.min(longPressSelectedIdx, longPressOptions.length - 1))];
            listener.onChar(chosen);
        } else if (cursorDragActive || globeLongPressed) {
            // Handled during hold/drag
        } else if (pressedKey != null) {
            if (pressedKey.type != KeyModel.TYPE_BACKSPACE || !backspaceRepeating) {
                commitKey(pressedKey);
            }
        }
        clearTouchState();
    }

    private void commitKey(KeyModel key) {
        if (listener == null || key == null) return;
        switch (key.type) {
            case KeyModel.TYPE_CHAR:
                listener.onChar(key.displayLabel(isShifted()));
                break;
            case KeyModel.TYPE_SHIFT: {
                long now = System.currentTimeMillis();
                if (now - lastShiftTapMs < 320 && shiftState == SHIFT_ONCE) {
                    lastShiftTapMs = 0L;
                    listener.onShiftDoubleTap();
                } else {
                    lastShiftTapMs = now;
                    listener.onShiftTap();
                }
                break;
            }
            case KeyModel.TYPE_BACKSPACE: listener.onBackspace(); break;
            case KeyModel.TYPE_MODE_NUM: listener.onModeChange(Layouts.LAYER_NUM); break;
            case KeyModel.TYPE_MODE_SYM: listener.onModeChange(Layouts.LAYER_SYM); break;
            case KeyModel.TYPE_MODE_ABC: listener.onModeChange(Layouts.LAYER_ABC); break;
            case KeyModel.TYPE_EMOJI: listener.onEmojiToggle(); break;
            case KeyModel.TYPE_SPACE: listener.onSpace(); break;
            case KeyModel.TYPE_ENTER: listener.onEnter(); break;
            case KeyModel.TYPE_GLOBE: listener.onGlobeTap(); break;
            case KeyModel.TYPE_HIDE: listener.onHide(); break;
        }
    }

    private void clearTouchState() {
        handler.removeCallbacks(backspaceRunnable);
        handler.removeCallbacks(longPressRunnable);
        dismissPreviewPopup();
        dismissAccentPopup();
        activePointerId = -1;
        pressedKey = null;
        cursorDragActive = false;
        longPressActive = false;
        globeLongPressed = false;
        longPressOptions = null;
        backspaceRepeating = false;
        invalidate();
    }

    private void triggerHaptic() {
        if (prefs.hapticEnabled()) {
            performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            );
        }
    }

    private void updatePreviewPopup(KeyModel key) {
        if (!prefs.popupEnabled() || key == null || !key.showsPopup() || getWindowToken() == null) {
            dismissPreviewPopup();
            return;
        }
        String label = key.displayLabel(isShifted());
        int popW = Math.round(Math.max(key.bounds.width() * 1.48f, dp(48f)));
        int popH = Math.round(dp(54f));

        if (previewView == null) {
            previewView = new PreviewPopupView(getContext());
            previewPopup = new PopupWindow(previewView, popW, popH, false);
            previewPopup.setTouchable(false);
            previewPopup.setClippingEnabled(false);
            previewPopup.setBackgroundDrawable(null);
        }
        previewView.configure(label, popupBg, popupBorder, textColor);

        int[] loc = new int[2];
        getLocationInWindow(loc);
        int x = loc[0] + Math.round(key.bounds.centerX() - popW * 0.5f);
        x = Math.max(Math.round(dp(4f)), Math.min(getWidth() - popW - Math.round(dp(4f)), x));
        int y = loc[1] + Math.round(key.bounds.top - popH - dp(6f));

        if (previewPopup.isShowing()) {
            previewPopup.update(x, y, popW, popH);
        } else {
            previewPopup.setWidth(popW);
            previewPopup.setHeight(popH);
            previewPopup.showAtLocation(this, Gravity.NO_GRAVITY, x, y);
        }
    }

    private void dismissPreviewPopup() {
        if (previewPopup != null && previewPopup.isShowing()) previewPopup.dismiss();
    }

    private void showAccentPopup(KeyModel key, String[] options, int selectedIdx) {
        if (getWindowToken() == null) return;
        int cellW = Math.round(dp(38f));
        int pad = Math.round(dp(6f));
        int popW = options.length * cellW + 2 * pad;
        int popH = Math.round(dp(48f));

        if (accentView == null) {
            accentView = new AccentPopupView(getContext());
            accentPopup = new PopupWindow(accentView, popW, popH, false);
            accentPopup.setTouchable(false);
            accentPopup.setClippingEnabled(false);
            accentPopup.setBackgroundDrawable(null);
        }
        accentView.configure(options, selectedIdx, popupBg, popupBorder, textColor, popupHighlightBg, popupHighlightFg);

        int[] loc = new int[2];
        getLocationInWindow(loc);
        int localX = Math.round(key.bounds.centerX() - popW * 0.5f);
        int margin = Math.round(dp(6f));
        localX = Math.max(margin, Math.min(getWidth() - popW - margin, localX));
        accentPopupLeftInView = localX + pad;
        accentCellWidthPx = cellW;
        int x = loc[0] + localX;
        int y = loc[1] + Math.round(key.bounds.top - popH - dp(8f));

        if (accentPopup.isShowing()) {
            accentPopup.update(x, y, popW, popH);
        } else {
            accentPopup.setWidth(popW);
            accentPopup.setHeight(popH);
            accentPopup.showAtLocation(this, Gravity.NO_GRAVITY, x, y);
        }
    }

    private void dismissAccentPopup() {
        if (accentPopup != null && accentPopup.isShowing()) accentPopup.dismiss();
    }

    @Override
    protected void onDetachedFromWindow() {
        clearTouchState();
        super.onDetachedFromWindow();
    }

    private final class PreviewPopupView extends View {
        private final Paint pBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private String text = "";

        PreviewPopupView(Context ctx) {
            super(ctx);
            pBorder.setStyle(Paint.Style.STROKE);
            pBorder.setStrokeWidth(dp(1f));
            pTxt.setTextAlign(Paint.Align.CENTER);
            pTxt.setTextSize(dp(28f));
            pTxt.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }

        void configure(String text, int bg, int border, int fg) {
            this.text = text;
            pBg.setColor(bg);
            pBorder.setColor(border);
            pTxt.setColor(fg);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float rad = dp(9f);
            float ins = dp(1.5f);
            r.set(ins, ins, getWidth() - ins, getHeight() - ins);
            canvas.drawRoundRect(r, rad, rad, pBg);
            canvas.drawRoundRect(r, rad, rad, pBorder);
            Paint.FontMetrics fm = pTxt.getFontMetrics();
            float baseline = getHeight() * 0.5f - (fm.ascent + fm.descent) * 0.5f;
            canvas.drawText(text, getWidth() * 0.5f, baseline, pTxt);
        }
    }

    private final class AccentPopupView extends View {
        private final Paint pBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pHl = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private String[] options = new String[0];
        private int selected = 0;
        private int fgColor = Color.WHITE;
        private int hlFgColor = Color.WHITE;

        AccentPopupView(Context ctx) {
            super(ctx);
            pBorder.setStyle(Paint.Style.STROKE);
            pBorder.setStrokeWidth(dp(1f));
            pTxt.setTextAlign(Paint.Align.CENTER);
            pTxt.setTextSize(dp(20f));
            pTxt.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }

        void configure(String[] options, int selected, int bg, int border, int fg, int hlBg, int hlFg) {
            this.options = options;
            this.selected = selected;
            this.fgColor = fg;
            this.hlFgColor = hlFg;
            pBg.setColor(bg);
            pBorder.setColor(border);
            pHl.setColor(hlBg);
            invalidate();
        }

        void setSelectedIndex(int idx) {
            this.selected = idx;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float rad = dp(10f);
            float ins = dp(1f);
            r.set(ins, ins, getWidth() - ins, getHeight() - ins);
            canvas.drawRoundRect(r, rad, rad, pBg);
            canvas.drawRoundRect(r, rad, rad, pBorder);

            if (options.length == 0) return;
            float pad = dp(6f);
            float cellW = (getWidth() - 2 * pad) / options.length;
            Paint.FontMetrics fm = pTxt.getFontMetrics();
            float baseline = getHeight() * 0.5f - (fm.ascent + fm.descent) * 0.5f;

            for (int i = 0; i < options.length; i++) {
                float left = pad + i * cellW;
                if (i == selected) {
                    r.set(left + dp(2f), dp(5f), left + cellW - dp(2f), getHeight() - dp(5f));
                    canvas.drawRoundRect(r, dp(7f), dp(7f), pHl);
                    pTxt.setColor(hlFgColor);
                } else {
                    pTxt.setColor(fgColor);
                }
                canvas.drawText(options[i], left + cellW * 0.5f, baseline, pTxt);
            }
        }
    }
}
