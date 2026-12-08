package com.dan.fscrollbar;

import javax.swing.JScrollBar;

/**
 * FScrollBar — JScrollBar mit dauerhaft installiertem FScrollBarUI.
 * updateUI() stellt den Custom-Delegate immer wieder her,
 * egal welches L&F aktiv ist.
 */
public class FScrollBar extends JScrollBar {

    public FScrollBar() {
        this(VERTICAL);
    }

    public FScrollBar(int orientation) {
        super(orientation);
        setOpaque(false);
        updateUI();
    }

    @Override
    public void updateUI() {
        setUI(new FScrollBarUI());
    }
}
