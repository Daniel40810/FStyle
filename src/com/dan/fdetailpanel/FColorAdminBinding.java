package com.dan.fdetailpanel;

import com.dan.fdal.color.ColorAdminDAO;
import com.dan.fdal.color.ColorDTO;
import com.dan.fdetailpanel.FDetailModelBuilder;
import com.dan.fdetailpanel.FFieldConverter;
import com.dan.fdetailpanel.FFieldValidator;

import java.awt.Color;
import java.util.function.Consumer;

/**
 * Verbindet {@code FDetailPanel}-Felder vom Typ {@code FFieldType.COLOR} mit
 * {@link ColorAdminDAO}: Hex-Text-Konvertierung, Validierung und ein
 * {@code onChange}-Hook, der eine neu editierte Farbe sofort als
 * Geometrie-Färbung persistiert (kein Speichern-Knopf nötig, analog zum
 * FSpatialMap-Layer-Panel).
 *
 * <p><b>Wichtig aus dem FDetailPanel-Kontrollfluss (verifiziert per Bytecode):</b>
 * {@code DefaultFDetailField.setValue(Object)} prüft zuerst den Validator, setzt
 * den Wert erst danach und ruft <i>unmittelbar im Anschluss</i> {@code onChange}
 * auf &mdash; nicht erst bei {@code commit()}. Der {@link #VALID_COLOR}-Validator
 * ist deshalb Pflicht: er fängt ungültige Hex-Eingaben (die
 * {@link #HEX_CONVERTER} als {@code null} zurückgibt) ab, bevor sie überhaupt
 * gesetzt und weitergereicht würden.</p>
 *
 * <pre>{@code
 * ColorAdminDAO dao = new ColorAdminDAO(jdbcUrl, user, pwd);
 *
 * FDetailModel model = new FDetailModelBuilder()
 *     .title("Feature-Details")
 *     .field("color").label("Farbe")
 *         .color(currentColor)
 *         .converter(FColorAdminBinding.HEX_CONVERTER)
 *         .validator(FColorAdminBinding.VALID_COLOR)
 *         .onChange(FColorAdminBinding.persistToGeometry(dao, "STADTTEILE_KOELN", "ALTSTADT"))
 *     .and()
 *     .build();
 * }</pre>
 *
 * @author com.dan
 */
public final class FColorAdminBinding {

    private FColorAdminBinding() { }

    // -------------------------------------------------------- Hex-Konverter

