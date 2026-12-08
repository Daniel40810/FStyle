package com.dan.fgeoattr;

import com.dan.fdal.color.ColorAdminDAO;
import com.dan.fdal.color.ColorDTO;
import com.dan.fdal.color.PaletteDTO;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link FColorAdminBinding} auf Basis des echten
 * {@code com.dan.fdal.color.ColorAdminDAO} (Oracle-Schema COLOR_ADMIN).
 *
 * Die Farbauswahl kann entweder aus einer benannten Palette
 * ({@code CA_PALETTE}), aus einem Tag ({@code CA_TAG}) oder aus allen
 * Farben kommen — je nach gewähltem Konstruktor.
 */
public class ColorAdminDaoBinding implements FColorAdminBinding {

    private final ColorAdminDAO dao;
    private final String paletteName;
    private final String tagName;

    /** Alle Farben aus {@code CA_COLOR} zur Auswahl. */
    public ColorAdminDaoBinding(ColorAdminDAO dao) {
        this(dao, null, null);
    }

    /** Nur Farben einer bestimmten Palette bzw. eines Tags (jeweils null = ignorieren). */
    public ColorAdminDaoBinding(ColorAdminDAO dao, String paletteName, String tagName) {
        if (dao == null) {
            throw new IllegalArgumentException("dao darf nicht null sein");
        }
        this.dao = dao;
        this.paletteName = paletteName;
        this.tagName = tagName;
    }

    @Override
    public List<ColorOption> availableColors() {
        List<ColorOption> options = new ArrayList<>();
        if (paletteName != null) {
            PaletteDTO palette = dao.findPaletteByName(paletteName);
            if (palette != null) {
                for (ColorDTO c : palette.getColors()) {
                    options.add(toOption(c));
                }
            }
            return options;
        }
        List<ColorDTO> colors = tagName != null ? dao.findColorsByTag(tagName) : dao.findAllColors();
        for (ColorDTO c : colors) {
            options.add(toOption(c));
        }
        return options;
    }

    @Override
    public ColorOption findAssignedColor(String layerName, String featureId) {
        ColorDTO c = dao.findColorForGeometry(layerName, featureId);
        return c == null ? null : toOption(c);
    }

    @Override
    public void assignColor(String layerName, String featureId, int colorId) {
        dao.assignColorToGeometry(layerName, featureId, colorId);
    }

    private static ColorOption toOption(ColorDTO c) {
        return new ColorOption(c.getColorId(), c.getColorName(), c.toColor());
    }
}
