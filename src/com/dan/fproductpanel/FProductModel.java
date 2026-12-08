package com.dan.fproductpanel;

import java.util.List;

/**
 * Datenvertrag für eine {@link FProductPanel}-Karte.
 *
 * <p>Das Panel liest <em>ausschließlich</em> über dieses Interface — analog zum
 * {@code setModel()}-Muster der übrigen ReagenzglasBar-Datenkomponenten
 * (FBarChart, FPieChart, FTree …). So lassen sich Karten aus beliebigen
 * Backends (Oracle, REST, statische Listen) speisen, ohne das Panel zu
 * verändern.</p>
 *
 * <p>Eine fertige, veränderbare Standard-Implementierung mit Builder-Stil
 * liefert {@link FProductModelImpl}.</p>
 *
 * @author ReagenzglasBar / com.dan
 */
public interface FProductModel {

    /** Titel/Tarifname, z. B. {@code "PRO"}. */
    String getTitle();

    /** Preis als Dezimalzahl, z. B. {@code 99.99}. */
    double getPrice();

    /** Währungssymbol, das vor dem Preis steht, z. B. {@code "€"} oder {@code "$"}. */
    String getCurrencySymbol();

    /** Optionaler Zusatz hinter dem Preis, z. B. {@code "/ Monat"}. Darf {@code null} sein. */
    String getPriceSuffix();

    /** Beschriftung des Kauf-Buttons, z. B. {@code "Jetzt kaufen"}. */
    String getButtonLabel();

    /** Feature-Zeilen der Karte (nie {@code null}; ggf. leere Liste). */
    List<FProductFeature> getFeatures();
}
