package com.dan.fribbon;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;

import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reine Datenstruktur fuer eine einzelne Ribbon-Action. Traegt keine Swing-Komponente,
 * sondern nur Icon, Anzeigename (auch Tooltip), Listener und optionale Unter-Actions
 * (Dropdown/Split-Button). {@link FRibbon} rendert daraus die eigentlichen
 * {@code FIconComponent}-Kindkomponenten.
 */
public class FRibbonAction {

    private final FIcon icon;
    private final String label;
    private final ActionListener listener;
    private final List<FRibbonAction> dropdownItems = new ArrayList<>();
    private boolean enabled = true;
    private Character mnemonic;

    public FRibbonAction(FIconType icon, String label, ActionListener listener) {
        this((FIcon) icon, label, listener);
    }

    public FRibbonAction(FIcon icon, String label, ActionListener listener) {
        if (icon == null) {
            throw new IllegalArgumentException("icon darf nicht null sein");
        }
        this.icon = icon;
        this.label = label;
        this.listener = listener;
    }

    /** Setzt eine Liste von Unter-Actions; die Action erhaelt dadurch einen Dropdown-Chevron. */
    public FRibbonAction withDropdown(List<FRibbonAction> items) {
        dropdownItems.clear();
        if (items != null) {
            dropdownItems.addAll(items);
        }
        return this;
    }

    /** Alt+Taste zur Aktivierung, z. B. 'F' fuer Alt+F. */
    public FRibbonAction withMnemonic(char c) {
        this.mnemonic = Character.toUpperCase(c);
        return this;
    }

    public FRibbonAction withEnabled(boolean e) {
        this.enabled = e;
        return this;
    }

    public FIcon getIcon() {
        return icon;
    }

    public String getLabel() {
        return label;
    }

    public ActionListener getListener() {
        return listener;
    }

    public List<FRibbonAction> getDropdownItems() {
        return Collections.unmodifiableList(dropdownItems);
    }

    public boolean hasDropdown() {
        return !dropdownItems.isEmpty();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Character getMnemonic() {
        return mnemonic;
    }
}
