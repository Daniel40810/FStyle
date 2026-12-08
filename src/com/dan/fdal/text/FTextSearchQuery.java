package com.dan.fdal.text;

/**
 * Typsicherer Query-Builder für Oracle-CTXSYS {@code CONTAINS()}-Ausdrücke.
 *
 * <p><b>Sicherheit:</b> {@link #term(String)} behandelt freien Nutzertext IMMER
 * als sichere, escaped Phrase (in geschweifte Klammern {@code { }} eingeschlossen).
 * Damit kann Nutzereingabe niemals versehentlich als CTXSYS-Operator-Syntax
 * interpretiert werden. Wer bewusst Operator-Syntax braucht (Wildcards, Fuzzy,
 * Verknüpfungen), nutzt die dedizierten Fabrik-/Verkettungsmethoden.</p>
 *
 * <p>Unveränderlich (immutable): jede Verkettungsmethode liefert eine neue Instanz.</p>
 *
 * <pre>
 * // Sicherer Einzelbegriff (Nutzereingabe)
 * FTextSearchQuery q = FTextSearchQuery.term("wine red");
 *
 * // Verknüpfung
 * FTextSearchQuery q2 = FTextSearchQuery.term("warm").or(FTextSearchQuery.term("ruby"));
 *
 * // Wildcard (bewusst ungeschützt - Aufrufer verantwortet die Eingabe)
 * FTextSearchQuery q3 = FTextSearchQuery.wildcard("colo*");
 *
 * // Nähe-Suche
 * FTextSearchQuery q4 = FTextSearchQuery.term("wine").near("red", 3);
 * </pre>
 */
public final class FTextSearchQuery {

    private final String rawQuery;

    private FTextSearchQuery(String rawQuery) {
        this.rawQuery = rawQuery;
    }

    // -----------------------------------------------------------------
    // Fabrikmethoden
    // -----------------------------------------------------------------

    /**
     * Sicherer Einzelbegriff oder freier Text aus Nutzereingabe. Wird komplett
     * in {@code { }} eingeschlossen (CTXSYS-Escape) und dadurch als exakte
     * Phrase behandelt - unabhängig von enthaltenen Leerzeichen oder
     * CTXSYS-Sonderzeichen. Das ist die richtige Wahl für "was der Nutzer
     * eingetippt hat".
     */
    public static FTextSearchQuery term(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Leerer Suchbegriff");
        }
        return new FTextSearchQuery(bracedLiteral(trimmed));
    }

    /** Alias für {@link #term(String)} - betont die Absicht "exakte Wortfolge". */
    public static FTextSearchQuery phrase(String phrase) {
        return term(phrase);
    }

    /**
     * Präfix-/Muster-Suche, z. B. {@code "colo*"}. Führt KEIN Escaping durch -
     * der Aufrufer verantwortet, dass das Muster gültige CTXSYS-Syntax ist.
     */
    public static FTextSearchQuery wildcard(String patternWithAsterisk) {
        if (patternWithAsterisk == null || patternWithAsterisk.trim().isEmpty()) {
            throw new IllegalArgumentException("Leeres Wildcard-Muster");
        }
        return new FTextSearchQuery(patternWithAsterisk.trim());
    }

    /** Unscharfe Suche (Tippfehler-tolerant): {@code ?term}. */
    public static FTextSearchQuery fuzzy(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Leerer Fuzzy-Begriff");
        }
        return new FTextSearchQuery("?" + trimmed);
    }

    /**
     * Roher, bereits gültiger CTXSYS-Ausdruck. Volle Verantwortung liegt beim
     * Aufrufer - kein Escaping, keine Prüfung. Nur für vertrauenswürdige,
     * fest im Code stehende Ausdrücke gedacht, NIE für direkte Nutzereingabe.
     */
    public static FTextSearchQuery raw(String ctxsysExpression) {
        if (ctxsysExpression == null || ctxsysExpression.trim().isEmpty()) {
            throw new IllegalArgumentException("Leerer CTXSYS-Ausdruck");
        }
        return new FTextSearchQuery(ctxsysExpression);
    }

    // -----------------------------------------------------------------
    // Verkettung
    // -----------------------------------------------------------------

    public FTextSearchQuery and(FTextSearchQuery other) {
        return new FTextSearchQuery(group(this) + " AND " + group(other));
    }

    public FTextSearchQuery and(String term) {
        return and(FTextSearchQuery.term(term));
    }

    public FTextSearchQuery or(FTextSearchQuery other) {
        return new FTextSearchQuery(group(this) + " OR " + group(other));
    }

    public FTextSearchQuery or(String term) {
        return or(FTextSearchQuery.term(term));
    }

    /** Ausschluss (CTXSYS MINUS-Operator): Treffer mit {@code excluded} werden entfernt. */
    public FTextSearchQuery minus(FTextSearchQuery excluded) {
        return new FTextSearchQuery(group(this) + " MINUS " + group(excluded));
    }

    public FTextSearchQuery minus(String term) {
        return minus(FTextSearchQuery.term(term));
    }

    /**
     * Score-Akkumulation (CTXSYS Komma-Operator): beide Begriffe fließen additiv
     * in die Relevanz ein, keiner ist zwingend erforderlich wie bei OR.
     */
    public FTextSearchQuery accum(FTextSearchQuery other) {
        return new FTextSearchQuery(this.rawQuery + ", " + other.rawQuery);
    }

    public FTextSearchQuery accum(String term) {
        return accum(FTextSearchQuery.term(term));
    }

    /**
     * Nähe-Suche: beide Begriffe müssen innerhalb von {@code maxDistance} Wörtern
     * zueinander stehen (Reihenfolge irrelevant).
     */
    public FTextSearchQuery near(FTextSearchQuery other, int maxDistance) {
        if (maxDistance < 1) {
            throw new IllegalArgumentException("maxDistance muss >= 1 sein");
        }
        return new FTextSearchQuery(
                "NEAR((" + this.rawQuery + ", " + other.rawQuery + "), " + maxDistance + ")");
    }

    public FTextSearchQuery near(String term, int maxDistance) {
        return near(FTextSearchQuery.term(term), maxDistance);
    }

    /**
     * Relevanz-Gewichtung dieses (Teil-)Ausdrucks, sinnvoll innerhalb von
     * {@link #accum} oder {@link #or}-Listen: {@code term * factor}.
     */
    public FTextSearchQuery weight(float factor) {
        return new FTextSearchQuery(this.rawQuery + " * " + factor);
    }

    // -----------------------------------------------------------------
    // Zugriff
    // -----------------------------------------------------------------

    /** Der fertige CTXSYS-Ausdruck, wie er als Bind-Parameter für CONTAINS() dient. */
    public String getExpression() {
        return rawQuery;
    }

    @Override
    public String toString() {
        return rawQuery;
    }

    // -----------------------------------------------------------------
    // Intern
    // -----------------------------------------------------------------

    private static String group(FTextSearchQuery q) {
        return "(" + q.rawQuery + ")";
    }

    /**
     * Schließt Text in geschweifte Klammern ein (CTXSYS-Standard-Escape für
     * Sonderzeichen/Leerzeichen-Phrasen). Ein literales "}" innerhalb des Texts
     * muss laut CTXSYS-Syntax verdoppelt werden ("}}") - alle anderen
     * Sonderzeichen sind innerhalb von { } automatisch literal.
     */
    private static String bracedLiteral(String text) {
        return "{" + text.replace("}", "}}") + "}";
    }
}
