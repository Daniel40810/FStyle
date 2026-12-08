package com.dan.ftabpane;

/**
 * Erscheinungsbild-Variante eines Tabs im "ReagenzglasBar"-Stil.
 *
 * <ul>
 *   <li>{@link #FILL}    — aktiver/hover Tab voll mit Glas-Gradient gefüllt.</li>
 *   <li>{@link #OUTLINE} — nur Glasrand sichtbar, sehr dezente Füllung.</li>
 *   <li>{@link #GLOW}    — keine Füllung, nur ein weiches Glühen + Akzent-Unterstrich.</li>
 * </ul>
 *
 * <p>Enums sind JavaBean-/Palette-freundlich: NetBeans bietet sie automatisch
 * als Dropdown im Property-Sheet an.</p>
 *
 * @author com.dan
 */
public enum FTabStyle {
    FILL,
    OUTLINE,
    GLOW
}
