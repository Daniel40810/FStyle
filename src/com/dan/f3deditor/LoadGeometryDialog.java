package com.dan.f3deditor;

import com.dan.fDialog.FDialog;
import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fdal.spatial.GeometryDAOException;
import com.dan.fdal.spatial.GeometryDTO;
import com.dan.flistbox.FListBox;
import com.dan.foptionpane.FOptionPane;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Modaler Lade-Dialog: listet alle gespeicherten Geometrien (nur Metadaten,
 * ueber {@link GeometryPersistenceController#listAll()}), erlaubt Laden
 * (Button oder Doppelklick) und Loeschen mit Rueckfrage.
 * <p>
 * Gleicher Hinweis wie bei {@link SaveGeometryDialog}: JDialog-Anzeige
 * wurde in dieser Sandbox nicht interaktiv getestet (kein Display) - bitte
 * einmal in NetBeans durchklicken.
 */
public final class LoadGeometryDialog {

    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private LoadGeometryDialog() {
    }

    /**
     * Zeigt den Dialog modal an. Liefert die vollstaendig geladene GeometryDTO
     * bei Auswahl, oder {@code null} bei Abbruch bzw. wenn schon das initiale
     * Laden der Liste fehlschlaegt (z.B. DB nicht erreichbar - in diesem Fall
     * wird der Dialog gar nicht erst angezeigt, sondern direkt eine
     * Fehlermeldung).
     */
    public static GeometryDTO showDialog(Window owner, GeometryPersistenceController controller) {
        List<GeometryDTO> initialMetas;
        try {
            initialMetas = controller.listAll();
        } catch (GeometryDAOException ex) {
            FOptionPane.showMessageDialog(owner, "Geometrien konnten nicht geladen werden:\n" + ErrorMessages.format(ex),
                    "Datenbankfehler", FOptionPane.ERROR_MESSAGE);
            return null;
        }

        FDialog dialog = new FDialog(owner, "Geometrie laden", true);
        dialog.setPreferredSize(new Dimension(480, 420));

        FListBox<Entry> listBox = new FListBox<>();
        JScrollPane listScroll = new JScrollPane(listBox);
        listScroll.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        GeometryDTO[] result = {null};

        Runnable refresh = () -> {
            try {
                List<GeometryDTO> metas = controller.listAll();
                Entry[] entries = new Entry[metas.size()];
                for (int i = 0; i < metas.size(); i++) {
                    entries[i] = new Entry(metas.get(i));
                }
                listBox.setListData(entries);
            } catch (GeometryDAOException ex) {
                FOptionPane.showMessageDialog(dialog, "Liste konnte nicht aktualisiert werden:\n" + ErrorMessages.format(ex),
                        "Datenbankfehler", FOptionPane.ERROR_MESSAGE);
            }
        };

        Entry[] initialEntries = new Entry[initialMetas.size()];
        for (int i = 0; i < initialMetas.size(); i++) {
            initialEntries[i] = new Entry(initialMetas.get(i));
        }
        listBox.setListData(initialEntries);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttonPanel.setOpaque(false);

        FButton cancelButton = new FButton("Abbrechen");
        cancelButton.setVariant(FButtonVariant.GHOST);
        cancelButton.addActionListener(e -> dialog.setVisible(false));

        FButton deleteButton = new FButton("Loeschen");
        deleteButton.setVariant(FButtonVariant.DANGER);
        deleteButton.addActionListener(e -> {
            Entry selected = listBox.getSelectedValue();
            if (selected == null) {
                return;
            }
            int confirm = FOptionPane.showConfirmDialog(dialog,
                    "Geometrie \"" + selected.dto.getName() + "\" wirklich loeschen?",
                    "Loeschen bestaetigen", FOptionPane.YES_NO_OPTION, FOptionPane.WARNING_MESSAGE);
            if (confirm != FOptionPane.YES_OPTION) {
                return;
            }
            try {
                controller.delete(selected.dto.getGid());
                refresh.run();
            } catch (GeometryDAOException ex) {
                FOptionPane.showMessageDialog(dialog, "Fehler beim Loeschen:\n" + ErrorMessages.format(ex),
                        "Datenbankfehler", FOptionPane.ERROR_MESSAGE);
            }
        });

        FButton loadButton = new FButton("Laden");
        loadButton.setVariant(FButtonVariant.PRIMARY);
        Runnable doLoad = () -> {
            Entry selected = listBox.getSelectedValue();
            if (selected == null) {
                FOptionPane.showMessageDialog(dialog, "Bitte eine Geometrie auswaehlen.",
                        "Keine Auswahl", FOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                result[0] = controller.load(selected.dto.getGid());
                dialog.setVisible(false);
            } catch (GeometryDAOException ex) {
                FOptionPane.showMessageDialog(dialog, "Fehler beim Laden:\n" + ErrorMessages.format(ex),
                        "Datenbankfehler", FOptionPane.ERROR_MESSAGE);
            }
        };
        loadButton.addActionListener(e -> doLoad.run());

        listBox.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    doLoad.run();
                }
            }
        });

        buttonPanel.add(deleteButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(loadButton);

        dialog.getComponentPane().add(listScroll, BorderLayout.CENTER);
        dialog.getComponentPane().add(buttonPanel, BorderLayout.SOUTH);

        dialog.setVisible(true); // modal - blockiert bis setVisible(false)
        dialog.dispose();

        return result[0];
    }

    private static final class Entry {
        final GeometryDTO dto;

        Entry(GeometryDTO dto) {
            this.dto = dto;
        }

        @Override
        public String toString() {
            String when = dto.getUpdatedAt() != null ? dto.getUpdatedAt().format(TIMESTAMP_FORMAT) : "-";
            String description = dto.getDescription();
            String descPart = description != null && !description.trim().isEmpty()
                    ? " - " + shorten(description, 60)
                    : "";
            return dto.getName() + descPart + "  [" + when + "]";
        }

        private static String shorten(String s, int max) {
            String trimmed = s.trim().replace('\n', ' ');
            return trimmed.length() > max ? trimmed.substring(0, max) + "..." : trimmed;
        }
    }
}
