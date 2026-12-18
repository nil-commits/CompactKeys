package com.compactkeys.ime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WordPredictor {
    private static final Map<String, String[]> DICTS = new HashMap<>();

    static {
        DICTS.put("de", (
            "ich du er sie es wir ihr Sie man mich dich sich uns euch mir dir ihm " +
            "der die das den dem des ein eine einen einem einer eines " +
            "und oder aber denn weil dass wenn als wie was wer wo wann warum " +
            "nicht kein keine keinen keinem keiner nichts nie niemals " +
            "ist sind war waren wird werden wurde wurden bin bist seid sei wäre wären würde würden " +
            "hat haben hatte hatten habe hast habt hätte hätten " +
            "kann können konnte könnten muss müssen musste mussten soll sollen sollte sollten " +
            "will wollen wollte wollten darf dürfen durfte mag möchte möchten " +
            "ja nein ok okay bitte danke gerne hallo hey hi tschüss bis bald " +
            "gut besser besten schlecht super perfekt genau klar stimmt echt wirklich " +
            "heute morgen gestern jetzt gleich später bald immer oft manchmal selten schon noch wieder " +
            "mit ohne für gegen über unter vor nach bei von zu zum zur aus in im an am auf um durch " +
            "sehr viel viele mehr wenig weniger alles alle etwas jemand niemand jeder jede jedes " +
            "mein meine meinen dein deine sein seine unser unsere euer eure dieser diese dieses " +
            "machen gehen kommen sehen sagen geben nehmen wissen finden denken glauben brauchen " +
            "bleiben lassen stehen liegen sprechen fragen antworten helfen arbeiten spielen schreiben " +
            "lesen hören fahren laufen kaufen essen trinken schlafen warten suchen versuchen verstehen " +
            "vergessen schicken bringen holen treffen telefonieren Zeit Tag Woche Monat Jahr Stunde " +
            "Mensch Leute Freund Freundin Familie Arbeit Schule Uni Büro Termin Treffen Handy " +
            "Nachricht Foto Bild Video Auto Bahn Bus Zug Straße Stadt Land Essen Kaffee Wasser " +
            "Geld Euro Problem Lösung Frage Antwort Idee Plan neu alt groß klein lang kurz schnell " +
            "einfach wichtig richtig falsch sicher möglich schön toll nett freundlich müde fertig " +
            "Grüße Liebe Grüße Viele Grüße Schönen Tag Gute Nacht natürlich eigentlich vielleicht " +
            "wahrscheinlich hoffentlich leider trotzdem allerdings übrigens außerdem deshalb deswegen " +
            "zusammen alleine zurück weiter überhaupt ungefähr besonders ziemlich total völlig " +
            "könnte möchte müsste dürfte würde hätte wäre Straße Spaß groß weiß heiß"
        ).split("\\s+"));

        DICTS.put("en", (
            "the be to of and a in that have I it for not on with he as you do at " +
            "this but his by from they we say her she or an will my one all would there their " +
            "what so up out if about who get which go me when make can like time no just him " +
            "know take people into year your good some could them see other than then now look " +
            "only come its over think also back after use two how our work first well way even " +
            "new want because any these give day most us thanks please sorry hello hey hi okay " +
            "great awesome perfect really actually maybe probably today tomorrow yesterday " +
            "always never sometimes already still again here there everywhere something anything " +
            "nothing everyone someone friend family home work phone message photo video music " +
            "coffee water food time week month year morning evening night love happy tired ready"
        ).split("\\s+"));

        DICTS.put("fr", (
            "je tu il elle on nous vous ils elles le la les un une des du de à au aux " +
            "et ou mais donc car parce que qui quoi où quand comment pourquoi " +
            "est sont suis es sommes êtes était être avoir ai as avons avez ont " +
            "faire fait aller vais vas va allons vont pouvoir peux peut vouloir veux veut " +
            "bonjour salut merci beaucoup oui non bien très trop plus moins aussi toujours jamais " +
            "aujourd'hui demain hier maintenant bientôt encore déjà ici là avec sans pour par sur sous " +
            "dans tout tous toute toutes rien personne ami famille maison travail temps jour semaine"
        ).split("\\s+"));

        DICTS.put("es", (
            "yo tú él ella nosotros ustedes ellos el la los las un una unos unas " +
            "de del a al en con sin por para sobre entre y o pero porque que quien donde cuando como " +
            "es son soy eres somos está están estoy estás estar ser tener tengo tienes tiene " +
            "hacer hago hace ir voy vas va poder puedo puede querer quiero quiere " +
            "hola gracias por favor sí no bien mal muy mucho poco más menos siempre nunca " +
            "hoy mañana ayer ahora luego ya todavía aquí allí todo nada alguien nadie amigo casa trabajo día"
        ).split("\\s+"));

        DICTS.put("it", (
            "io tu lui lei noi voi loro il lo la i gli le un uno una di del della a al alla " +
            "in nel con su per tra fra e o ma perché che chi dove quando come " +
            "è sono sei siamo siete era essere avere ho hai ha abbiamo hanno " +
            "fare faccio fa andare vado va potere posso può volere voglio vuole " +
            "ciao grazie prego sì no bene male molto poco più meno sempre mai " +
            "oggi domani ieri adesso subito già ancora qui lì tutto niente amico casa lavoro giorno"
        ).split("\\s+"));
    }

    private static String normalize(String s, Locale loc) {
        return s.toLowerCase(loc)
            .replace("ä", "a").replace("ö", "o").replace("ü", "u").replace("ß", "ss")
            .replace("é", "e").replace("è", "e").replace("ê", "e").replace("à", "a")
            .replace("á", "a").replace("í", "i").replace("ó", "o").replace("ú", "u")
            .replace("ñ", "n").replace("ç", "c");
    }

    public List<String> suggest(String prefix, LanguageLayout lang, int limit) {
        List<String> result = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) return result;

        String code = lang.locale.getLanguage();
        String[] words = DICTS.get(code);
        if (words == null) words = DICTS.get("en");

        String lower = prefix.toLowerCase(lang.locale);
        String norm = normalize(prefix, lang.locale);
        boolean startsUpper = Character.isUpperCase(prefix.charAt(0));
        boolean allUpper = prefix.length() > 1 && prefix.equals(prefix.toUpperCase(lang.locale));

        LinkedHashSet<String> exactNorm = new LinkedHashSet<>();
        LinkedHashSet<String> exactPrefix = new LinkedHashSet<>();
        LinkedHashSet<String> fuzzyPrefix = new LinkedHashSet<>();

        for (String w : words) {
            if (w.isEmpty()) continue;
            String wLower = w.toLowerCase(lang.locale);
            String wNorm = normalize(w, lang.locale);
            if (wNorm.equals(norm) && !wLower.equals(lower)) {
                exactNorm.add(applyCase(w, startsUpper, allUpper, lang.locale));
            } else if (wLower.startsWith(lower) && !wLower.equals(lower)) {
                exactPrefix.add(applyCase(w, startsUpper, allUpper, lang.locale));
            } else if (wNorm.startsWith(norm) && !wLower.equals(lower)) {
                fuzzyPrefix.add(applyCase(w, startsUpper, allUpper, lang.locale));
            }
        }

        for (String s : exactNorm) { if (result.size() >= limit) break; result.add(s); }
        for (String s : exactPrefix) { if (result.size() >= limit) break; if (!result.contains(s)) result.add(s); }
        for (String s : fuzzyPrefix) { if (result.size() >= limit) break; if (!result.contains(s)) result.add(s); }
        return result;
    }

    private static String applyCase(String word, boolean startsUpper, boolean allUpper, Locale loc) {
        if (allUpper) return word.toUpperCase(loc);
        if (startsUpper && !word.isEmpty() && Character.isLowerCase(word.charAt(0))) {
            return word.substring(0, 1).toUpperCase(loc) + word.substring(1);
        }
        return word;
    }
}
