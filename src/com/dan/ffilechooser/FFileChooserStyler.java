package com.dan.ffilechooser;

import com.dan.fstyle.FTheme;
import com.dan.ftable.FTableDensity;
import java.awt.Color;

/**
 * Aussehens-Preset für {@link FFileChooser}: Farben des Fensters, Dichte der Liste, Breite der Spalten links und
 * rechts. Mit {@link FFileChooser#setDefaultStyler(FFileChooserStyler)} gilt es für jeden neuen Dateidialog der
 * Anwendung, mit {@link FFileChooserBuilder#styler(FFileChooserStyler)} für einen.
 *
 * <p>Wer mehr braucht – etwa die Komponenten des Dialogs mit dem Färber der eigenen Anwendung einfärben –,
 * überschreibt {@link #apply(FFileChooser)} und ruft {@code super.apply(fc)}.</p>
 */
public class FFileChooserStyler {

    /** Grund des Fensters; {@code null}: der Hintergrund des Themas. */
    public Color paneColor;
    /** Verlauf der Titelleiste von links; {@code null}: wie {@code FDialog}. */
    public Color taskbarColor1;
    /** Verlauf der Titelleiste nach rechts; {@code null}: wie {@code FDialog}. */
    public Color taskbarColor2;
    /** Zeilenhöhe der Liste. */
    public FTableDensity density = FTableDensity.COMPACT;
    /** Breite der Orte links in Pixeln; 0 blendet sie aus. */
    public int placesWidth = 168;
    /** Breite der Vorschau rechts in Pixeln. */
    public int previewWidth = 220;

    public FFileChooserStyler() {
    }

    public void apply(FFileChooser fc) {
        fc.setComponentPaneColor(paneColor != null ? paneColor : FTheme.getInstance().getBackground());
        if (taskbarColor1 != null && taskbarColor2 != null) {
            fc.setTaskbarColors(taskbarColor1, taskbarColor2);
        }
        fc.setListDensity(density);
        fc.setPlacesWidth(placesWidth);
        fc.setPreviewWidth(previewWidth);
    }

    /** Alles nach dem Thema, die Vorgabe. */
    public static FFileChooserStyler fromTheme() {
        return new FFileChooserStyler();
    }

    /** Luftiger: höhere Zeilen, breitere Spalten – für große Bildschirme oder Finger. */
    public static FFileChooserStyler comfortable() {
        FFileChooserStyler s = new FFileChooserStyler();
        s.density = FTableDensity.NORMAL;
        s.placesWidth = 200;
        s.previewWidth = 280;
        return s;
    }

    /** Ohne die Orte links: nur Pfad, Liste und Namensfeld. */
    public static FFileChooserStyler plain() {
        FFileChooserStyler s = new FFileChooserStyler();
        s.placesWidth = 0;
        return s;
    }
}
