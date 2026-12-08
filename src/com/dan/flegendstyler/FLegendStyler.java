package com.dan.flegendstyler;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.ficons.FIconButtonStyler;
import com.dan.ficons.FIconComponent;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fmaplegend.FLayerEntry;
import com.dan.fmaplegend.FMapLegend;
import com.dan.fmaplegend.DefaultFMapLegendModel;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.DefaultListModel;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Farbgruppen-Manager für {@code FMapLegend}: verwaltet benannte
 * Farbgruppen (Label→Farbe-Listen, z. B. "Straßenklassen" oder
 * "Auslastung") und wendet eine ausgewählte Gruppe auf einen Layer
 * einer {@code FMapLegend} an ({@code DefaultFMapLegendModel.applyFeatureColors}).
 *
 * Eigenständige Komponente ({@code com.dan.flegendstyler}), erreichbar
 * über {@link #attachTo(FMapLegend, FColorGroupModel)}, das einen kleinen
 * Umschalt-Knopf neben der Legende einblendet.
 */
public class FLegendStyler extends JPanel implements FTheme.ThemeListener {

    /** Feste Vorschlagspalette fürs Durchklicken der Swatches (Labor-Dark-Farbwelt + Grundfarben). */
    private static final Color[] PALETTE = {
            new Color(0x00B5AD), new Color(0x8B0024), new Color(0x1FB05A), new Color(0xE8B32C),
            new Color(0xD8323C), new Color(0x1E7AFF), new Color(0xFF6B00), new Color(0xFF2BD6),
            new Color(0x16F2E6), new Color(0x8FA3B8)
    };

    private FColorGroupModel model;
    private final PropertyChangeListener modelListener = evt -> refreshGroupList();

    private DefaultFMapLegendModel legendModel;

    private final DefaultListModel<FColorGroup> groupListModel = new DefaultListModel<>();
    private final JList<FColorGroup> groupList = new JList<>(groupListModel);
    private final JPanel entriesPanel = new JPanel();
    private final FLabel groupTitle = new FLabel("Farbgruppe");
    private final JTextField groupNameField = new JTextField();
    private final FComboBox targetLayerCombo = new FComboBox();
    private long nextGroupId = 1;

    private final List<FLegendStylerListener> listeners = new CopyOnWriteArrayList<>();

    public FLegendStyler() {
        super(new BorderLayout(8, 8));
        setOpaque(true);
        setBorder(new EmptyBorder(8, 8, 8, 8));
        setPreferredSize(new Dimension(420, 260));

        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        groupList.setCellRenderer(new GroupCellRenderer());
        groupList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshEntries();
            }
        });
        JScrollPane groupScroll = new JScrollPane(groupList);
        groupScroll.setPreferredSize(new Dimension(150, 100));
        groupScroll.setBorder(BorderFactory.createEmptyBorder());

        FButton addGroupBtn = new FButton("+ Gruppe");
        addGroupBtn.setVariant(FButtonVariant.GHOST);
        addGroupBtn.addActionListener(e -> addNewGroup());
        FButton removeGroupBtn = new FButton("− Gruppe");
        removeGroupBtn.setVariant(FButtonVariant.GHOST);
        removeGroupBtn.addActionListener(e -> removeSelectedGroup());

        JPanel groupButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        groupButtons.setOpaque(false);
        groupButtons.add(addGroupBtn);
        groupButtons.add(removeGroupBtn);

        JPanel leftPanel = new JPanel(new BorderLayout(4, 4));
        leftPanel.setOpaque(false);
        leftPanel.add(new FLabel("Gruppen"), BorderLayout.NORTH);
        leftPanel.add(groupScroll, BorderLayout.CENTER);
        leftPanel.add(groupButtons, BorderLayout.SOUTH);

        entriesPanel.setLayout(new BoxLayout(entriesPanel, BoxLayout.Y_AXIS));
        entriesPanel.setOpaque(false);
        JScrollPane entriesScroll = new JScrollPane(entriesPanel);
        entriesScroll.setBorder(BorderFactory.createEmptyBorder());

        groupNameField.addActionListener(e -> renameSelectedGroup());

        FButton addEntryBtn = new FButton("+ Farbe");
        addEntryBtn.setVariant(FButtonVariant.GHOST);
        addEntryBtn.addActionListener(e -> addEntryToSelectedGroup());

        FButton applyBtn = new FButton("Auf Layer anwenden");
        applyBtn.setVariant(FButtonVariant.SUCCESS);
        applyBtn.addActionListener(e -> applySelectedGroupToTargetLayer());

        JPanel headerRow = new JPanel(new BorderLayout(4, 0));
        headerRow.setOpaque(false);
        headerRow.add(groupTitle, BorderLayout.WEST);
        headerRow.add(groupNameField, BorderLayout.CENTER);
        headerRow.add(addEntryBtn, BorderLayout.EAST);

        JPanel applyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        applyRow.setOpaque(false);
        applyRow.add(new FLabel("Ziel-Layer:"));
        applyRow.add(targetLayerCombo);
        applyRow.add(applyBtn);

        JPanel rightPanel = new JPanel(new BorderLayout(4, 4));
        rightPanel.setOpaque(false);
        rightPanel.add(headerRow, BorderLayout.NORTH);
        rightPanel.add(entriesScroll, BorderLayout.CENTER);
        rightPanel.add(applyRow, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(8, 0));
        center.setOpaque(false);
        center.add(leftPanel, BorderLayout.WEST);
        center.add(rightPanel, BorderLayout.CENTER);
        leftPanel.setPreferredSize(new Dimension(150, 10));

        add(center, BorderLayout.CENTER);
        applyTheme(FTheme.getInstance());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        applyTheme(theme);
        repaint();
    }

    private void applyTheme(FTheme t) {
        setBackground(t.getSurface());
        groupList.setBackground(t.getSurface());
        groupList.setForeground(t.getText());
        entriesPanel.setBackground(t.getSurface());
    }

    // -- Modell ------------------------------------------------------------

    public FColorGroupModel getModel() {
        return model;
    }

    public void setModel(FColorGroupModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        refreshGroupList();
    }

    /** Bindet die Ziel-Legende: füllt den Ziel-Layer-Dropdown mit deren Layern. */
    public void setLegendModel(DefaultFMapLegendModel legendModel) {
        this.legendModel = legendModel;
        refreshTargetLayerCombo();
    }

    public DefaultFMapLegendModel getLegendModel() {
        return legendModel;
    }

    private void refreshGroupList() {
        FColorGroup selected = groupList.getSelectedValue();
        groupListModel.clear();
        if (model != null) {
            for (FColorGroup g : model.getGroups()) {
                groupListModel.addElement(g);
            }
        }
        if (selected != null && groupListModel.contains(selected)) {
            groupList.setSelectedValue(selected, true);
        } else if (!groupListModel.isEmpty()) {
            groupList.setSelectedIndex(0);
        } else {
            refreshEntries();
        }
    }

    private void refreshTargetLayerCombo() {
        targetLayerCombo.removeAllItems();
        if (legendModel != null) {
            for (FLayerEntry e : legendModel.getEntries()) {
                targetLayerCombo.addItem(e.getDisplayName());
            }
        }
    }

    // -- Gruppen-Aktionen ----------------------------------------------------

    private void addNewGroup() {
        if (!(model instanceof DefaultFColorGroupModel)) {
            return;
        }
        FColorGroup g = new FColorGroup(nextGroupId++, "Neue Gruppe");
        g.addEntry("Eintrag 1", PALETTE[0]);
        ((DefaultFColorGroupModel) model).addGroup(g);
        groupList.setSelectedValue(g, true);
    }

    private void removeSelectedGroup() {
        FColorGroup g = groupList.getSelectedValue();
        if (g != null && model instanceof DefaultFColorGroupModel) {
            ((DefaultFColorGroupModel) model).removeGroup(g.getId());
        }
    }

    private void renameSelectedGroup() {
        FColorGroup g = groupList.getSelectedValue();
        if (g == null) {
            return;
        }
        g.setName(groupNameField.getText());
        groupList.repaint();
        fireGroupEdited(g);
    }

    private void addEntryToSelectedGroup() {
        FColorGroup g = groupList.getSelectedValue();
        if (g == null) {
            return;
        }
        Color next = PALETTE[g.getEntries().size() % PALETTE.length];
        g.addEntry("Eintrag " + (g.getEntries().size() + 1), next);
        refreshEntries();
        fireGroupEdited(g);
    }

    private void applySelectedGroupToTargetLayer() {
        FColorGroup g = groupList.getSelectedValue();
        if (g == null || legendModel == null || targetLayerCombo.getSelectedItem() == null) {
            return;
        }
        String targetName = String.valueOf(targetLayerCombo.getSelectedItem());
        FLayerEntry target = null;
        for (FLayerEntry e : legendModel.getEntries()) {
            if (targetName.equals(e.getDisplayName())) {
                target = e;
                break;
            }
        }
        if (target == null) {
            return;
        }
        Map<String, Color> colorMap = new HashMap<>();
        for (FColorGroupEntry e : g.getEntries()) {
            colorMap.put(e.getLabel(), e.getColor());
        }
        legendModel.applyFeatureColors(target.getLayerName(), colorMap);
        fireGroupApplied(target, g);
    }

    // -- Einträge-Panel --------------------------------------------------------

    private void refreshEntries() {
        entriesPanel.removeAll();
        FColorGroup g = groupList.getSelectedValue();
        groupNameField.setText(g == null ? "" : g.getName());
        groupNameField.setEnabled(g != null);
        if (g != null) {
            for (FColorGroupEntry entry : g.mutableEntries()) {
                entriesPanel.add(buildEntryRow(g, entry));
            }
        }
        entriesPanel.revalidate();
        entriesPanel.repaint();
    }

    private JComponent buildEntryRow(FColorGroup group, FColorGroupEntry entry) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(3, 2, 3, 2));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JTextField labelField = new JTextField(entry.getLabel());
        labelField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                entry.setLabel(labelField.getText());
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                entry.setLabel(labelField.getText());
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                entry.setLabel(labelField.getText());
            }
        });

        JComponent swatch = new JComponent() {
            @Override
            protected void paintComponent(Graphics g2d) {
                Graphics2D g2 = (Graphics2D) g2d.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(entry.getColor());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(FColors.withAlpha(FTheme.getInstance().getGlassRim(), 160));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        swatch.setPreferredSize(new Dimension(26, 22));
        swatch.setToolTipText("Klicken, um die Farbe durchzuschalten");
        swatch.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int idx = indexOfClosest(entry.getColor());
                entry.setColor(PALETTE[(idx + 1) % PALETTE.length]);
                swatch.repaint();
                fireGroupEdited(group);
            }
        });

        FButton removeBtn = new FButton("×");
        removeBtn.setVariant(FButtonVariant.GHOST);
        removeBtn.addActionListener(e -> {
            group.removeEntry(entry);
            refreshEntries();
            fireGroupEdited(group);
        });

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        left.setOpaque(false);
        left.add(swatch);

        row.add(left, BorderLayout.WEST);
        row.add(labelField, BorderLayout.CENTER);
        row.add(removeBtn, BorderLayout.EAST);
        return row;
    }

    private static int indexOfClosest(Color c) {
        for (int i = 0; i < PALETTE.length; i++) {
            if (PALETTE[i].equals(c)) {
                return i;
            }
        }
        return -1;
    }

    // -- Listener ------------------------------------------------------------

    public void addLegendStylerListener(FLegendStylerListener l) {
        listeners.add(l);
    }

    public void removeLegendStylerListener(FLegendStylerListener l) {
        listeners.remove(l);
    }

    private void fireGroupApplied(FLayerEntry target, FColorGroup group) {
        for (FLegendStylerListener l : listeners) {
            l.groupApplied(target, group);
        }
    }

    private void fireGroupEdited(FColorGroup group) {
        for (FLegendStylerListener l : listeners) {
            l.groupEdited(group);
        }
    }

    // -- Integration mit FMapLegend --------------------------------------------

    /**
     * Blendet einen kleinen Umschalt-Knopf unterhalb der übergebenen
     * {@code FMapLegend} ein, der bei Klick diesen Farbgruppen-Manager
     * ein-/ausklappt — gebunden an {@code legend.getModel()}.
     *
     * @return fertiges Verbund-Panel (Legende + Umschalter + Manager), zum
     *         direkten Einsetzen in ein übergeordnetes Layout.
     */
    public static JComponent attachTo(FMapLegend legend, FColorGroupModel groupModel) {
        FLegendStyler styler = new FLegendStyler();
        styler.setModel(groupModel);
        styler.setLegendModel(legend.getModel());
        styler.setVisible(false);

        FIconComponent toggle = FIconButtonStyler.menu().build(FIconType.SETTINGS);
        toggle.setToolTipText("Farbgruppen-Manager");
        toggle.addActionListener(e -> {
            styler.setVisible(!styler.isVisible());
            styler.refreshTargetLayerCombo();
        });

        JPanel toggleRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        toggleRow.setOpaque(false);
        toggleRow.add(toggle);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(legend, BorderLayout.CENTER);
        wrapper.add(toggleRow, BorderLayout.NORTH);
        wrapper.add(styler, BorderLayout.SOUTH);
        return wrapper;
    }

    private class GroupCellRenderer extends JPanel implements javax.swing.ListCellRenderer<FColorGroup> {
        private FColorGroup value;
        private boolean selected;

        GroupCellRenderer() {
            setPreferredSize(new Dimension(130, 26));
        }

        @Override
        public java.awt.Component getListCellRendererComponent(JList<? extends FColorGroup> list, FColorGroup value,
                                                                 int index, boolean isSelected, boolean cellHasFocus) {
            this.value = value;
            this.selected = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            FTheme t = FTheme.getInstance();
            if (selected) {
                g2.setColor(FColors.withAlpha(t.getPrimary(), 70));
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 8, 8);
            }
            int x = 6;
            if (value != null) {
                List<FColorGroupEntry> entries = value.getEntries();
                int swatchCount = Math.min(4, entries.size());
                for (int i = 0; i < swatchCount; i++) {
                    g2.setColor(entries.get(i).getColor());
                    g2.fillRoundRect(x, getHeight() / 2 - 5, 10, 10, 3, 3);
                    x += 12;
                }
                g2.setColor(t.getText());
                g2.drawString(value.getName(), x + 4, getHeight() / 2 + 5);
            }
            g2.dispose();
        }
    }
}
