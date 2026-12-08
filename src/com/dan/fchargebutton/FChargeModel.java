package com.dan.fchargebutton;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag des {@link FChargeButton}: der gespeicherte Ladezustand.
 *
 * <p>Die Komponente rendert ausschließlich aus diesem Model. Dadurch lässt sich
 * derselbe Button entweder <i>interaktiv</i> laden (Nutzer hält gedrückt) oder
 * als reines <i>Anzeigeinstrument</i> an eine externe Größe hängen &mdash;
 * Akkustand, Kontingent, Fortschritt, Puffer-Füllung. Man setzt dann einfach
 * {@link #setLevel(double)} von außen und schaltet
 * {@code FChargeButton.setChargeInteractive(false)}.</p>
 *
 * <p>Änderungen werden über {@link java.beans.PropertyChangeSupport}
 * propagiert. Gefeuerte Properties:</p>
 * <ul>
 *   <li>{@code "level"} &mdash; Ladepegel 0..1</li>
 *   <li>{@code "stage"} &mdash; erreichte Stufe 0..{@link #getStages()}</li>
 * </ul>
 *
 * @author com.dan
 */
public interface FChargeModel {

    /** Ladepegel, 0.0 (leer) bis 1.0 (voll). */
    double getLevel();

    /** Setzt den Ladepegel; Werte außerhalb [0,1] werden geklemmt. */
    void setLevel(double level);

    /**
     * Anzahl der Raststufen (&ge;&nbsp;1). Bei {@code stages == 3} rastet der
     * Button bei 1/3, 2/3 und 3/3 ein und meldet jeweils
     * {@link FChargeListener#stageReached}.
     */
    int getStages();

    void setStages(int stages);

    /**
     * Aktuell erreichte Stufe: {@code 0} = noch keine, {@link #getStages()} =
     * voll geladen.
     */
    int getCurrentStage();

    /** Ladepegel, bei dem Stufe {@code stage} (1-basiert) beginnt. */
    double levelOfStage(int stage);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
