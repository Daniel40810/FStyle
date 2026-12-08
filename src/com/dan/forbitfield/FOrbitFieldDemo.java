package com.dan.forbitfield;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fframe.FFrame;

/**
 * Demo fuer {@link FOrbitField}: zeigt die verschiedenen Presets, alle
 * Validierungs-Zustaende, einen Lade-Indikator und einen Shake-Fehler.
 *
 * @author com.dan
 */
public final class FOrbitFieldDemo {

    private FOrbitFieldDemo() { /* only main */ }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                FFrame frame = new FFrame("F Orbit Field — Demo");
                frame.setPreferredSize(new Dimension(720, 690));

                JPanel content = new JPanel(new BorderLayout(0, 12));
                content.setOpaque(false);
                content.setBorder(BorderFactory.createEmptyBorder(20, 28, 22, 28));

                content.add(buildHeader(), BorderLayout.NORTH);
                content.add(buildFieldGrid(), BorderLayout.CENTER);

                frame.getComponentPane().setLayout(new BorderLayout());
                frame.getComponentPane().add(content, BorderLayout.CENTER);
                frame.setVisible(true);
            }
        });
    }

    // =========================================================================

    private static JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel title = new JLabel("FOrbitField");
        title.setForeground(new Color(0xE7, 0xF6, 0xFF));
        title.setFont(title.getFont().deriveFont(24f).deriveFont(java.awt.Font.BOLD));
        JLabel sub = new JLabel("  •  A refined JTextField with orbital animations");
        sub.setForeground(new Color(0x8C, 0xE9, 0xE0));
        sub.setFont(sub.getFont().deriveFont(13f));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(title);
        row.add(sub);
        p.add(row, BorderLayout.WEST);
        return p;
    }

    private static JPanel buildFieldGrid() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(6, 0, 6, 0);

        // --- Cosmic: klassisches Feld -------------------------------------
        final FOrbitField cosmic = new FOrbitField("E-Mail");
        cosmic.setText("");
        grid.add(cosmic, gc); gc.gridy++;

        // --- Nebula: violette Alternative ---------------------------------
        final FOrbitField nebula = new FOrbitField("Benutzername");
        FOrbitFieldStyler.applyNebula(nebula);
        grid.add(nebula, gc); gc.gridy++;

        // --- Aurora: Erfolgsfarbe -----------------------------------------
        final FOrbitField aurora = new FOrbitField("Projekt-Slug");
        FOrbitFieldStyler.applyAurora(aurora);
        aurora.setText("orbit-field");
        aurora.setFieldState(FOrbitFieldState.VALID);
        grid.add(aurora, gc); gc.gridy++;

        // --- ReagenzglasBar-Preset ----------------------------------------
        final FOrbitField labor = new FOrbitField("Legacy-ID");
        FOrbitFieldStyler.applyReagenzglas(labor);
        grid.add(labor, gc); gc.gridy++;

        // --- Warning-State ------------------------------------------------
        final FOrbitField warn = new FOrbitField("Passwort");
        warn.setText("kurz");
        warn.setFieldState(FOrbitFieldState.WARNING);
        grid.add(warn, gc); gc.gridy++;

        // --- Error-State (mit Shake) --------------------------------------
        final FOrbitField err = new FOrbitField("Bestaetigung");
        err.setText("mismatch@");
        err.setFieldState(FOrbitFieldState.ERROR);
        grid.add(err, gc); gc.gridy++;

        // --- Loading-State ------------------------------------------------
        final FOrbitField load = new FOrbitField("Suche");
        load.setText("Nebula NGC 604");
        load.setFieldState(FOrbitFieldState.LOADING);
        grid.add(load, gc); gc.gridy++;

        // --- Button-Reihe --------------------------------------------------
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        buttons.setOpaque(false);

        FButton validate = new FButton("Validate");
        validate.setVariant(FButtonVariant.SUCCESS);
        validate.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cosmic.setFieldState(FOrbitFieldState.VALID);
                nebula.setFieldState(FOrbitFieldState.VALID);
            }
        });

        FButton fail = new FButton("Fail + Shake");
        fail.setVariant(FButtonVariant.DANGER);
        fail.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cosmic.setFieldState(FOrbitFieldState.ERROR);
            }
        });

        FButton reset = new FButton("Reset");
        reset.setVariant(FButtonVariant.GHOST);
        reset.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cosmic.setFieldState(FOrbitFieldState.DEFAULT);
                nebula.setFieldState(FOrbitFieldState.DEFAULT);
                warn.setFieldState(FOrbitFieldState.DEFAULT);
                err.setFieldState(FOrbitFieldState.DEFAULT);
                load.setFieldState(FOrbitFieldState.DEFAULT);
            }
        });

        FButton loading = new FButton("Load 2s");
        loading.setVariant(FButtonVariant.PRIMARY);
        loading.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                load.setFieldState(FOrbitFieldState.LOADING);
                Timer t = new Timer(2000, new ActionListener() {
                    @Override public void actionPerformed(ActionEvent ev) {
                        load.setFieldState(FOrbitFieldState.VALID);
                    }
                });
                t.setRepeats(false);
                t.start();
            }
        });

        buttons.add(validate);
        buttons.add(fail);
        buttons.add(loading);
        buttons.add(reset);

        gc.insets = new Insets(14, 0, 0, 0);
        grid.add(buttons, gc); gc.gridy++;

        // --- Hilfe unten --------------------------------------------------
        JLabel hint = new JLabel(
                "Tipp: Klick ins Feld → Fokus-Flash. Tippen → Landing-Pulse. " +
                "Backspace → Debris.");
        hint.setForeground(new Color(0x9A, 0xB5, 0xCC));
        hint.setFont(hint.getFont().deriveFont(11.5f));
        hint.setHorizontalAlignment(SwingConstants.LEFT);
        gc.insets = new Insets(12, 2, 0, 0);
        grid.add(hint, gc);

        return grid;
    }
}
