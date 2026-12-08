package com.dan.fdetailpanel;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ficons.FIconType;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * FDetailPanel — der Eye-Catcher-Detailbetrachter der F-Bibliothek.
 *
 * <p>Rendert ein {@link FDetailModel} als schwebende Glas-Karten
 * ("Floating Cards") im Laboratory-Dark-Look:</p>
 * <ul>
 *   <li><b>Hauptkarte</b> mit Titel, Untertitel und pulsierendem Akzent-Swatch</li>
 *   <li><b>Feld-Karten</b>, die gestaffelt von rechts hereingleiten (Slide-In)</li>
 *   <li><b>Hover-Glow</b> und Edit-Stift-Hinweis auf editierbaren Feldern</li>
 *   <li><b>Inline-Editing</b> (Doppel- oder Einfachklick): Text/Zahl/Hex-Farbe/Datum/Liste
 *       per Overlay-Editor, Boolean per Glas-Toggle, Enum per Klick-Rotation</li>
 *   <li><b>Wiggle-Animation</b> + weinrote Fehlermeldung bei Validator-Ablehnung</li>
 *   <li><b>Speichern / Verwerfen</b>-Leiste, die nur bei ungespeicherten Änderungen aufleuchtet</li>
 * </ul>
 *
 * <p>Ein einziger 16-ms-Timer treibt alle Animationen und stoppt im Ruhezustand.</p>
 */
public class FDetailPanel extends JComponent {

    // ---- Geometrie-Konstanten (über Setter anpassbar wo sinnvoll) ----
    private int pad = 14;
    private int headerHeight = 78;
    private int rowHeight = 44;
    private int rowGap = 8;
    private int footerHeight = 46;
    private int cardArc = 16;

