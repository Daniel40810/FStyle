package com.dan.flistbox;

/**
 * Art, wie eine selektierte Zeile in der {@link FListBox} hervorgehoben wird.
 *
 * <ul>
 *   <li>{@link #FILL} &mdash; getönte Glas-Füllung (Türkis&rarr;Weinrot) + Rim + Akzent-Balken.</li>
 *   <li>{@link #BAR}  &mdash; nur linker Akzent-Balken + sehr dezente Füllung.</li>
 *   <li>{@link #GLOW} &mdash; Füllung + weicher innerer Glanz/Glow am Rand.</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FSelectionStyle {
    FILL,
    BAR,
    GLOW
}
