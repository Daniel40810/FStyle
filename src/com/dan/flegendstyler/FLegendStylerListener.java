package com.dan.flegendstyler;

import com.dan.fmaplegend.FLayerEntry;

/** Ereignisse des {@link FLegendStyler}. */
public interface FLegendStylerListener {

    /** Eine Farbgruppe wurde auf einen Legenden-Layer angewendet. */
    default void groupApplied(FLayerEntry targetLayer, FColorGroup group) {
    }

    /** Eine Farbgruppe wurde umbenannt oder ihre Einträge wurden geändert. */
    default void groupEdited(FColorGroup group) {
    }
}
