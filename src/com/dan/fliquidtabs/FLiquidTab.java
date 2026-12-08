package com.dan.fliquidtabs;

import com.dan.ficons.FIcon;

import java.awt.Color;
import java.awt.Component;

/**
 * Ein Reiter der {@link FLiquidTabBar} bzw. des {@link FLiquidTabs}-Containers
 * &mdash; reiner Daten-Container.
 *
 * <p>Neben Beschriftung und Symbol trägt ein Tab optional einen Badge-Zähler,
 * eine eigene Tönung für den Quecksilber-Tropfen, ein Schließen-Kreuz und die
 * zugehörige Inhaltskomponente.</p>
 *
 * <p>JavaBean: public no-arg Konstruktor, Getter/Setter für alle Properties.</p>
 *
 * @author com.dan
 */
public class FLiquidTab {

    private String id;
    private String label = "";
    private String tooltip;
    private FIcon icon;
    private boolean enabled = true;
    private boolean closable;
    private int badgeCount;
    private Color tint;
    private Component content;
    private Object userObject;

    public FLiquidTab() { }

    public FLiquidTab(String label) {
        this.label = label;
    }

    public FLiquidTab(String label, FIcon icon) {
        this.label = label;
        this.icon = icon;
    }

    public FLiquidTab(String label, FIcon icon, Component content) {
        this.label = label;
        this.icon = icon;
        this.content = content;
    }

    // ============================================================== Properties

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    /** Hover-Text; fällt auf {@link #getLabel()} zurück, wenn nicht gesetzt. */
    public String getTooltip() { return tooltip != null ? tooltip : label; }
    public void setTooltip(String tooltip) { this.tooltip = tooltip; }

    public FIcon getIcon() { return icon; }
    public void setIcon(FIcon icon) { this.icon = icon; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    /** Zeigt ein Schließen-Kreuz, das beim Hover einblendet. */
    public boolean isClosable() { return closable; }
    public void setClosable(boolean closable) { this.closable = closable; }

    /** Zahl im Badge; {@code <= 0} blendet das Badge aus. */
    public int getBadgeCount() { return badgeCount; }
    public void setBadgeCount(int badgeCount) { this.badgeCount = badgeCount; }

    /** Individuelle Tönung des Tropfens; {@code null} = Farbe aus dem Styler. */
    public Color getTint() { return tint; }
    public void setTint(Color tint) { this.tint = tint; }

    /** Inhaltskomponente &mdash; nur vom {@link FLiquidTabs}-Container genutzt. */
    public Component getContent() { return content; }
    public void setContent(Component content) { this.content = content; }

    public Object getUserObject() { return userObject; }
    public void setUserObject(Object userObject) { this.userObject = userObject; }

    @Override
    public String toString() { return label; }
}
