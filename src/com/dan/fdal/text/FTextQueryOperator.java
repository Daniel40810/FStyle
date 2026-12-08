package com.dan.fdal.text;

/**
 * CTXSYS-Operatoren, die {@link FTextSearchQuery} beim Verketten von Suchbegriffen
 * nutzt. Rein deskriptiv (z. B. für Tooltips/Syntax-Hilfe in einer UI) -
 * {@link FTextSearchQuery} baut den fertigen CONTAINS()-Ausdruck bereits selbst
 * zusammen und exponiert diese Enum-Werte nicht als Pflichtparameter.
 */
public enum FTextQueryOperator {

    /** Einzelner Begriff/Phrase, keine Verknüpfung. */
    CONTAINS("Einzelner Begriff oder Phrase"),

    /** Beide Operanden müssen vorkommen. */
    AND("Beide Begriffe müssen vorkommen"),

    /** Mindestens ein Operand muss vorkommen. */
    OR("Mindestens ein Begriff muss vorkommen"),

    /** CTXSYS MINUS - schließt Treffer aus. */
    MINUS("Schließt Treffer mit diesem Begriff aus"),

    /** Nähe-Suche: beide Begriffe innerhalb einer Wortdistanz. */
    NEAR("Begriffe müssen nah beieinander stehen"),

    /** Exakte Wortfolge in geschweiften Klammern. */
    PHRASE("Exakte Wortfolge"),

    /** Präfix-/Muster-Suche mit Sternchen. */
    WILDCARD("Muster-Suche, z. B. \"colo*\""),

    /** Unscharfe/ähnliche Schreibweise. */
    FUZZY("Ähnliche Schreibweisen (Tippfehler-tolerant)"),

    /** Score-Akkumulation mehrerer Begriffe (Komma-Operator). */
    ACCUM("Mehrere Begriffe, Relevanz wird addiert");

    private final String description;

    FTextQueryOperator(String description) {
        this.description = description;
    }

    /** Deutschsprachige Kurzbeschreibung, z. B. für eine Syntax-Hilfe in der UI. */
    public String getDescription() {
        return description;
    }
}
