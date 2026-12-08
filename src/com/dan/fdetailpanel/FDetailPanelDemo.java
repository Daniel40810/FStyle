package com.dan.fdetailpanel;

import com.dan.fframe.FFrame;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FThemePreset;

import com.dan.fcombobox.FComboBox;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.Arrays;

/**
 * Demo für {@link FDetailPanel}: Tdf-Map-Feature-Details mit allen Feldtypen,
 * Inline-Editing, Wiggle-Fehlerpfad, Styler-Presets und Theme-Umschaltung.
 * NICHT Teil des Bibliotheks-JARs.
 */
public class FDetailPanelDemo {

    enum LayerModus { AUTO, MANUELL, GESPERRT }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { start(); }
        });
    }

    private static void start() {
        final FDetailModel feature = new FDetailModelBuilder()
                .title("Feature: KI_0347")
                .subtitle("Polygon · 47 Vertices · Layer Gemeinden")
                .accent(new Color(0x22, 0x8B, 0x22))
                .field("name").label("Name").string("Gemeinde Kiel").editable(true)
                    .validator(FFieldValidator.NOT_EMPTY)
                    .description("Anzeigename des Features — Enter übernimmt, Esc bricht ab")
                    .onChange(new java.util.function.Consumer<Object>() {
                        public void accept(Object v) {
                            System.out.println("→ DAO: updateFeatureName(" + v + ")");
                        }
                    }).and()
                .field("color").label("Farbe (ColorAdmin)").color(new Color(0x22, 0x8B, 0x22)).editable(true)
                    .description("Klick: Hex eingeben, z. B. #00B5AD").and()
                .field("vertices").label("Vertices").number(Integer.valueOf(47))
                    .description("Schreibgeschützt").and()
                .field("validFrom").label("Gültig ab").date(LocalDate.of(2025, 1, 1)).editable(true)
                    .description("ISO-Format yyyy-MM-dd — ungültige Eingabe wackelt!").and()
                .field("visible").label("Sichtbar").bool(true).editable(true)
                    .description("Klick toggelt").and()
                .field("mode").label("Modus").enumValue(LayerModus.AUTO).editable(true)
                    .description("Klick rotiert durch die Modi").and()
                .field("tags").label("Tags").list(Arrays.asList("terrain", "cool", "protected")).editable(true)
                    .description("Kommagetrennt editieren").and()
                .build();

        final FDetailPanel panel = FDetailPanelStyler.feature().build(feature);

        FFrame frame = new FFrame("FDetailPanel — Floating Feature Card");
        frame.getComponentPane().setBackground(FTheme.getInstance().getBackground());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        final FComboBox themes = new FComboBox(FThemePreset.values());
        themes.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                FTheme.getInstance().applyPreset((FThemePreset) themes.getSelectedItem());
                panel.playIntro();
            }
        });
        top.add(themes);
        frame.getComponentPane().add(top, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        frame.getComponentPane().add(scroll, BorderLayout.CENTER);

        frame.setPreferredFrameSize(new Dimension(430, 620));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
