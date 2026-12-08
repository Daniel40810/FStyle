package com.dan.fgeofilter;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.flabel.FLabel;
import com.dan.fslider.FSlider;
import com.dan.fstyle.FTheme;
import com.dan.ftextfield.FTextfield;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Kombinierter Spatial-Filter für Oracle-Spatial-Layer: Rechteck (Bounding
 * Box), Radius (Umkreis) oder Polygon (frei gezeichnet). Rendert
 * ausschließlich aus dem gebundenen {@link FGeoFilterModel} und erzeugt
 * bei "Anwenden" ein fertiges {@code SDO_GEOMETRY}/{@code SDO_RELATE}-
 * bzw. {@code SDO_WITHIN_DISTANCE}-SQL-Fragment (SRID 8307 / WGS84).
 *
 * <p>Im ReagenzglasBar/"Laboratory Dark"-Look: Glaskarte mit Türkis→Weinrot-
 * Akzentleiste, dynamischem Eingabebereich je Filtertyp und Live-SQL-
 * Vorschau.</p>
 */
public class FGeoFilterPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // --- Model & Listener -------------------------------------------------------------

    private FGeoFilterModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            onModelChanged();
        }
    };
    private final List<FGeoFilterListener> filterListeners = new ArrayList<FGeoFilterListener>();

    // --- Bean-Style-Properties (vom Styler gesetzt) -------------------------------------------------------------

    private Color liquidColorTop = new Color(0x00, 0xB5, 0xAD);
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);
    private Color glassBody = new Color(180, 220, 255, 30);
    private Color glassRim = new Color(140, 200, 255, 150);
    private Color glassHighlight = new Color(255, 255, 255, 40);
    private Color canvasGridColor = new Color(255, 255, 255, 24);
    private Color canvasBackground = new Color(0x0E, 0x11, 0x19);
    private int arc = 16;
    private float rimStrokeWidth = 1.6f;
    private boolean themeAware = true;

    /** Name der Geometriespalte für die generierte WHERE-Klausel (Bean-Property). */
    private String geometryColumnName = "GEOM";

    /** Geografischer Sichtbereich der Polygon-Zeichenfläche (Lon/Lat). */
    private Rectangle2D.Double viewBounds = new Rectangle2D.Double(10.75, 53.95, 0.10, 0.10);

    // --- UI -------------------------------------------------------------

    private final FLabel titleLabel;
    private final FLabel statusLabel;
    private final FComboBox modeCombo;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final FGeoFilterCanvas polygonCanvas = new FGeoFilterCanvas();
    private final FLabel polygonCountLabel = new FLabel("0 Punkte");
    private final JTextArea sqlPreview;
    private final FLabel sqlToggleLabel;
    private final JPanel sqlPreviewWrapper;
    private final FButton resetButton;
    private final FButton applyButton;

    private final FTextfield minXField = new FTextfield();
    private final FTextfield minYField = new FTextfield();
    private final FTextfield maxXField = new FTextfield();
    private final FTextfield maxYField = new FTextfield();

    private final FTextfield centerXField = new FTextfield();
    private final FTextfield centerYField = new FTextfield();
    private final FSlider radiusSlider = new FSlider(0, 50000, 2000);
    private final FLabel radiusValueLabel = radiusLabelPlaceholder();

    // --- Animation (ein einziger 16ms-Timer) -------------------------------------------------------------

    private double flashProgress = 0.0;
    private final Timer effectTimer;
    private boolean suppressFieldEvents = false;

    public FGeoFilterPanel() {
        this(new DefaultFGeoFilterModel());
    }

    public FGeoFilterPanel(FGeoFilterModel model) {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 14, 16));
        setPreferredSize(new Dimension(360, 420));

        // --- Kopf: Titel + Filtertyp-Auswahl ---
        titleLabel = new FLabel("Geo-Filter");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 15f));
        titleLabel.setOpaque(false);
        titleLabel.hoverEnabled = false;
        titleLabel.rippleEnabled = false;

        statusLabel = new FLabel(" ");
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 11f));
        statusLabel.setForeground(new Color(180, 200, 210));
        statusLabel.setOpaque(false);
        statusLabel.hoverEnabled = false;
        statusLabel.rippleEnabled = false;

        modeCombo = new FComboBox(FGeoFilterMode.values());
        modeCombo.setMaximumSize(new Dimension(160, 34));
        modeCombo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onModeSelected();
            }
        });

        JPanel headTop = new JPanel(new BorderLayout());
        headTop.setOpaque(false);
        headTop.add(titleLabel, BorderLayout.WEST);
        headTop.add(modeCombo, BorderLayout.EAST);

        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        head.add(headTop, BorderLayout.NORTH);
        head.add(statusLabel, BorderLayout.SOUTH);

        // --- Mitte: dynamischer Eingabebereich ---
        cardPanel.setOpaque(false);
        cardPanel.add(buildBoundsPanel(), FGeoFilterMode.BOUNDS.name());
        cardPanel.add(buildRadiusPanel(), FGeoFilterMode.RADIUS.name());
        cardPanel.add(buildPolygonPanel(), FGeoFilterMode.POLYGON.name());

        // --- SQL-Vorschau (einklappbar) ---
        sqlPreview = new JTextArea(3, 10);
        sqlPreview.setEditable(false);
        sqlPreview.setLineWrap(true);
        sqlPreview.setWrapStyleWord(false);
        sqlPreview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        sqlPreview.setForeground(new Color(0xEA, 0xFB, 0xFF));
        sqlPreview.setBackground(new Color(0x0A, 0x0D, 0x13));
        sqlPreview.setBorder(new EmptyBorder(6, 8, 6, 8));

        JScrollPane sqlScroll = new JScrollPane(sqlPreview);
        sqlScroll.setBorder(BorderFactory.createLineBorder(new Color(140, 200, 255, 60), 1));
        sqlScroll.setOpaque(false);
        sqlScroll.getViewport().setOpaque(false);
        sqlScroll.setPreferredSize(new Dimension(100, 62));

        sqlToggleLabel = new FLabel("\u25B8 SQL-Vorschau");
        sqlToggleLabel.setFont(sqlToggleLabel.getFont().deriveFont(Font.PLAIN, 11f));
        sqlToggleLabel.setForeground(new Color(150, 210, 220));
        sqlToggleLabel.setOpaque(false);
        sqlToggleLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sqlToggleLabel.hoverEnabled = false;
        sqlToggleLabel.rippleEnabled = false;

        sqlPreviewWrapper = new JPanel(new BorderLayout());
        sqlPreviewWrapper.setOpaque(false);
        sqlPreviewWrapper.add(sqlScroll, BorderLayout.CENTER);
        sqlPreviewWrapper.setVisible(false);

        sqlToggleLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                boolean nowVisible = !sqlPreviewWrapper.isVisible();
                sqlPreviewWrapper.setVisible(nowVisible);
                sqlToggleLabel.setText((nowVisible ? "\u25BE" : "\u25B8") + " SQL-Vorschau");
                revalidate();
            }
        });

        JPanel sqlBlock = new JPanel(new BorderLayout(0, 4));
        sqlBlock.setOpaque(false);
        sqlBlock.add(sqlToggleLabel, BorderLayout.NORTH);
        sqlBlock.add(sqlPreviewWrapper, BorderLayout.CENTER);

        // --- Fuß: Zurücksetzen / Anwenden ---
        resetButton = new FButton("Zur\u00FCcksetzen");
        resetButton.setVariant(FButtonVariant.GHOST);
        resetButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetToDefaults();
            }
        });

        applyButton = new FButton("\u2713 Anwenden");
        applyButton.setVariant(FButtonVariant.PRIMARY);
        applyButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyFilter();
            }
        });

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 10, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(resetButton);
        buttonRow.add(applyButton);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.add(sqlBlock, BorderLayout.NORTH);
        footer.add(buttonRow, BorderLayout.SOUTH);

        add(head, BorderLayout.NORTH);
        add(cardPanel, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        effectTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });

        setModel(model != null ? model : new DefaultFGeoFilterModel());
    }

    private FLabel radiusLabelPlaceholder() {
        FLabel l = new FLabel("0 m");
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
        l.setForeground(new Color(180, 200, 210));
        l.setOpaque(false);
        l.hoverEnabled = false;
        l.rippleEnabled = false;
        return l;
    }

    // ======================================================================
    // Eingabe-Panels
    // ======================================================================

    private JPanel buildBoundsPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 4, 4, 4);
        c.weightx = 1.0;

        minXField.setLabelText("minX (Lon)");
        minYField.setLabelText("minY (Lat)");
        maxXField.setLabelText("maxX (Lon)");
        maxYField.setLabelText("maxY (Lat)");

        c.gridx = 0;
        c.gridy = 0;
        p.add(minXField, c);
        c.gridx = 1;
        p.add(minYField, c);
        c.gridy = 1;
        c.gridx = 0;
        p.add(maxXField, c);
        c.gridx = 1;
        p.add(maxYField, c);

        DocumentListener dl = fieldSyncListener(new Runnable() {
            @Override
            public void run() {
                syncBoundsFromFields();
            }
        });
        minXField.getDocument().addDocumentListener(dl);
        minYField.getDocument().addDocumentListener(dl);
        maxXField.getDocument().addDocumentListener(dl);
        maxYField.getDocument().addDocumentListener(dl);

        return p;
    }

    private JPanel buildRadiusPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 4, 4, 4);
        c.weightx = 1.0;
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 1;

        centerXField.setLabelText("Mittelpunkt X (Lon)");
        centerYField.setLabelText("Mittelpunkt Y (Lat)");
        p.add(centerXField, c);
        c.gridx = 1;
        p.add(centerYField, c);

        radiusSlider.setOpaque(false);
        radiusSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                syncRadiusFromControls();
            }
        });

        JPanel radiusRow = new JPanel(new BorderLayout(8, 0));
        radiusRow.setOpaque(false);
        FLabel radiusCaption = new FLabel("Radius");
        radiusCaption.setOpaque(false);
        radiusCaption.hoverEnabled = false;
        radiusCaption.rippleEnabled = false;
        radiusCaption.setForeground(new Color(180, 200, 210));
        radiusCaption.setFont(radiusCaption.getFont().deriveFont(Font.PLAIN, 11f));
        radiusRow.add(radiusCaption, BorderLayout.WEST);
        radiusRow.add(radiusSlider, BorderLayout.CENTER);

        c.gridx = 0;
        c.gridy = 1;
        c.gridwidth = 2;
        p.add(radiusRow, c);

        c.gridy = 2;
        p.add(radiusValueLabelHolder(), c);

        DocumentListener dl = fieldSyncListener(new Runnable() {
            @Override
            public void run() {
                syncRadiusFromControls();
            }
        });
        centerXField.getDocument().addDocumentListener(dl);
        centerYField.getDocument().addDocumentListener(dl);

        return p;
    }

    private JPanel radiusValueLabelHolder() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(radiusValueLabel, BorderLayout.EAST);
        return wrap;
    }

    private JPanel buildPolygonPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);

        polygonCanvas.setPreferredSize(new Dimension(280, 170));
        p.add(polygonCanvas, BorderLayout.CENTER);

        FButton undoButton = new FButton("\u2190 Punkt entfernen");
        undoButton.setVariant(FButtonVariant.GHOST);
        undoButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                model.removeLastPolygonPoint();
            }
        });

        FButton clearButton = new FButton("Leeren");
        clearButton.setVariant(FButtonVariant.GHOST);
        clearButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                model.clearPolygonPoints();
            }
        });

        polygonCountLabel.setFont(polygonCountLabel.getFont().deriveFont(Font.PLAIN, 11f));
        polygonCountLabel.setForeground(new Color(180, 200, 210));
        polygonCountLabel.setOpaque(false);
        polygonCountLabel.hoverEnabled = false;
        polygonCountLabel.rippleEnabled = false;

        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        JPanel toolButtons = new JPanel(new GridLayout(1, 2, 6, 0));
        toolButtons.setOpaque(false);
        toolButtons.add(undoButton);
        toolButtons.add(clearButton);
        tools.add(toolButtons, BorderLayout.WEST);
        tools.add(polygonCountLabel, BorderLayout.EAST);

        p.add(tools, BorderLayout.SOUTH);
        return p;
    }

    private DocumentListener fieldSyncListener(final Runnable action) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        };
    }

    // ======================================================================
    // Model-Bindung
    // ======================================================================

    public FGeoFilterModel getModel() {
        return model;
    }

    public void setModel(FGeoFilterModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (model != null) {
            model.removePropertyChangeListener(modelListener);
        }
        model = newModel;
        model.addPropertyChangeListener(modelListener);
        refreshFromModel();
    }

    private void onModelChanged() {
        refreshFromModel();
    }

    /** Überträgt alle Werte des Models in die Eingabefelder, ohne erneut Events zu feuern. */
    private void refreshFromModel() {
        suppressFieldEvents = true;
        try {
            modeCombo.setSelectedItem(model.getMode());
            cardLayout.show(cardPanel, model.getMode().name());
            statusLabel.setText(model.getMode().getDescription());

            minXField.setText(fmt(model.getMinX()));
            minYField.setText(fmt(model.getMinY()));
            maxXField.setText(fmt(model.getMaxX()));
            maxYField.setText(fmt(model.getMaxY()));

            centerXField.setText(fmt(model.getCenterX()));
            centerYField.setText(fmt(model.getCenterY()));
            int r = (int) Math.round(model.getRadiusMeters());
            radiusSlider.setValue(Math.max(radiusSlider.getMinimum(), Math.min(radiusSlider.getMaximum(), r)));
            radiusValueLabel.setText(formatRadius(model.getRadiusMeters()));

            polygonCountLabel.setText(model.getPolygonPoints().size() + " Punkte");
        } finally {
            suppressFieldEvents = false;
        }
        polygonCanvas.repaint();
        updateSqlPreview();
    }

    private void onModeSelected() {
        if (suppressFieldEvents) {
            return;
        }
        Object selected = modeCombo.getSelectedItem();
        if (selected instanceof FGeoFilterMode) {
            model.setMode((FGeoFilterMode) selected);
        }
    }

    private void syncBoundsFromFields() {
        if (suppressFieldEvents) {
            return;
        }
        Double minX = parseDouble(minXField.getText());
        Double minY = parseDouble(minYField.getText());
        Double maxX = parseDouble(maxXField.getText());
        Double maxY = parseDouble(maxYField.getText());
        if (minX == null || minY == null || maxX == null || maxY == null) {
            updateSqlPreview();
            return;
        }
        suppressFieldEvents = true;
        try {
            model.setBounds(minX, minY, maxX, maxY);
        } finally {
            suppressFieldEvents = false;
        }
        updateSqlPreview();
    }

    private void syncRadiusFromControls() {
        if (suppressFieldEvents) {
            return;
        }
        Double cx = parseDouble(centerXField.getText());
        Double cy = parseDouble(centerYField.getText());
        double radius = radiusSlider.getValue();
        radiusValueLabel.setText(formatRadius(radius));
        if (cx == null || cy == null) {
            updateSqlPreview();
            return;
        }
        suppressFieldEvents = true;
        try {
            model.setRadius(cx, cy, radius);
        } finally {
            suppressFieldEvents = false;
        }
        updateSqlPreview();
    }

    private void resetToDefaults() {
        setModel(new DefaultFGeoFilterModel());
    }

    private void applyFilter() {
        if (!model.isValid()) {
            statusLabel.setForeground(new Color(0xE0, 0x50, 0x50));
            statusLabel.setText("Ung\u00FCltige Eingabe \u2014 bitte Koordinaten pr\u00FCfen");
            return;
        }
        statusLabel.setForeground(new Color(180, 200, 210));
        statusLabel.setText(model.getMode().getDescription());
        updateSqlPreview();
        flashProgress = 1.0;
        effectTimer.start();
        for (FGeoFilterListener l : new ArrayList<FGeoFilterListener>(filterListeners)) {
            l.filterApplied(model);
        }
    }

    private void updateSqlPreview() {
        try {
            sqlPreview.setText(model.toWhereClause(geometryColumnName));
            sqlPreview.setCaretPosition(0);
        } catch (RuntimeException ex) {
            sqlPreview.setText("-- unvollst\u00E4ndig: " + ex.getMessage());
        }
    }

    private static Double parseDouble(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim().replace(',', '.');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(t);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.5f", v);
    }

    private static String formatRadius(double meters) {
        if (meters >= 1000) {
            return String.format(Locale.US, "%.0f m (%.1f km)", meters, meters / 1000.0);
        }
        return String.format(Locale.US, "%.0f m", meters);
    }

    // ======================================================================
    // Listener-API
    // ======================================================================

    public void addFGeoFilterListener(FGeoFilterListener l) {
        if (l != null) {
            filterListeners.add(l);
        }
    }

    public void removeFGeoFilterListener(FGeoFilterListener l) {
        filterListeners.remove(l);
    }

    // ======================================================================
    // Komfort-Delegate
    // ======================================================================

    public String getSdoGeometryClause() {
        return model.toSdoGeometry();
    }

    public String getWhereClause() {
        return model.toWhereClause(geometryColumnName);
    }

    // ======================================================================
    // Bean-Properties
    // ======================================================================

    public FGeoFilterMode getFilterMode() {
        return model.getMode();
    }

    public void setFilterMode(FGeoFilterMode mode) {
        model.setMode(mode);
    }

    public String getGeometryColumnName() {
        return geometryColumnName;
    }

    public void setGeometryColumnName(String geometryColumnName) {
        this.geometryColumnName = (geometryColumnName != null && !geometryColumnName.trim().isEmpty())
                ? geometryColumnName.trim() : "GEOM";
        updateSqlPreview();
    }

    public Rectangle2D.Double getViewBounds() {
        return new Rectangle2D.Double(viewBounds.x, viewBounds.y, viewBounds.width, viewBounds.height);
    }

    public void setViewBounds(Rectangle2D.Double viewBounds) {
        if (viewBounds != null) {
            this.viewBounds = new Rectangle2D.Double(
                    viewBounds.x, viewBounds.y, viewBounds.width, viewBounds.height);
            polygonCanvas.repaint();
        }
    }

    public Color getLiquidColorTop() {
        return liquidColorTop;
    }

    public void setLiquidColorTop(Color c) {
        this.liquidColorTop = c;
        repaint();
    }

    public Color getLiquidColorBottom() {
        return liquidColorBottom;
    }

    public void setLiquidColorBottom(Color c) {
        this.liquidColorBottom = c;
        repaint();
    }

    public Color getGlassBody() {
        return glassBody;
    }

    public void setGlassBody(Color c) {
        this.glassBody = c;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color c) {
        this.glassRim = c;
        repaint();
    }

    public Color getGlassHighlight() {
        return glassHighlight;
    }

    public void setGlassHighlight(Color c) {
        this.glassHighlight = c;
        repaint();
    }

    public Color getCanvasGridColor() {
        return canvasGridColor;
    }

    public void setCanvasGridColor(Color c) {
        this.canvasGridColor = c;
        polygonCanvas.repaint();
    }

    public Color getCanvasBackground() {
        return canvasBackground;
    }

    public void setCanvasBackground(Color c) {
        this.canvasBackground = c;
        polygonCanvas.repaint();
    }

    public int getArc() {
        return arc;
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public float getRimStrokeWidth() {
        return rimStrokeWidth;
    }

    public void setRimStrokeWidth(float w) {
        this.rimStrokeWidth = w;
        repaint();
    }

    public boolean isThemeAware() {
        return themeAware;
    }

    public void setThemeAware(boolean themeAware) {
        this.themeAware = themeAware;
    }

    // ======================================================================
    // Theme-Bindung
    // ======================================================================

    private FTheme.ThemeListener themeListener;

    @Override
    public void addNotify() {
        super.addNotify();
        if (themeListener == null) {
            themeListener = new FTheme.ThemeListener() {
                @Override
                public void themeChanged(FTheme theme) {
                    if (themeAware) {
                        applyFromTheme(theme);
                    }
                }
            };
        }
        FTheme.getInstance().addThemeListener(themeListener);
        if (themeAware) {
            applyFromTheme(FTheme.getInstance());
        }
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
        }
        super.removeNotify();
    }

    private void applyFromTheme(FTheme theme) {
        liquidColorTop = theme.getPrimary();
        liquidColorBottom = theme.getAccent();
        glassBody = theme.getGlassBody();
        glassRim = theme.getGlassRim();
        glassHighlight = theme.getGlassHighlight();
        canvasBackground = theme.getBackground();
        repaint();
        polygonCanvas.repaint();
    }

    // ======================================================================
    // Animation
    // ======================================================================

    private void tick() {
        flashProgress -= 0.045;
        if (flashProgress <= 0.0) {
            flashProgress = 0.0;
            effectTimer.stop();
        }
        repaint();
    }

    // ======================================================================
    // Malen: Glaskarte
    // ======================================================================

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D.Float card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, arc, arc);

            // 1) Schatten (mehrschichtig)
            for (int i = 4; i >= 1; i--) {
                g2.setColor(new Color(0, 0, 0, 12 + i * 6));
                g2.fill(new RoundRectangle2D.Float(1 + i * 0.6f, 1 + i * 0.8f, w - 2, h - 2, arc, arc));
            }

            // 2) Glasfüllung
            g2.setPaint(glassBody);
            g2.fill(card);

            // 3) obere Akzentleiste (Türkis→Weinrot)
            Shape oldClip = g2.getClip();
            g2.clip(card);
            g2.setPaint(new GradientPaint(0, 0, liquidColorTop, w, 0, liquidColorBottom));
            g2.fillRect(0, 0, w, 3);
            g2.setClip(oldClip);

            // 4) Erfolgs-Flash (kurz nach "Anwenden")
            if (flashProgress > 0.0) {
                g2.clip(card);
                g2.setColor(new Color(
                        liquidColorTop.getRed(), liquidColorTop.getGreen(), liquidColorTop.getBlue(),
                        (int) (60 * flashProgress)));
                g2.fillRect(0, 0, w, h);
                g2.setClip(oldClip);
            }

            // 5) Glasrand
            g2.setStroke(new BasicStroke(rimStrokeWidth));
            g2.setColor(glassRim);
            g2.draw(card);

            // 6) diagonaler Glanzstreifen oben links
            g2.clip(card);
            g2.setPaint(new GradientPaint(0, 0, glassHighlight, w * 0.5f, h * 0.35f, new Color(255, 255, 255, 0)));
            g2.fillRect(0, 0, w, h / 3);
            g2.setClip(oldClip);
        } finally {
            g2.dispose();
        }
    }

    // ======================================================================
    // Polygon-Zeichenfläche
    // ======================================================================

    private final class FGeoFilterCanvas extends JComponent {

        private static final long serialVersionUID = 1L;

        FGeoFilterCanvas() {
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        Point2D.Double geo = pixelToGeo(e.getX(), e.getY());
                        model.addPolygonPoint(geo.x, geo.y);
                    } else if (SwingUtilities.isRightMouseButton(e)) {
                        model.removeLastPolygonPoint();
                    }
                }
            });
        }

        private Point2D.Double pixelToGeo(int px, int py) {
            double w = Math.max(1, getWidth());
            double h = Math.max(1, getHeight());
            double gx = viewBounds.x + (px / w) * viewBounds.width;
            double gy = viewBounds.y + (1.0 - py / h) * viewBounds.height;
            return new Point2D.Double(gx, gy);
        }

        private Point2D.Float geoToPixel(double gx, double gy) {
            double w = Math.max(1, getWidth());
            double h = Math.max(1, getHeight());
            float px = (float) (((gx - viewBounds.x) / viewBounds.width) * w);
            float py = (float) ((1.0 - (gy - viewBounds.y) / viewBounds.height) * h);
            return new Point2D.Float(px, py);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D.Float bg = new RoundRectangle2D.Float(0, 0, w, h, 10, 10);

                g2.setColor(canvasBackground);
                g2.fill(bg);

                Shape oldClip = g2.getClip();
                g2.clip(bg);

                // Gitter
                g2.setColor(canvasGridColor);
                for (int x = 0; x <= w; x += 20) {
                    g2.drawLine(x, 0, x, h);
                }
                for (int y = 0; y <= h; y += 20) {
                    g2.drawLine(0, y, w, y);
                }

                List<Point2D.Double> pts = model.getPolygonPoints();
                if (!pts.isEmpty()) {
                    Path2D.Float path = new Path2D.Float();
                    Point2D.Float first = geoToPixel(pts.get(0).x, pts.get(0).y);
                    path.moveTo(first.x, first.y);
                    for (int i = 1; i < pts.size(); i++) {
                        Point2D.Float p = geoToPixel(pts.get(i).x, pts.get(i).y);
                        path.lineTo(p.x, p.y);
                    }
                    if (pts.size() >= 3) {
                        path.closePath();
                        g2.setColor(new Color(
                                liquidColorTop.getRed(), liquidColorTop.getGreen(),
                                liquidColorTop.getBlue(), 55));
                        g2.fill(path);
                    }
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.setColor(liquidColorTop);
                    g2.draw(path);

                    for (Point2D.Double gp : pts) {
                        Point2D.Float p = geoToPixel(gp.x, gp.y);
                        Ellipse2D.Float dot = new Ellipse2D.Float(p.x - 4, p.y - 4, 8, 8);
                        g2.setColor(liquidColorBottom);
                        g2.fill(dot);
                        g2.setColor(glassRim);
                        g2.setStroke(new BasicStroke(1f));
                        g2.draw(dot);
                    }
                }

                g2.setClip(oldClip);
                g2.setColor(glassRim);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(bg);

                g2.setColor(new Color(220, 235, 240, 130));
                g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 9.5f));
                g2.drawString("Links: Punkt setzen \u00B7 Rechts: entfernen", 6, h - 6);
            } finally {
                g2.dispose();
            }
        }
    }
}