    /**
     * Wandelt {@link Color} in {@code #RRGGBB} (opak) bzw. {@code #AARRGGBB}
     * (mit Alpha) Hex-Text um und zurück &mdash; kompatibel zum Hex-Format, das
     * {@code ColorDTO.getHexRgb()}/{@code getHexRgba()} liefert.
     *
     * <p>{@link #fromDisplay(String)} liefert bei ungültiger Eingabe {@code null}
     * statt zu werfen &mdash; erst der gekoppelte {@link #VALID_COLOR}-Validator
     * entscheidet, ob das als Fehler angezeigt wird (Wiggle + rote Kontur im
     * FDetailPanel).</p>
     */
    public static final FFieldConverter HEX_CONVERTER = new FFieldConverter() {
        @Override
        public String toDisplay(Object value) {
            if (!(value instanceof Color)) {
                return "";
            }
            Color c = (Color) value;
            if (c.getAlpha() == 255) {
                return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
            }
            return String.format("#%02X%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha());
        }

        @Override
        public Object fromDisplay(String text) {
            if (text == null) {
                return null;
            }
            String t = text.trim();
            if (t.startsWith("#")) {
                t = t.substring(1);
            }
            try {
                if (t.length() == 6) {
                    int rgb = Integer.parseInt(t, 16);
                    return new Color(rgb);
                }
                if (t.length() == 8) {
                    int r = Integer.parseInt(t.substring(0, 2), 16);
                    int g = Integer.parseInt(t.substring(2, 4), 16);
                    int b = Integer.parseInt(t.substring(4, 6), 16);
                    int a = Integer.parseInt(t.substring(6, 8), 16);
                    return new Color(r, g, b, a);
                }
            } catch (NumberFormatException ignored) {
                // fällt durch zu return null
            }
            return null;
        }
    };

    // -------------------------------------------------------- Validator

    /** Lässt nur echte {@link Color}-Werte durch (fängt das {@code null} eines ungültigen Hex-Strings ab). */
    public static final FFieldValidator VALID_COLOR = new FFieldValidator() {
        @Override
        public boolean isValid(Object value) {
            return value instanceof Color;
        }

        @Override
        public String getErrorMessage(Object value) {
            return "Ungültige Farbe — erwartet #RRGGBB oder #RRGGBBAA";
        }
    };

    // -------------------------------------------------------- Persistenz-Hook

    /**
     * Wie {@link #persistToGeometry(ColorAdminDAO, String, String, String, int)},
     * ohne Paletteneinschränkung und ohne Toleranz (jede Farbe, die nicht exakt
     * einer vorhandenen entspricht, wird per {@code insertColor()} neu angelegt).
     */
    public static Consumer<Object> persistToGeometry(
            ColorAdminDAO dao, String layerName, String featureId) {
        return persistToGeometry(dao, layerName, featureId, null, 0);
    }

    /**
     * Baut einen {@code onChange}-Handler für ein COLOR-Feld: die neu gesetzte
     * {@link Color} wird über {@link ColorAdminDAO#nearestColor} gegen vorhandene
     * Farben geprüft (optional auf eine Palette eingeschränkt) und bei
     * hinreichender Nähe ({@code maxRgbDistanceSquared}) wiederverwendet, sonst
     * per {@link ColorAdminDAO#insertColor} neu angelegt. Anschließend wird die
     * Zuordnung über {@link ColorAdminDAO#assignColorToGeometry} geschrieben.
     *
     * @param dao                    ColorAdmin-DAO
     * @param layerName              Layer/Tabellenbezeichner für die Geometrie-Zuordnung
     * @param featureId              Feature-Kennung für die Geometrie-Zuordnung
     * @param paletteName            Palette einschränken, oder {@code null} für alle Farben
     * @param maxRgbDistanceSquared  Toleranz im quadrierten euklidischen RGB-Abstand
     *                               (0 = nur exakte Treffer wiederverwenden)
     */
    public static Consumer<Object> persistToGeometry(
            final ColorAdminDAO dao, final String layerName, final String featureId,
            final String paletteName, final int maxRgbDistanceSquared) {
        if (dao == null) {
            throw new IllegalArgumentException("dao darf nicht null sein");
        }
        if (layerName == null || layerName.trim().isEmpty()) {
            throw new IllegalArgumentException("layerName darf nicht leer sein");
        }
        if (featureId == null || featureId.trim().isEmpty()) {
            throw new IllegalArgumentException("featureId darf nicht leer sein");
        }
        return new Consumer<Object>() {
            @Override
            public void accept(Object newValue) {
                if (!(newValue instanceof Color)) {
                    return; // VALID_COLOR sollte das bereits verhindert haben
                }
                Color c = (Color) newValue;
                int colorId = resolveColorId(dao, c, paletteName, maxRgbDistanceSquared);
                dao.assignColorToGeometry(layerName, featureId, colorId);
            }
        };
    }

    private static int resolveColorId(ColorAdminDAO dao, Color c, String paletteName, int maxDistSq) {
        ColorDTO nearest = dao.nearestColor(c.getRed(), c.getGreen(), c.getBlue(), paletteName);
        if (nearest != null) {
            int dr = nearest.getR() - c.getRed();
            int dg = nearest.getG() - c.getGreen();
            int db = nearest.getB() - c.getBlue();
            int distSq = dr * dr + dg * dg + db * db;
            if (distSq <= maxDistSq) {
                return nearest.getColorId();
            }
        }
        String name = "custom_" + String.format("%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
        return dao.insertColor(name, c);
    }

    // -------------------------------------------------------- Bequeme Kurzform

    /**
     * Legt in einem Aufruf ein vollständig verdrahtetes COLOR-Feld an: Typ, Konverter,
     * Validator und Live-Persistenz-Hook. Entspricht
     * {@code builder.field(name).color(initial).converter(HEX_CONVERTER)
     *      .validator(VALID_COLOR).onChange(persistToGeometry(...))}.
     *
     * @return der {@code FFieldBuilder} zum Weiterverketten (z. B. {@code .label(...).and()})
     */
    public static FDetailModelBuilder.FFieldBuilder colorField(
            FDetailModelBuilder builder, String fieldName, Color initialValue,
            ColorAdminDAO dao, String layerName, String featureId) {
        return builder.field(fieldName)
                .color(initialValue)
                .converter(HEX_CONVERTER)
                .validator(VALID_COLOR)
                .onChange(persistToGeometry(dao, layerName, featureId));
    }
}
