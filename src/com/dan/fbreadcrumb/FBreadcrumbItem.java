package com.dan.fbreadcrumb;

/**
 * Unveränderlicher Eintrag einer {@link FBreadcrumb}-Spur.
 * <p>
 * Trägt ein optionales {@code userObject} (z. B. eine Layer-ID, ein Datei-Handle,
 * ein Domänenobjekt), das beim Klick über
 * {@link FBreadcrumb.BreadcrumbListener#breadcrumbClicked(FBreadcrumbItem, int)}
 * zurückgegeben wird, ohne dass der Aufrufer selbst einen Index-zu-Objekt-Mapping
 * pflegen muss.
 */
public final class FBreadcrumbItem {

    private final String label;
    private final boolean clickable;
    private final Object userObject;

    public FBreadcrumbItem(String label) {
        this(label, true, null);
    }

    public FBreadcrumbItem(String label, boolean clickable) {
        this(label, clickable, null);
    }

    public FBreadcrumbItem(String label, boolean clickable, Object userObject) {
        if (label == null) {
            throw new IllegalArgumentException("label darf nicht null sein");
        }
        this.label = label;
        this.clickable = clickable;
        this.userObject = userObject;
    }

    public String getLabel() {
        return label;
    }

    public boolean isClickable() {
        return clickable;
    }

    public Object getUserObject() {
        return userObject;
    }

    @Override
    public String toString() {
        return label;
    }
}
