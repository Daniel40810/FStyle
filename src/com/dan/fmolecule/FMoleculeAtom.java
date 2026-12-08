package com.dan.fmolecule;

import com.dan.ficons.FIcon;
import com.dan.ficons.FIconType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Ein Menuepunkt des {@link FMoleculeMenu} &mdash; im Molekuelbild ein Atom.
 *
 * <p>Atome koennen Kinder tragen; ein Klick auf ein solches Atom macht es zum
 * neuen Kern (Untermenue). Blaetter loesen stattdessen
 * {@link FMoleculeMenuListener#atomActivated} aus.</p>
 *
 * <p>Die Setter aendern den Zustand, benachrichtigen aber niemanden. Wer eine
 * Aenderung im laufenden Betrieb sichtbar machen will, nutzt die gleichnamigen
 * Methoden von {@link DefaultFMoleculeModel} &mdash; die feuern ein
 * PropertyChangeEvent und loesen den Repaint aus.</p>
 *
 * @author com.dan
 */
public class FMoleculeAtom {

    private final String id;
    private String label;
    private FIcon icon;
    private final List<FMoleculeAtom> children = new ArrayList<FMoleculeAtom>();
    private boolean enabled = true;
    private int badgeCount;
    private Object userObject;

    /**
     * @param id    eindeutige Kennung (nicht null)
     * @param label Anzeigetext
     * @param icon  Glyph, typischerweise eine {@link FIconType}-Konstante; darf null sein
     */
    public FMoleculeAtom(String id, String label, FIcon icon) {
        if (id == null) {
            throw new IllegalArgumentException("id darf nicht null sein");
        }
        this.id = id;
        this.label = label == null ? id : label;
        this.icon = icon;
    }

    /** Blatt-Atom. */
    public static FMoleculeAtom of(String id, String label, FIcon icon) {
        return new FMoleculeAtom(id, label, icon);
    }

    /** Atom mit Untermenue. */
    public static FMoleculeAtom group(String id, String label, FIcon icon, FMoleculeAtom... children) {
        FMoleculeAtom a = new FMoleculeAtom(id, label, icon);
        if (children != null) {
            a.children.addAll(Arrays.asList(children));
        }
        return a;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? id : label;
    }

    public FIcon getIcon() {
        return icon;
    }

    public void setIcon(FIcon icon) {
        this.icon = icon;
    }

    /** Unveraenderliche Sicht auf die Kinder. */
    public List<FMoleculeAtom> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public FMoleculeAtom addChild(FMoleculeAtom child) {
        if (child != null && child != this) {
            children.add(child);
        }
        return this;
    }

    public boolean removeChild(String childId) {
        for (int i = 0; i < children.size(); i++) {
            if (children.get(i).getId().equals(childId)) {
                children.remove(i);
                return true;
            }
        }
        return false;
    }

    public boolean hasChildren() {
        return !children.isEmpty();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** Zaehler-Badge am Atom; 0 = kein Badge. */
    public int getBadgeCount() {
        return badgeCount;
    }

    public void setBadgeCount(int badgeCount) {
        this.badgeCount = Math.max(0, badgeCount);
    }

    /** Freie Nutzlast des Aufrufers (Action, Kommando-Objekt, Datensatz ...). */
    public Object getUserObject() {
        return userObject;
    }

    public void setUserObject(Object userObject) {
        this.userObject = userObject;
    }

    /** Sucht in diesem Teilbaum (inklusive sich selbst) nach einer Id. */
    public FMoleculeAtom findById(String searchId) {
        if (searchId == null) {
            return null;
        }
        if (id.equals(searchId)) {
            return this;
        }
        for (int i = 0; i < children.size(); i++) {
            FMoleculeAtom hit = children.get(i).findById(searchId);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return "FMoleculeAtom[" + id + ", " + label + (hasChildren() ? ", " + children.size() + " Kinder]" : "]");
    }
}
