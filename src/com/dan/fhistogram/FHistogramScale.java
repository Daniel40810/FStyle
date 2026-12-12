package com.dan.fhistogram;

/**
 * Was die Höhe einer Säule im {@link FHistogram} bedeutet. Als Enum ist die
 * Skala im NetBeans-Property-Sheet automatisch ein Dropdown.
 *
 * @author com.dan
 */
public enum FHistogramScale {
    /** Die Zahl der Werte in der Klasse. */
    COUNT,
    /** Der Anteil der Klasse an allen Werten, in Prozent. */
    SHARE
}