    // ---- Modell ----
    private FDetailModel model;
    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override public void propertyChange(PropertyChangeEvent evt) {
            if ("fields".equals(evt.getPropertyName())) {
                syncAnimationArrays();
                revalidate();
            }
            repaint();
        }
    };

    // ---- Animation ----
    private final Timer timer;
    private float[] intro = new float[0];       // Slide-In 0..1 je Feld
    private float[] introDelay = new float[0];  // Frames bis Start
    private float[] hover = new float[0];       // Hover-Glow 0..1 je Feld
    private float[] wiggle = new float[0];      // Fehler-Amplitude (klingt ab)
    private float[] boolAnim = new float[0];    // Toggle-Position 0..1
    private float headerIntro = 0f;
    private double pulsePhase = 0.0;
    private float editGlow = 0f;
    private float saveHover = 0f, revertHover = 0f;
    private float dirtyGlow = 0f;
    private float errorAlpha = 0f;
    private double wigglePhase = 0.0;

    private boolean animated = true;
    private boolean introEnabled = true;
    private double easeIn = 0.20;
    private double easeOut = 0.14;
    private double pulseSpeed = 0.055;
    private int introStaggerFrames = 4;

    // ---- Interaktion ----
    private int hoverIndex = -1;
    private boolean overSave = false, overRevert = false;
    private int editIndex = -1;
    private JTextField editor;
    private String errorMessage = "";

    // ---- Stil ----
    private Color liquidTop;
    private Color liquidBottom;
    private boolean showFooter = true;
    private FTheme.ThemeListener themeListener;

    public FDetailPanel() {
        setOpaque(false);
        setFont(FTheme.getInstance().getFont(FFontRole.BODY));
        liquidTop = FTheme.getInstance().getPrimary();
        liquidBottom = FTheme.getInstance().getAccent();
        setLayout(null); // Editor-Overlay wird absolut positioniert

        timer = new Timer(16, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { tick(); }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e)   { onMove(e); }
            @Override public void mouseExited(MouseEvent e)  { hoverIndex = -1; overSave = overRevert = false; ensureRunning(); }
            @Override public void mouseClicked(MouseEvent e) { onClick(e); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public FDetailPanel(FDetailModel model) {
        this();
        setModel(model);
    }

    // =====================================================================
    // Modell / Properties
    // =====================================================================

    public FDetailModel getModel() { return model; }

    /** Setzt das Modell und startet (falls aktiviert) die Slide-In-Animation. */
    public void setModel(FDetailModel model) {
        cancelEdit();
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
        }
        syncAnimationArrays();
        playIntro();
        revalidate();
        repaint();
    }

    /** Startet die Slide-In-Animation erneut (z. B. beim Öffnen als Drawer). */
    public void playIntro() {
        if (!introEnabled || !animated) {
            Arrays.fill(intro, 1f);
            headerIntro = 1f;
            repaint();
            return;
        }
        headerIntro = 0f;
        for (int i = 0; i < intro.length; i++) {
            intro[i] = 0f;
            introDelay[i] = (i + 1) * introStaggerFrames;
        }
        ensureRunning();
    }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean animated) {
        this.animated = animated;
        if (!animated) {
            Arrays.fill(intro, 1f);
            headerIntro = 1f;
            timer.stop();
        }
        repaint();
    }

    public boolean isIntroEnabled() { return introEnabled; }
    public void setIntroEnabled(boolean introEnabled) { this.introEnabled = introEnabled; }

    public boolean isShowFooter() { return showFooter; }
    public void setShowFooter(boolean showFooter) {
        this.showFooter = showFooter;
        revalidate();
        repaint();
    }

    public Color getLiquidTop() { return liquidTop; }
    public void setLiquidTop(Color c) { this.liquidTop = c; repaint(); }

    public Color getLiquidBottom() { return liquidBottom; }
    public void setLiquidBottom(Color c) { this.liquidBottom = c; repaint(); }

    public int getRowHeight() { return rowHeight; }
    public void setRowHeight(int rowHeight) {
        this.rowHeight = Math.max(28, rowHeight);
        revalidate(); repaint();
    }

    public int getCardArc() { return cardArc; }
    public void setCardArc(int cardArc) { this.cardArc = Math.max(0, cardArc); repaint(); }

    public double getEaseIn() { return easeIn; }
    public void setEaseIn(double easeIn) { this.easeIn = clamp(easeIn, 0.02, 1.0); }

    public double getEaseOut() { return easeOut; }
    public void setEaseOut(double easeOut) { this.easeOut = clamp(easeOut, 0.02, 1.0); }

    public double getPulseSpeed() { return pulseSpeed; }
    public void setPulseSpeed(double pulseSpeed) { this.pulseSpeed = clamp(pulseSpeed, 0.005, 0.5); }

    /** Zuletzt angezeigte Validierungs-Fehlermeldung (leer, wenn keine). */
    public String getErrorMessage() { return errorMessage; }

    /** Index des Feldes, das gerade inline editiert wird; -1 wenn keines. */
    public int getEditIndex() { return editIndex; }

    // =====================================================================
    // Layout
    // =====================================================================

    private List<FDetailField> fields() {
        return model == null ? new ArrayList<FDetailField>() : model.getFields();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int n = fields().size();
        int h = pad + headerHeight + rowGap
                + n * (rowHeight + rowGap)
                + (showFooter ? footerHeight : 0) + pad;
        return new Dimension(340, Math.max(h, 160));
    }

    private RoundRectangle2D headerRect() {
        return new RoundRectangle2D.Float(pad, pad, getWidth() - 2 * pad, headerHeight, cardArc + 4, cardArc + 4);
    }

    private RoundRectangle2D rowRect(int i) {
        int y = pad + headerHeight + rowGap + i * (rowHeight + rowGap);
        return new RoundRectangle2D.Float(pad, y, getWidth() - 2 * pad, rowHeight, cardArc, cardArc);
    }

    private Rectangle2D saveRect() {
        int y = getHeight() - pad - footerHeight + 8;
        int w = 120, h = footerHeight - 16;
        return new Rectangle2D.Float(getWidth() - pad - w, y, w, h);
    }

    private Rectangle2D revertRect() {
        int y = getHeight() - pad - footerHeight + 8;
        int w = 110, h = footerHeight - 16;
        return new Rectangle2D.Float(getWidth() - pad - 120 - 10 - w, y, w, h);
    }

    private int rowAt(int x, int y) {
        for (int i = 0; i < fields().size(); i++) {
            if (rowRect(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    // =====================================================================
    // Animation-Tick
    // =====================================================================

    private void syncAnimationArrays() {
        int n = fields().size();
        intro = Arrays.copyOf(intro, n);
        introDelay = Arrays.copyOf(introDelay, n);
        hover = Arrays.copyOf(hover, n);
        wiggle = Arrays.copyOf(wiggle, n);
        boolAnim = Arrays.copyOf(boolAnim, n);
        List<FDetailField> fs = fields();
        for (int i = 0; i < n; i++) {
            if (fs.get(i).getType() == FFieldType.BOOLEAN) {
                boolAnim[i] = Boolean.TRUE.equals(fs.get(i).getValue()) ? 1f : 0f;
            }
        }
    }

    private void ensureRunning() {
        if (animated && !timer.isRunning()) {
            timer.start();
        }
        if (!animated) {
            repaint();
        }
    }

    private void tick() {
        boolean busy = false;
        // Header-Intro
        if (headerIntro < 1f) {
            headerIntro += (1f - headerIntro) * easeIn;
            if (1f - headerIntro < 0.004f) headerIntro = 1f; else busy = true;
        }
        // Feld-Intro (gestaffelt)
        for (int i = 0; i < intro.length; i++) {
            if (introDelay[i] > 0) { introDelay[i]--; busy = true; continue; }
            if (intro[i] < 1f) {
                intro[i] += (1f - intro[i]) * easeIn;
                if (1f - intro[i] < 0.004f) intro[i] = 1f; else busy = true;
            }
        }
        // Hover
        for (int i = 0; i < hover.length; i++) {
            float target = (i == hoverIndex) ? 1f : 0f;
            hover[i] += (target - hover[i]) * (float) (target > hover[i] ? easeIn : easeOut);
            if (Math.abs(target - hover[i]) < 0.004f) hover[i] = target; else busy = true;
        }
        // Boolean-Toggles
        List<FDetailField> fs = fields();
        for (int i = 0; i < boolAnim.length && i < fs.size(); i++) {
            if (fs.get(i).getType() != FFieldType.BOOLEAN) continue;
            float target = Boolean.TRUE.equals(fs.get(i).getValue()) ? 1f : 0f;
            boolAnim[i] += (target - boolAnim[i]) * 0.25f;
            if (Math.abs(target - boolAnim[i]) < 0.004f) boolAnim[i] = target; else busy = true;
        }
        // Wiggle (abklingend)
        wigglePhase += 0.9;
        for (int i = 0; i < wiggle.length; i++) {
            if (wiggle[i] > 0.01f) { wiggle[i] *= 0.90f; busy = true; }
            else wiggle[i] = 0f;
        }
        // Fehlermeldung ein-/ausblenden
        float errTarget = errorMessage.isEmpty() ? 0f : 1f;
        errorAlpha += (errTarget - errorAlpha) * 0.18f;
        if (Math.abs(errTarget - errorAlpha) < 0.01f) errorAlpha = errTarget; else busy = true;
        // Edit-Glow
        float editTarget = (editIndex >= 0) ? 1f : 0f;
        editGlow += (editTarget - editGlow) * 0.2f;
        if (Math.abs(editTarget - editGlow) < 0.004f) editGlow = editTarget; else busy = true;
        // Footer-Buttons
        float st = overSave ? 1f : 0f, rt = overRevert ? 1f : 0f;
        saveHover += (st - saveHover) * 0.22f;
        revertHover += (rt - revertHover) * 0.22f;
        if (Math.abs(st - saveHover) > 0.004f || Math.abs(rt - revertHover) > 0.004f) busy = true;
        // Dirty-Glow des Footers
        float dt = (model != null && model.isDirty()) ? 1f : 0f;
        dirtyGlow += (dt - dirtyGlow) * 0.1f;
        if (Math.abs(dt - dirtyGlow) > 0.004f) busy = true;
        // Puls läuft dauerhaft, solange sichtbar + animiert
        pulsePhase += pulseSpeed;
        busy = busy || isShowing();

        repaint();
        if (!busy) {
            timer.stop();
        }
    }

    // =====================================================================
    // Interaktion
    // =====================================================================

    private void onMove(MouseEvent e) {
        int idx = rowAt(e.getX(), e.getY());
        boolean s = idx < 0 && showFooter && saveRect().contains(e.getX(), e.getY());
        boolean r = idx < 0 && showFooter && revertRect().contains(e.getX(), e.getY());
        boolean changed = idx != hoverIndex || s != overSave || r != overRevert;
        hoverIndex = idx;
        overSave = s;
        overRevert = r;
        boolean clickable = s || r
                || (idx >= 0 && fields().get(idx).isEditable());
        setCursor(clickable ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
        String tip = null;
        if (idx >= 0) tip = fields().get(idx).getDescription();
        setToolTipText(tip);
        if (changed) ensureRunning();
    }

    private void onClick(MouseEvent e) {
        if (!isEnabled()) return;
        int idx = rowAt(e.getX(), e.getY());
        if (idx < 0) {
            if (showFooter && saveRect().contains(e.getX(), e.getY())) {
                commit();
                return;
            }
            if (showFooter && revertRect().contains(e.getX(), e.getY())) {
                revert();
                return;
            }
            cancelEdit();
            return;
        }
        FDetailField f = fields().get(idx);
        if (!f.isEditable()) return;

        switch (f.getType()) {
            case BOOLEAN:
                setFieldValue(idx, Boolean.valueOf(!Boolean.TRUE.equals(f.getValue())));
                break;
            case ENUM:
                cycleEnum(idx, f);
                break;
            default:
                startEdit(idx);
                break;
        }
    }

    private void cycleEnum(int idx, FDetailField f) {
        Object v = f.getValue();
        if (!(v instanceof Enum)) return;
        Object[] all = ((Enum<?>) v).getDeclaringClass().getEnumConstants();
        int pos = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i] == v) { pos = i; break; }
        }
        setFieldValue(idx, all[(pos + 1) % all.length]);
    }

    /** Startet den Inline-Editor für ein editierbares Feld. */
    public void startEdit(int idx) {
        List<FDetailField> fs = fields();
        if (idx < 0 || idx >= fs.size() || !fs.get(idx).isEditable()) return;
        cancelEdit();
        editIndex = idx;
        FDetailField f = fs.get(idx);
        if (editor == null) {
            editor = new JTextField();
            editor.setOpaque(false);
            editor.setBorder(new EmptyBorder(0, 6, 0, 6));
            editor.setCaretColor(FTheme.getInstance().getPrimary());
            editor.addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent ke) {
                    if (ke.getKeyCode() == KeyEvent.VK_ENTER)  commitEdit();
                    if (ke.getKeyCode() == KeyEvent.VK_ESCAPE) cancelEdit();
                }
            });
        }
        FTheme t = FTheme.getInstance();
        editor.setFont(t.getFont(FFontRole.BODY));
        editor.setForeground(t.getText());
        editor.setText(displayText(f));
        RoundRectangle2D r = rowRect(idx);
        int labelW = labelColumnWidth();
        editor.setBounds((int) r.getX() + labelW, (int) r.getY() + 6,
                (int) r.getWidth() - labelW - 12, (int) r.getHeight() - 12);
        add(editor);
        editor.requestFocusInWindow();
        editor.selectAll();
        ensureRunning();
        repaint();
    }

    /** Übernimmt den Editor-Text ins Feld (Validator + Converter). */
    public void commitEdit() {
        if (editIndex < 0 || editor == null) return;
        int idx = editIndex;
        FDetailField f = fields().get(idx);
        String text = editor.getText();
        Object parsed;
        try {
            parsed = parseInput(f, text);
        } catch (RuntimeException ex) {
            reject(idx, "Ungültige Eingabe: " + shortMsg(ex));
            return;
        }
        if (!f.getValidator().isValid(parsed)) {
            reject(idx, f.getValidator().getErrorMessage(parsed));
            return;
        }
        setFieldValue(idx, parsed);
        closeEditor();
    }

    /** Bricht den Inline-Edit ohne Übernahme ab. */
    public void cancelEdit() {
        closeEditor();
    }

    private void closeEditor() {
        if (editor != null && editor.getParent() == this) {
            remove(editor);
        }
        editIndex = -1;
        ensureRunning();
        repaint();
    }

    private void reject(int idx, String message) {
        errorMessage = (message == null || message.isEmpty()) ? "Wert abgelehnt" : message;
        wiggle[idx] = 1f;
        ensureRunning();
    }

    private void setFieldValue(int idx, Object value) {
        FDetailField f = fields().get(idx);
        if (f.setValue(value)) {
            errorMessage = "";
        } else {
            reject(idx, f.getValidator().getErrorMessage(value));
        }
        ensureRunning();
    }

    /** Speichert alle Änderungen (Modell-Commit). */
    public void commit() {
        cancelEdit();
        if (model != null) {
            model.commit();
            errorMessage = "";
            ensureRunning();
        }
    }

    /** Verwirft alle Änderungen (Modell-Revert). */
    public void revert() {
        cancelEdit();
        if (model != null) {
            model.revert();
            errorMessage = "";
            syncAnimationArrays();
            ensureRunning();
        }
    }

    // ---- Eingabe-Parsing je Feldtyp ----

    private Object parseInput(FDetailField f, String text) {
        switch (f.getType()) {
            case NUMBER:
                String s = text.trim().replace(',', '.');
                if (s.indexOf('.') >= 0) return Double.valueOf(s);
                return Long.valueOf(s);
            case COLOR:
                return FColors.hex(text.trim());
            case DATE:
                return LocalDate.parse(text.trim());
            case LIST:
                List<String> out = new ArrayList<String>();
                for (String part : text.split(",")) {
                    String p = part.trim();
                    if (!p.isEmpty()) out.add(p);
                }
                return out;
            case STRING:
                return text;
            default:
                return f.getConverter().fromDisplay(text);
        }
    }

    private String displayText(FDetailField f) {
        Object v = f.getValue();
        switch (f.getType()) {
            case COLOR:
                if (v instanceof Color) {
                    Color c = (Color) v;
                    return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
                }
                return "";
            case LIST:
                if (v instanceof List) {
                    StringBuilder sb = new StringBuilder();
                    List<?> l = (List<?>) v;
                    for (int i = 0; i < l.size(); i++) {
                        if (i > 0) sb.append(", ");
                        sb.append(l.get(i));
                    }
                    return sb.toString();
                }
                return "";
            default:
                return f.getConverter().toDisplay(v);
        }
    }

    private static String shortMsg(Throwable t) {
        String m = t.getMessage();
        if (m == null || m.isEmpty()) m = t.getClass().getSimpleName();
        return m.length() > 60 ? m.substring(0, 57) + "…" : m;
    }

    // =====================================================================
    // Painting
    // =====================================================================

    private int labelColumnWidth() {
        return Math.max(90, (int) ((getWidth() - 2 * pad) * 0.34f));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        FTheme t = FTheme.getInstance();
        paintHeader(g2, t);
        List<FDetailField> fs = fields();
        for (int i = 0; i < fs.size(); i++) {
            paintRow(g2, t, fs.get(i), i);
        }
        if (showFooter) {
            paintFooter(g2, t);
        }
        g2.dispose();
    }

    private void paintHeader(Graphics2D g2, FTheme t) {
        float p = introEase(headerIntro);
        int slide = (int) ((1f - p) * 60);
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, p)));
        g2.translate(slide, 0);

        RoundRectangle2D r = headerRect();
        // Schatten
        paintCardShadow(g2, r, 4);
        // Glaskörper + kräftigerer Liquid-Schimmer der Hauptkarte
        Color accent = (model != null && model.getAccentColor() != null)
                ? model.getAccentColor() : liquidTop;
        g2.setPaint(new GradientPaint(
                (float) r.getX(), (float) r.getY(), FColors.withAlpha(accent, 46),
                (float) r.getX(), (float) r.getMaxY(), FColors.withAlpha(liquidBottom, 34)));
        g2.fill(r);
        g2.setColor(FColors.withAlpha(t.getSurface(), 120));
        g2.fill(r);
        paintShine(g2, r);
        // Liquid-Akzentbalken links
        Shape clip = g2.getClip();
        g2.clip(r);
        g2.setPaint(new GradientPaint(
                (float) r.getX(), (float) r.getY(), liquidTop,
                (float) r.getX(), (float) r.getMaxY(), liquidBottom));
        g2.fill(new Rectangle2D.Float((float) r.getX(), (float) r.getY(), 5f, (float) r.getHeight()));
        g2.setClip(clip);
        // Glasrand
        g2.setColor(t.getGlassRim());
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(r);

        // Pulsierender Akzent-Swatch rechts
        float pulse = 0.5f + 0.5f * (float) Math.sin(pulsePhase);
        float sw = 34f + (animated ? pulse * 4f : 0f);
        float sx = (float) r.getMaxX() - 24 - sw / 2f;
        float sy = (float) r.getCenterY() - sw / 2f + 1;
        // Glow-Ringe hinter dem Swatch
        for (int i = 3; i >= 1; i--) {
            g2.setColor(FColors.withAlpha(accent, (int) (26 * pulse) / i + 8));
            float gr = sw + i * 7f;
            g2.fill(new Ellipse2D.Float(sx + sw / 2f - gr / 2f, sy + sw / 2f - gr / 2f, gr, gr));
        }
        Ellipse2D swatch = new Ellipse2D.Float(sx, sy, sw, sw);
        g2.setPaint(new GradientPaint(sx, sy, FColors.lighten(accent, 0.12f), sx, sy + sw, FColors.darken(accent, 0.18f)));
        g2.fill(swatch);
        g2.setColor(t.getGlassHighlight());
        g2.fill(new Ellipse2D.Float(sx + sw * 0.18f, sy + sw * 0.12f, sw * 0.36f, sw * 0.24f));
        g2.setColor(t.getGlassRim());
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(swatch);

        // Titel + Untertitel
        String title = model == null ? "" : model.getTitle();
        String sub = model == null ? null : model.getSubtitle();
        int tx = (int) r.getX() + 18;
        g2.setFont(t.getFont(FFontRole.TITLE));
        g2.setColor(t.getText());
        FontMetrics fm = g2.getFontMetrics();
        int ty = (int) r.getY() + (sub == null ? (int) (r.getHeight() / 2 + fm.getAscent() / 2 - 2)
                                               : 20 + fm.getAscent() - fm.getHeight() / 2);
        g2.drawString(clipText(title, fm, (int) (r.getWidth() - 100)), tx, ty);
        if (sub != null) {
            g2.setFont(t.getFont(FFontRole.CAPTION));
            g2.setColor(t.getTextMuted());
            g2.drawString(clipText(sub, g2.getFontMetrics(), (int) (r.getWidth() - 100)), tx, ty + 20);
        }

        g2.translate(-slide, 0);
        g2.setComposite(oc);
    }

    private void paintRow(Graphics2D g2, FTheme t, FDetailField f, int i) {
        float p = introEase(intro.length > i ? intro[i] : 1f);
        int slide = (int) ((1f - p) * (80 + i * 14));
        int wig = (int) (wiggle.length > i && wiggle[i] > 0f
                ? Math.sin(wigglePhase + i) * wiggle[i] * 7 : 0);
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, Math.max(0f, p))));
        g2.translate(slide + wig, 0);

        RoundRectangle2D r = rowRect(i);
        float hv = hover.length > i ? hover[i] : 0f;
        boolean editing = (i == editIndex);
        boolean hasError = wiggle.length > i && wiggle[i] > 0.05f;

        paintCardShadow(g2, r, 3);
        // Glaskörper
        g2.setColor(FColors.withAlpha(t.getGlassBody(), (int) Math.min(255, t.getGlassFillAlpha())));
        g2.fill(r);
        g2.setColor(FColors.withAlpha(t.getSurface(), 150));
        g2.fill(r);
        // Hover-Tint
        if (hv > 0.01f) {
            g2.setColor(FColors.withAlpha(liquidTop, (int) (26 * hv)));
            g2.fill(r);
        }
        // Edit-Glow
        if (editing && editGlow > 0.01f) {
            g2.setColor(FColors.withAlpha(liquidTop, (int) (44 * editGlow)));
            g2.fill(r);
        }
        paintShine(g2, r);
        // Dirty-Marker: kleiner Liquid-Punkt links
        if (f.isDirty()) {
            g2.setPaint(new GradientPaint((float) r.getX() + 6, (float) r.getY(), liquidTop,
                    (float) r.getX() + 6, (float) r.getMaxY(), liquidBottom));
            g2.fill(new Ellipse2D.Float((float) r.getX() + 7, (float) r.getCenterY() - 3.5f, 7, 7));
        }
        // Rand: Fehler weinrot, Edit türkis, sonst Glas
        Color rim = hasError ? FColors.withAlpha(liquidBottom, 230)
                  : editing  ? FColors.withAlpha(liquidTop, 220)
                  : FColors.withAlpha(t.getGlassRim(), (int) (110 + 90 * hv));
        g2.setColor(rim);
        g2.setStroke(new BasicStroke(editing || hasError ? 1.8f : 1.3f));
        g2.draw(r);

        // Label
        int labelW = labelColumnWidth();
        g2.setFont(t.getFont(FFontRole.CAPTION));
        g2.setColor(t.getTextMuted());
        FontMetrics lfm = g2.getFontMetrics();
        int baseline = (int) (r.getCenterY() + lfm.getAscent() / 2f - 2);
        g2.drawString(clipText(f.getLabel(), lfm, labelW - 30), (int) r.getX() + 20, baseline);

        // Wert (typ-spezifisch), nicht während Inline-Edit (Editor liegt darüber)
        if (!editing) {
            paintValue(g2, t, f, i, r, labelW, hv);
        }

        // Edit-Stift-Hinweis bei Hover auf editierbarem Feld
        if (f.isEditable() && hv > 0.05f && !editing) {
            float dim = 14f;
            float ex = (float) r.getMaxX() - 24;
            float ey = (float) r.getCenterY() - dim / 2f;
            Composite pc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, hv)));
            Graphics2D ig = (Graphics2D) g2.create();
            ig.translate(ex, ey);
            FIconType.EDIT.paintGlyph(ig, (int) dim);
            ig.dispose();
            g2.setComposite(pc);
        }

        g2.translate(-(slide + wig), 0);
        g2.setComposite(oc);
    }

    private void paintValue(Graphics2D g2, FTheme t, FDetailField f, int i,
                            RoundRectangle2D r, int labelW, float hv) {
        int vx = (int) r.getX() + labelW;
        int rightPad = f.isEditable() ? 40 : 18;
        int maxW = (int) r.getMaxX() - vx - rightPad;
        Object v = f.getValue();

        switch (f.getType()) {
            case COLOR: {
                Color c = (v instanceof Color) ? (Color) v : t.getTextMuted();
                float sw = 18f;
                float sy = (float) r.getCenterY() - sw / 2f;
                float pulse = 0.5f + 0.5f * (float) Math.sin(pulsePhase * 1.4 + i);
                if (animated) {
                    g2.setColor(FColors.withAlpha(c, (int) (46 * pulse) + 12));
                    g2.fill(new Ellipse2D.Float(vx - 4, sy - 4, sw + 8, sw + 8));
                }
                RoundRectangle2D chip = new RoundRectangle2D.Float(vx, sy, sw, sw, 7, 7);
                g2.setPaint(new GradientPaint(vx, sy, FColors.lighten(c, 0.1f), vx, sy + sw, FColors.darken(c, 0.15f)));
                g2.fill(chip);
                g2.setColor(t.getGlassRim());
                g2.setStroke(new BasicStroke(1.1f));
                g2.draw(chip);
                g2.setFont(t.getFont(FFontRole.BODY));
                g2.setColor(t.getText());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue()),
                        vx + (int) sw + 10, (int) (r.getCenterY() + fm.getAscent() / 2f - 2));
                break;
            }
            case BOOLEAN: {
                float pos = boolAnim.length > i ? boolAnim[i] : (Boolean.TRUE.equals(v) ? 1f : 0f);
                float tw = 42f, th = 20f;
                float ty = (float) r.getCenterY() - th / 2f;
                RoundRectangle2D track = new RoundRectangle2D.Float(vx, ty, tw, th, th, th);
                Color on = liquidTop, off = FColors.withAlpha(t.getTextMuted(), 70);
                g2.setColor(FColors.blend(off, FColors.withAlpha(on, 150), pos));
                g2.fill(track);
                g2.setColor(t.getGlassRim());
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(track);
                float kd = th - 5f;
                float kx = vx + 2.5f + pos * (tw - kd - 5f);
                Ellipse2D knob = new Ellipse2D.Float(kx, ty + 2.5f, kd, kd);
                g2.setPaint(new GradientPaint(kx, ty, Color.WHITE, kx, ty + th, new Color(200, 220, 230)));
                g2.fill(knob);
                g2.setFont(t.getFont(FFontRole.BODY));
                g2.setColor(pos > 0.5f ? t.getText() : t.getTextMuted());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(pos > 0.5f ? "Ja" : "Nein", vx + (int) tw + 10,
                        (int) (r.getCenterY() + fm.getAscent() / 2f - 2));
                break;
            }
            case LIST: {
                if (v instanceof List) {
                    g2.setFont(t.getFont(FFontRole.CAPTION));
                    FontMetrics fm = g2.getFontMetrics();
                    int cx = vx;
                    int chipH = 18;
                    int cy = (int) r.getCenterY() - chipH / 2;
                    List<?> items = (List<?>) v;
                    for (int k = 0; k < items.size(); k++) {
                        String s = String.valueOf(items.get(k));
                        int wch = fm.stringWidth(s) + 14;
                        if (cx + wch > vx + maxW) {
                            g2.setColor(t.getTextMuted());
                            g2.drawString("…", cx, cy + chipH - 5);
                            break;
                        }
                        RoundRectangle2D chip = new RoundRectangle2D.Float(cx, cy, wch, chipH, chipH, chipH);
                        g2.setColor(FColors.withAlpha(liquidTop, 34));
                        g2.fill(chip);
                        g2.setColor(FColors.withAlpha(liquidTop, 130));
                        g2.setStroke(new BasicStroke(1f));
                        g2.draw(chip);
                        g2.setColor(t.getText());
                        g2.drawString(s, cx + 7, cy + chipH - 5);
                        cx += wch + 6;
                    }
                }
                break;
            }
            case ENUM: {
                g2.setFont(t.getFont(FFontRole.BODY));
                FontMetrics fm = g2.getFontMetrics();
                String s = f.getConverter().toDisplay(v);
                int baseline = (int) (r.getCenterY() + fm.getAscent() / 2f - 2);
                g2.setColor(t.getText());
                g2.drawString(clipText(s, fm, maxW - 18), vx, baseline);
                if (f.isEditable()) {
                    g2.setColor(FColors.withAlpha(liquidTop, (int) (120 + 100 * hv)));
                    int ax = vx + Math.min(fm.stringWidth(s), maxW - 18) + 8;
                    int ay = (int) r.getCenterY();
                    g2.fillPolygon(new int[]{ax, ax + 7, ax}, new int[]{ay - 4, ay, ay + 4}, 3);
                }
                break;
            }
            default: {
                g2.setFont(t.getFont(FFontRole.BODY));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(t.getText());
                g2.drawString(clipText(displayText(f), fm, maxW), vx,
                        (int) (r.getCenterY() + fm.getAscent() / 2f - 2));
            }
        }
    }

    private void paintFooter(Graphics2D g2, FTheme t) {
        boolean dirty = model != null && model.isDirty();
        float dg = dirtyGlow;

        // Fehlermeldung links
        if (errorAlpha > 0.02f && !errorMessage.isEmpty()) {
            Composite oc = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, errorAlpha)));
            g2.setFont(t.getFont(FFontRole.CAPTION));
            g2.setColor(FColors.lighten(liquidBottom, 0.25f));
            FontMetrics fm = g2.getFontMetrics();
            Rectangle2D rr = revertRect();
            int maxw = (int) rr.getX() - pad - 12;
            g2.drawString(clipText("⚠ " + errorMessage, fm, maxw), pad + 4,
                    (int) (rr.getCenterY() + fm.getAscent() / 2f - 2));
            g2.setComposite(oc);
        }

        paintFooterButton(g2, t, revertRect(), "Verwerfen", revertHover, false, dirty ? 1f : 0.35f + dg * 0f);
        paintFooterButton(g2, t, saveRect(), "Speichern", saveHover, true, dirty ? 1f : 0.35f);
        if (dirty && dg > 0.05f) {
            Rectangle2D sr = saveRect();
            g2.setColor(FColors.withAlpha(liquidTop, (int) (36 * dg)));
            g2.setStroke(new BasicStroke(4f));
            g2.draw(new RoundRectangle2D.Double(sr.getX() - 2, sr.getY() - 2,
                    sr.getWidth() + 4, sr.getHeight() + 4, cardArc + 4, cardArc + 4));
        }
    }

    private void paintFooterButton(Graphics2D g2, FTheme t, Rectangle2D r, String text,
                                   float hv, boolean primary, float alpha) {
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        RoundRectangle2D rr = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), cardArc, cardArc);
        if (primary) {
            g2.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), liquidTop,
                    (float) r.getX(), (float) r.getMaxY(), FColors.blend(liquidTop, liquidBottom, 0.55f)));
            g2.fill(rr);
            if (hv > 0.01f) {
                g2.setColor(FColors.withAlpha(Color.WHITE, (int) (34 * hv)));
                g2.fill(rr);
            }
        } else {
            g2.setColor(FColors.withAlpha(t.getSurface(), 170));
            g2.fill(rr);
            if (hv > 0.01f) {
                g2.setColor(FColors.withAlpha(liquidBottom, (int) (40 * hv)));
                g2.fill(rr);
            }
        }
        paintShine(g2, rr);
        g2.setColor(primary ? FColors.withAlpha(Color.WHITE, 90) : t.getGlassRim());
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(rr);
        g2.setFont(t.getFont(FFontRole.BUTTON));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(primary ? Color.WHITE : t.getText());
        g2.drawString(text, (int) (r.getCenterX() - fm.stringWidth(text) / 2f),
                (int) (r.getCenterY() + fm.getAscent() / 2f - 2));
        g2.setComposite(oc);
    }

    // ---- Mal-Helfer ----

    private void paintCardShadow(Graphics2D g2, RoundRectangle2D r, int layers) {
        FTheme t = FTheme.getInstance();
        for (int i = layers; i >= 1; i--) {
            g2.setColor(FColors.withAlpha(t.getShadow(), 16));
            g2.fill(new RoundRectangle2D.Double(r.getX() + i, r.getY() + i,
                    r.getWidth(), r.getHeight(), cardArc, cardArc));
        }
    }

    private void paintShine(Graphics2D g2, RoundRectangle2D r) {
        FTheme t = FTheme.getInstance();
        Shape clip = g2.getClip();
        g2.clip(r);
        float h = (float) r.getHeight() * 0.42f;
        g2.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(),
                FColors.withAlpha(t.getGlassHighlight(), 44),
                (float) r.getX(), (float) r.getY() + h,
                FColors.withAlpha(t.getGlassHighlight(), 0)));
        g2.fill(new Rectangle2D.Float((float) r.getX(), (float) r.getY(), (float) r.getWidth(), h));
        g2.setClip(clip);
    }

    private static float introEase(float p) {
        // sanftes Ease-Out mit leichtem Overshoot-Gefühl
        return (float) (1 - Math.pow(1 - p, 2.2));
    }

    private static String clipText(String s, FontMetrics fm, int maxW) {
        if (s == null) return "";
        if (fm.stringWidth(s) <= maxW) return s;
        String ell = "…";
        int i = s.length();
        while (i > 0 && fm.stringWidth(s.substring(0, i)) + fm.stringWidth(ell) > maxW) {
            i--;
        }
        return s.substring(0, i) + ell;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // =====================================================================
    // Theme-Bindung
    // =====================================================================

    @Override
    public void addNotify() {
        super.addNotify();
        if (themeListener == null) {
            themeListener = new FTheme.ThemeListener() {
                @Override public void themeChanged(FTheme theme) {
                    liquidTop = theme.getPrimary();
                    liquidBottom = theme.getAccent();
                    setFont(theme.getFont(FFontRole.BODY));
                    repaint();
                }
            };
        }
        FTheme.getInstance().addThemeListener(themeListener);
        ensureRunning();
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
        }
        timer.stop();
        super.removeNotify();
    }

    // =====================================================================
    // Test-Hooks (headless — nutzen dieselben Pfade wie die echte Maus)
    // =====================================================================

    /** Simuliert einen Klick auf ein Feld (nutzt onClick-Logik). */
    public void simulateClickForTest(int x, int y) {
        onClick(new MouseEvent(this, MouseEvent.MOUSE_CLICKED,
                System.currentTimeMillis(), 0, x, y, 1, false));
    }

    /** Führt n Animations-Ticks synchron aus (ohne laufenden Timer). */
    public void advanceAnimationForTest(int frames) {
        for (int i = 0; i < frames; i++) {
            tick();
        }
    }

    /** Setzt den Editor-Text und committet (für Headless-Edit-Tests). */
    public void editForTest(int fieldIndex, String text) {
        startEdit(fieldIndex);
        if (editor != null) {
            editor.setText(text);
        }
        commitEdit();
    }

    public RoundRectangle2D rowRectForTest(int i) { return rowRect(i); }
    public Rectangle2D saveRectForTest() { return saveRect(); }
}
