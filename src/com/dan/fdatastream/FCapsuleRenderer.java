package com.dan.fdatastream;

import java.awt.Graphics2D;

/**
 * Malt den Inhalt <b>einer</b> Zelle innerhalb einer Kapsel.
 *
 * <p>Der Renderer bekommt ein fertig geclipptes Rechteck und darf darin frei
 * malen. Kapselkörper, Glas, Rim, Schatten und alle Kapsel-Animationen sind
 * bereits gezeichnet — hier geht es nur um den Zellinhalt.</p>
 *
 * <p>Wichtig: {@code g2} ist eine <b>Kopie</b> pro Zelle; Paint/Stroke/Composite
 * dürfen verändert werden, ohne sie zurückzusetzen.</p>
 *
 * @author com.dan
 * @see FDefaultCapsuleRenderer
 */
public interface FCapsuleRenderer {

    /**
     * @param g2    Zeichenkontext (Antialiasing aktiv, auf die Zelle geclippt)
     * @param owner die Komponente (für Theme-Farben und Geometrie)
     * @param lane  Spaltendefinition
     * @param value Rohwert aus dem Model
     * @param x     linke Kante der Zelle
     * @param y     obere Kante der Zelle
     * @param w     Breite der Zelle
     * @param h     Höhe der Zelle
     * @param ctx   Animations- und Farbzustand (wiederverwendet, nicht speichern)
     */
    void paintCell(Graphics2D g2, FDataStream owner, FLane lane, Object value,
                   int x, int y, int w, int h, FCellContext ctx);
}
