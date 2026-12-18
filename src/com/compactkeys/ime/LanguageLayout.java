package com.compactkeys.ime;

import java.util.Locale;

public final class LanguageLayout {
    public final String id;
    public final String displayName;
    public final Locale locale;
    public final String[] row1;
    public final String[] row2;
    public final String[] row3;
    public final String spaceLabel;
    public final String currency;
    public final String doneLabel;
    public final String searchLabel;
    public final String sendLabel;
    public final String nextLabel;
    public final String goLabel;

    public LanguageLayout(
        String id,
        String displayName,
        Locale locale,
        String[] row1,
        String[] row2,
        String[] row3,
        String spaceLabel,
        String currency,
        String doneLabel,
        String searchLabel,
        String sendLabel,
        String nextLabel,
        String goLabel
    ) {
        this.id = id;
        this.displayName = displayName;
        this.locale = locale;
        this.row1 = row1;
        this.row2 = row2;
        this.row3 = row3;
        this.spaceLabel = spaceLabel;
        this.currency = currency;
        this.doneLabel = doneLabel;
        this.searchLabel = searchLabel;
        this.sendLabel = sendLabel;
        this.nextLabel = nextLabel;
        this.goLabel = goLabel;
    }

    /** Number of letter columns in row 1 (10 or 11); used for compact narrow key width. */
    public int baseColumns() {
        return Math.max(row1.length, row2.length);
    }
}
