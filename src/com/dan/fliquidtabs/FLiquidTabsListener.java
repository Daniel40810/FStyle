package com.dan.fliquidtabs;

/**
 * Ereignisse der {@link FLiquidTabBar} bzw. des {@link FLiquidTabs}-Containers.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FLiquidTabsListener {

    /** Die Auswahl hat gewechselt; der Tropfen beginnt seine Reise. */
    void tabSelected(FLiquidTabBar bar, int index, FLiquidTab tab);

    /**
     * Auf das Schließen-Kreuz eines Tabs wurde geklickt.
     *
     * @return {@code true}, wenn der Tab entfernt werden darf
     */
    boolean tabClosing(FLiquidTabBar bar, int index, FLiquidTab tab);

    /** Der Tropfen ist am Ziel angekommen und hat ausgewobbelt. */
    void transitionFinished(FLiquidTabBar bar, int index);

    /** Das Chevron wurde geklickt (Überlauf-Liste anfordern). */
    void overflowRequested(FLiquidTabBar bar);

    /**
     * Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird.
     * {@link #tabClosing} erlaubt das Schließen standardmäßig.
     */
    class Adapter implements FLiquidTabsListener {
        @Override public void tabSelected(FLiquidTabBar bar, int index, FLiquidTab tab) { }
        @Override public boolean tabClosing(FLiquidTabBar bar, int index, FLiquidTab tab) { return true; }
        @Override public void transitionFinished(FLiquidTabBar bar, int index) { }
        @Override public void overflowRequested(FLiquidTabBar bar) { }
    }
}
