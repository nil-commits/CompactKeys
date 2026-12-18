package com.compactkeys.ime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Layouts {
    public static final int LAYER_ABC = 0;
    public static final int LAYER_NUM = 1;
    public static final int LAYER_SYM = 2;

    private static final Map<String, LanguageLayout> REGISTRY = new LinkedHashMap<>();
    private static final Map<String, String[]> LONG_PRESS = new HashMap<>();

    static {
        // 1. Deutsch (German QWERTZ — 11 keys on rows 1 & 2 with dedicated ü, ö, ä)
        register(new LanguageLayout(
            "de_DE", "Deutsch (QWERTZ)", Locale.GERMAN,
            split("q w e r t z u i o p ü"),
            split("a s d f g h j k l ö ä"),
            split("y x c v b n m"),
            "Leerzeichen", "€", "Fertig", "Suchen", "Senden", "Weiter", "Los"
        ));

        // 2. English US (Standard QWERTY — 10 / 9 indented / 7 centered)
        register(new LanguageLayout(
            "en_US", "English (US)", Locale.US,
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "space", "$", "done", "search", "send", "next", "go"
        ));

        // 3. English UK (Standard QWERTY with £ currency)
        register(new LanguageLayout(
            "en_GB", "English (UK)", Locale.UK,
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "space", "£", "done", "search", "send", "next", "go"
        ));

        // 4. Français (French AZERTY — 10 / 10 / 7 with apostrophe)
        register(new LanguageLayout(
            "fr_FR", "Français (AZERTY)", Locale.FRENCH,
            split("a z e r t y u i o p"),
            split("q s d f g h j k l m"),
            split("w x c v b n '"),
            "espace", "€", "OK", "Rechercher", "Envoyer", "Suivant", "Accéder"
        ));

        // 5. Español (Standard QWERTY with dedicated ñ on row 2)
        register(new LanguageLayout(
            "es_ES", "Español (QWERTY)", new Locale("es", "ES"),
            split("q w e r t y u i o p"),
            split("a s d f g h j k l ñ"),
            split("z x c v b n m"),
            "espacio", "€", "aceptar", "buscar", "enviar", "siguiente", "ir"
        ));

        // 6. Italiano (Standard QWERTY)
        register(new LanguageLayout(
            "it_IT", "Italiano (QWERTY)", Locale.ITALIAN,
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "spazio", "€", "fine", "cerca", "invia", "avanti", "vai"
        ));

        // 7. Nederlands (Standard QWERTY)
        register(new LanguageLayout(
            "nl_NL", "Nederlands (QWERTY)", new Locale("nl", "NL"),
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "spatie", "€", "gereed", "zoek", "verstuur", "volgende", "ga"
        ));

        // 8. Português (Standard QWERTY)
        register(new LanguageLayout(
            "pt_PT", "Português (QWERTY)", new Locale("pt", "PT"),
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "espaço", "€", "concluído", "buscar", "enviar", "próximo", "ir"
        ));

        // 9. Polski (Standard QWERTY)
        register(new LanguageLayout(
            "pl_PL", "Polski (QWERTY)", new Locale("pl", "PL"),
            split("q w e r t y u i o p"),
            split("a s d f g h j k l"),
            split("z x c v b n m"),
            "spacja", "zł", "gotowe", "szukaj", "wyślij", "dalej", "idź"
        ));

        // 10. Türkçe (Turkish QWERTY with dedicated ğ ü ş i ö ç)
        register(new LanguageLayout(
            "tr_TR", "Türkçe (QWERTY)", new Locale("tr", "TR"),
            split("q w e r t y u ı o p ğ ü"),
            split("a s d f g h j k l ş i"),
            split("z x c v b n m ö ç"),
            "boşluk", "₺", "bitti", "ara", "gönder", "ileri", "git"
        ));

        // 11. Svenska (Swedish QWERTY with dedicated å ä ö)
        register(new LanguageLayout(
            "sv_SE", "Svenska (QWERTY)", new Locale("sv", "SE"),
            split("q w e r t y u i o p å"),
            split("a s d f g h j k l ö ä"),
            split("z x c v b n m"),
            "mellanslag", "kr", "klar", "sök", "skicka", "nästa", "gå"
        ));

        // 12. Русский (Russian ЙЦУКЕН — 11 / 11 / 9)
        register(new LanguageLayout(
            "ru_RU", "Русский (ЙЦУКЕН)", new Locale("ru", "RU"),
            split("й ц у к е н г ш щ з х"),
            split("ф ы в а п р о л д ж э"),
            split("я ч с м и т ь б ю"),
            "пробел", "₽", "готово", "найти", "отправить", "далее", "перейти"
        ));

        // Rich multi-language long-press accents & symbols
        LONG_PRESS.put("a", new String[]{"ä", "à", "á", "â", "ã", "å", "æ", "ą"});
        LONG_PRESS.put("e", new String[]{"é", "è", "ê", "ë", "ę", "€"});
        LONG_PRESS.put("i", new String[]{"í", "ì", "î", "ï", "ı", "į"});
        LONG_PRESS.put("o", new String[]{"ö", "ó", "ò", "ô", "õ", "ø", "œ"});
        LONG_PRESS.put("u", new String[]{"ü", "ú", "ù", "û", "ū"});
        LONG_PRESS.put("s", new String[]{"ß", "ś", "š", "ş"});
        LONG_PRESS.put("c", new String[]{"ç", "ć", "č"});
        LONG_PRESS.put("n", new String[]{"ñ", "ń"});
        LONG_PRESS.put("z", new String[]{"ż", "ź", "ž"});
        LONG_PRESS.put("l", new String[]{"ł"});
        LONG_PRESS.put("g", new String[]{"ğ"});
        LONG_PRESS.put("y", new String[]{"ÿ"});
        LONG_PRESS.put("ä", new String[]{"a", "æ"});
        LONG_PRESS.put("ö", new String[]{"o", "ø", "œ"});
        LONG_PRESS.put("ü", new String[]{"u", "ū"});
        LONG_PRESS.put("е", new String[]{"ё"});
        LONG_PRESS.put("ь", new String[]{"ъ"});
        LONG_PRESS.put("0", new String[]{"°"});
        LONG_PRESS.put("-", new String[]{"–", "—", "•"});
        LONG_PRESS.put("/", new String[]{"\\"});
        LONG_PRESS.put("€", new String[]{"$", "£", "¥", "₺", "₽", "¢"});
        LONG_PRESS.put("$", new String[]{"€", "£", "¥", "¢", "₩"});
        LONG_PRESS.put("£", new String[]{"€", "$", "¥", "¢"});
        LONG_PRESS.put("&", new String[]{"§"});
        LONG_PRESS.put("\"", new String[]{"„", "“", "”", "«", "»"});
        LONG_PRESS.put("'", new String[]{"‚", "‘", "’", "`"});
        LONG_PRESS.put(".", new String[]{"…", ",", "?", "!", ".com", ".de", ".org"});
        LONG_PRESS.put("?", new String[]{"¿"});
        LONG_PRESS.put("!", new String[]{"¡"});
        LONG_PRESS.put("%", new String[]{"‰"});
        LONG_PRESS.put("=", new String[]{"≠", "≈"});
    }

    private static void register(LanguageLayout lang) {
        REGISTRY.put(lang.id, lang);
    }

    private static String[] split(String s) {
        return s.split("\\s+");
    }

    public static List<LanguageLayout> allLanguages() {
        return Collections.unmodifiableList(new ArrayList<>(REGISTRY.values()));
    }

    public static LanguageLayout get(String id) {
        LanguageLayout l = REGISTRY.get(id);
        return l != null ? l : REGISTRY.get("de_DE");
    }

    public static String[] longPressFor(String key, boolean shifted, Locale locale) {
        String[] base = LONG_PRESS.get(key.toLowerCase(locale));
        if (base == null) return null;
        if (!shifted) return base;
        String[] out = new String[base.length];
        for (int i = 0; i < base.length; i++) {
            String s = base[i];
            if (s.equals("ß")) {
                out[i] = "ß";
            } else if (s.length() == 1 && Character.isLetter(s.charAt(0))) {
                out[i] = s.toUpperCase(locale);
            } else {
                out[i] = s;
            }
        }
        return out;
    }

    public static KeyModel[][] buildAbc(LanguageLayout lang, boolean includePeriod, boolean showGlobeOnRow4) {
        KeyModel[] r1 = new KeyModel[lang.row1.length];
        for (int i = 0; i < lang.row1.length; i++) {
            r1[i] = KeyModel.letter(lang.row1[i], lang.locale);
        }

        KeyModel[] r2 = new KeyModel[lang.row2.length];
        for (int i = 0; i < lang.row2.length; i++) {
            r2[i] = KeyModel.letter(lang.row2[i], lang.locale);
        }

        KeyModel[] r3 = new KeyModel[lang.row3.length + 2];
        r3[0] = KeyModel.action("⇧", KeyModel.TYPE_SHIFT);
        for (int i = 0; i < lang.row3.length; i++) {
            r3[i + 1] = KeyModel.letter(lang.row3[i], lang.locale);
        }
        r3[r3.length - 1] = KeyModel.action("⌫", KeyModel.TYPE_BACKSPACE);

        KeyModel[] r4 = buildBottomRow("123", KeyModel.TYPE_MODE_NUM, lang.spaceLabel, includePeriod, showGlobeOnRow4);
        return new KeyModel[][]{r1, r2, r3, r4};
    }

    public static KeyModel[][] buildNumbers(LanguageLayout lang, boolean showGlobeOnRow4) {
        String cur = lang.currency;
        KeyModel[] r1 = {
            s("1"), s("2"), s("3"), s("4"), s("5"), s("6"), s("7"), s("8"), s("9"), s("0")
        };
        KeyModel[] r2 = {
            s("-"), s("/"), s(":"), s(";"), s("("), s(")"), s(cur), s("&"), s("@"), s("\"")
        };
        KeyModel[] r3 = {
            KeyModel.action("#+=", KeyModel.TYPE_MODE_SYM),
            s("."), s(","), s("?"), s("!"), s("'"),
            KeyModel.action("⌫", KeyModel.TYPE_BACKSPACE)
        };
        KeyModel[] r4 = buildBottomRow("ABC", KeyModel.TYPE_MODE_ABC, lang.spaceLabel, false, showGlobeOnRow4);
        return new KeyModel[][]{r1, r2, r3, r4};
    }

    public static KeyModel[][] buildSymbols(LanguageLayout lang, boolean showGlobeOnRow4) {
        String altCur = "$".equals(lang.currency) ? "€" : "$";
        KeyModel[] r1 = {
            s("["), s("]"), s("{"), s("}"), s("#"), s("%"), s("^"), s("*"), s("+"), s("=")
        };
        KeyModel[] r2 = {
            s("_"), s("\\"), s("|"), s("~"), s("<"), s(">"), s(altCur), s("£"), s("¥"), s("•")
        };
        KeyModel[] r3 = {
            KeyModel.action("123", KeyModel.TYPE_MODE_NUM),
            s("."), s(","), s("?"), s("!"), s("'"),
            KeyModel.action("⌫", KeyModel.TYPE_BACKSPACE)
        };
        KeyModel[] r4 = buildBottomRow("ABC", KeyModel.TYPE_MODE_ABC, lang.spaceLabel, false, showGlobeOnRow4);
        return new KeyModel[][]{r1, r2, r3, r4};
    }

    private static KeyModel[] buildBottomRow(
        String modeLabel, int modeType, String spaceLabel, boolean includePeriod, boolean showGlobeOnRow4
    ) {
        List<KeyModel> row = new ArrayList<>();
        row.add(KeyModel.action(modeLabel, modeType));
        if (showGlobeOnRow4) {
            row.add(KeyModel.action("🌐", KeyModel.TYPE_GLOBE));
        } else {
            row.add(KeyModel.action("😀", KeyModel.TYPE_EMOJI));
        }
        row.add(new KeyModel(spaceLabel, spaceLabel, KeyModel.TYPE_SPACE, false));
        if (includePeriod) {
            row.add(KeyModel.symbol("."));
        }
        row.add(KeyModel.action("↵", KeyModel.TYPE_ENTER));
        return row.toArray(new KeyModel[0]);
    }

    private static KeyModel s(String ch) {
        return KeyModel.symbol(ch);
    }
}
