package com.dan.fdatastream;

import java.awt.Color;
import java.awt.Font;

/**
 * Zustands-Bündel, das {@link FDataStream} pro Zelle an den
 * {@link FCapsuleRenderer} übergibt.
 *
 * <p>Bewusst eine Klasse mit öffentlichen Feldern statt vieler Methodenparameter:
 * die Instanz wird pro Paint-Durchlauf <b>wiederverwendet</b> (kein Allokations-
 * druck im 16&nbsp;ms-Timer). Renderer dürfen die Felder daher lesen, aber nicht
 * über den Aufruf hinaus speichern.</p>
 *
 * @author com.dan
 */
public final class FCellContext {

    /** Index in der aktuell sichtbaren (gefilterten/sortierten) Reihenfolge. */
    public int rowView;
    /** Zeilenindex im Model. */
    public int rowModel;

    /** Zeile ist selektiert. */
    public boolean selected;
    /** Hover-Fortschritt 0..1. */
    public double hover;
    /** Aufklapp-Fortschritt 0..1. */
    public double expand;
    /** Einblend-Fortschritt 0..1 (gestaffelter Auftritt). */
    public double appear;
    /** Wert-Änderungs-Puls 0..1, klingt ab. */
    public double pulse;
    /** Animierter Füllstand einer Liquid-Säule 0..1. */
    public double fill;
    /** Phase der Wellenbewegung in Radiant. */
    public double wavePhase;

    /** Textfarbe. */
    public Color text;
    /** Gedämpfte Textfarbe. */
    public Color muted;
    /** Primärfarbe (Türkis im Standard-Theme). */
    public Color primary;
    /** Akzentfarbe (Weinrot im Standard-Theme). */
    public Color accent;
    /** Statusfarbe dieser Zeile. */
    public Color status;

    /** Schrift für Werte. */
    public Font font;
    /** Kleine Schrift für Labels/Einheiten. */
    public Font smallFont;

    public FCellContext() { }

    /** Setzt alle Animationsfelder zurück (vor Wiederverwendung). */
    public void resetAnimation() {
        hover = 0d;
        expand = 0d;
        appear = 1d;
        pulse = 0d;
        fill = 0d;
        selected = false;
    }
}
