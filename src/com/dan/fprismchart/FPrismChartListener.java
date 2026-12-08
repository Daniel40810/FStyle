package com.dan.fprismchart;

import java.util.EventListener;

/**
 * Beobachtet Hover- und Auswahlwechsel im {@link FPrismChart}.
 *
 * @author com.dan
 */
public interface FPrismChartListener extends EventListener {

    /**
     * @param source Quelle des Ereignisses
     * @param index  Index des Strahls unter dem Mauszeiger, oder {@code -1}
     */
    void rayHovered(FPrismChart source, int index);

    /**
     * @param source Quelle des Ereignisses
     * @param index  Index des ausgewählten Strahls, oder {@code -1} bei Abwahl
     */
    void raySelected(FPrismChart source, int index);
}
