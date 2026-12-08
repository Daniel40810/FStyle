package com.dan.fdbconnection;

import com.dan.ficons.FIconType;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.beans.BeanInfo;
import java.beans.SimpleBeanInfo;

/**
 * NetBeans-Palette-Icon für {@link FDatabaseConnectionPanel}.
 *
 * <p>Nutzt das vorhandene {@link FIconType#DATABASE}-Glyph statt eines neuen
 * Icons — das Panel <i>ist</i> im Kern ein Datenbank-Verbindungswerkzeug,
 * ein eigenes Icon würde nur duplizieren.</p>
 */
public class FDatabaseConnectionPanelBeanInfo extends SimpleBeanInfo {

    @Override
    public Image getIcon(int kind) {
        int dim = (kind == BeanInfo.ICON_COLOR_16x16 || kind == BeanInfo.ICON_MONO_16x16) ? 16 : 32;
        BufferedImage img = FIconType.DATABASE.toImage(dim);
        return img;
    }
}
