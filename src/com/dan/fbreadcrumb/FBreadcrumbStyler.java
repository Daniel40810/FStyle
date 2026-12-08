package com.dan.fbreadcrumb;

import com.dan.fstyle.FFontRole;

/**
 * Wiederverwendbares Aussehens-Preset für {@link FBreadcrumb}, analog zu
 * {@code FIconButtonStyler}. Mutiert keine Models, startet keine Timer —
 * setzt nur Bean-Properties der Ziel-Komponente in einem Aufruf.
 */
public final class FBreadcrumbStyler {

    public FFontRole fontRole = FFontRole.LABEL;
    public boolean hoverGlowEnabled = true;
    public int maxVisibleItems = 0;

    public FBreadcrumbStyler() {
    }

    public void apply(FBreadcrumb b) {
        b.setFontRole(fontRole);
        b.setHoverGlowEnabled(hoverGlowEnabled);
        b.setMaxVisibleItems(maxVisibleItems);
    }

    public FBreadcrumb build() {
        FBreadcrumb b = new FBreadcrumb();
        apply(b);
        return b;
    }

    /** Kompakt für Toolbars/Statusleisten: CAPTION-Schrift, kein Overflow-Limit. */
    public static FBreadcrumbStyler compact() {
        FBreadcrumbStyler s = new FBreadcrumbStyler();
        s.fontRole = FFontRole.CAPTION;
        return s;
    }

    /** Standard für Panel-Kopfzeilen (z. B. FLayerPanel-Header). */
    public static FBreadcrumbStyler standard() {
        return new FBreadcrumbStyler();
    }

    /** Für schmale Sidebar-Bereiche: begrenzt auf 3 sichtbare Einträge + Overflow-Menü. */
    public static FBreadcrumbStyler narrow() {
        FBreadcrumbStyler s = new FBreadcrumbStyler();
        s.maxVisibleItems = 3;
        return s;
    }
}
