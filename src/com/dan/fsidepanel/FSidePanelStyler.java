package com.dan.fsidepanel;

/** Wiederverwendbares Preset für {@link FSidePanel}. */
public final class FSidePanelStyler {

    public int panelWidth = 240;
    public boolean modal = false;
    public FDrawerEdge edge = FDrawerEdge.LEFT;

    public FSidePanelStyler() {
    }

    public void apply(FSidePanel panel) {
        panel.setPanelWidth(panelWidth);
        panel.setModal(modal);
        panel.setEdge(edge);
    }

    /** Docked-Sidebar: eigene Breite animiert, kein Scrim, kein Overlay. */
    public static FSidePanelStyler docked() {
        FSidePanelStyler s = new FSidePanelStyler();
        s.modal = false;
        return s;
    }

    /** Modales Overlay mit Scrim, für JLayeredPane über dem Content. */
    public static FSidePanelStyler modalOverlay() {
        FSidePanelStyler s = new FSidePanelStyler();
        s.modal = true;
        return s;
    }

    public static FSidePanelStyler fromRight() {
        FSidePanelStyler s = new FSidePanelStyler();
        s.modal = true;
        s.edge = FDrawerEdge.RIGHT;
        return s;
    }
}
