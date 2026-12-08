package com.dan.fwizard;

import javax.swing.JComponent;
import java.util.function.Supplier;

/**
 * Ein Schritt im {@link FWizard}. Trägt Titel (für Indikator/Tooltip), Inhalt
 * (beliebige {@link JComponent}) und einen optionalen Validator.
 * <p>
 * Der Validator liefert {@code null}, wenn der Schritt gültig ist, sonst eine
 * Fehlermeldung, die im Button-Bereich angezeigt wird (bricht die
 * "Weiter"-Navigation ab).
 */
public class FWizardStep {

    private final String title;
    private final JComponent content;
    private Supplier<String> validator = () -> null;

    public FWizardStep(String title, JComponent content) {
        if (title == null) {
            throw new IllegalArgumentException("title darf nicht null sein");
        }
        if (content == null) {
            throw new IllegalArgumentException("content darf nicht null sein");
        }
        this.title = title;
        this.content = content;
    }

    /** Fluent: liefert {@code null} bei Gültigkeit, sonst eine Fehlermeldung. */
    public FWizardStep validator(Supplier<String> validator) {
        this.validator = validator != null ? validator : () -> null;
        return this;
    }

    public String getTitle() {
        return title;
    }

    public JComponent getContent() {
        return content;
    }

    /** {@code null} = gültig, sonst Fehlermeldung. */
    public String validate() {
        return validator.get();
    }
}
