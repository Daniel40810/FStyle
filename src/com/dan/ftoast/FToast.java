package com.dan.ftoast;

import com.dan.fstyle.FTheme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Kurze, nicht-modale Benachrichtigung in der Fensterecke — Glaskarte im
 * ReagenzglasBar-Look mit Typ-Icon, Titel/Nachricht, optionalem Action-Link,
 * Fortschrittsbalken und Auto-Dismiss.
 *
 * <p><b>Kein separates natives Fenster:</b> {@code FToast} ist ein normales
 * {@code JPanel} und dockt sich über {@link FToastManager} in die
 * {@code JLayeredPane} des Eltern-Fensters ein (Overlay-auf-Canvas-Prinzip,
 * konsistent mit den übrigen F-Style-Popups). Dadurch bleibt die Komponente
 * headless testbar und unabhängig von Fenstermanager-Eigenheiten.</p>
 *
 * <p>Bewusst ohne eigenes Model — der Zustand (Typ, Text, Dauer, Aktion) ist
 * unmittelbar mit dem Anzeigezeitpunkt verknüpft und daher direkt als
 * Bean-Properties gehalten. Ein einziger 16ms-Timer treibt Fade-In/-Out,
 * Slide-In/-Out, den Auto-Dismiss-Countdown und die Fortschrittsanzeige.</p>
 */
public class FToast extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int WIDTH = 320;
    private static final int PAD = 12;
    private static final int ICON_DIM = 26;
    private static final int CLOSE_DIM = 16;
    private static final int PROGRESS_H = 3;
    private static final int SLIDE_DISTANCE = 46;

    // --- Bean-Properties -------------------------------------------------------------

    private FToastType type = FToastType.INFO;
    private String title;
    private String message = "";
    private FToastDuration duration = FToastDuration.NORMAL;
    private String actionLabel;
    private FToastAction action;
    private boolean dismissible = true;
    private boolean pauseOnHover = true;
    private boolean animated = true;
    private boolean themeAware = true;

    private Color cardBackground = new Color(0x16, 0x1A, 0x24);
    private Color glassRim = new Color(140, 200, 255, 120);
    private Color titleColor = Color.WHITE;
    private Color messageColor = new Color(210, 220, 226);

    // --- Laufzeit-Zustand -------------------------------------------------------------

    private FToastManager manager;
    private FToastPosition position = FToastPosition.TOP_RIGHT;
    private double remainingMillis;
    private boolean paused = false;
    private boolean dismissed = false;
    private boolean entering = true;

    private double fadeProgress = 0.0;
    private double fadeTarget = 1.0;
    private double slideProgress = 0.0;
    private double slideTarget = 1.0;

    private Rectangle closeRect = new Rectangle();
    private Rectangle actionRect = new Rectangle();
    private List<String> cachedLines;
    private int cachedLinesWidth = -1;

    private final Timer effectTimer;
    private FTheme.ThemeListener themeListener;

    public FToast() {
        this("", FToastType.INFO);
    }

    public FToast(String message, FToastType type) {
        this.message = (message != null) ? message : "";
        this.type = (type != null) ? type : FToastType.INFO;
        setOpaque(false);
        setFocusable(false);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (pauseOnHover) {
                    paused = true;
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                paused = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (closeRect.contains(e.getPoint())) {
                    dismiss();
                } else if (action != null && actionRect.contains(e.getPoint())) {
                    action.onAction(FToast.this);
                    dismiss();
                } else if (dismissible) {
                    dismiss();
                }
            }
        };
        addMouseListener(mouse);

        effectTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tick();
            }
        });
    }

    // ======================================================================
    // Bean-Properties
    // ======================================================================

    public FToastType getType() {
        return type;
    }

    public void setType(FToastType type) {
        this.type = (type != null) ? type : FToastType.INFO;
        repaint();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        invalidateLayoutCache();
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = (message != null) ? message : "";
        invalidateLayoutCache();
    }

    public FToastDuration getDuration() {
        return duration;
    }

    public void setDuration(FToastDuration duration) {
        this.duration = (duration != null) ? duration : FToastDuration.NORMAL;
        this.remainingMillis = this.duration.millis;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public FToastAction getAction() {
        return action;
    }

    /** Setzt einen klickbaren Action-Link (z. B. "R\u00FCckgängig"), der die Toast nach Ausl\u00F6sung schlie\u00DFt. */
    public void setAction(String label, FToastAction action) {
        this.actionLabel = label;
        this.action = action;
        invalidateLayoutCache();
    }

    public boolean isDismissible() {
        return dismissible;
    }

    public void setDismissible(boolean dismissible) {
        this.dismissible = dismissible;
        repaint();
    }

    public boolean isPauseOnHover() {
        return pauseOnHover;
    }

    public void setPauseOnHover(boolean pauseOnHover) {
        this.pauseOnHover = pauseOnHover;
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public boolean isThemeAware() {
        return themeAware;
    }

    public void setThemeAware(boolean themeAware) {
        this.themeAware = themeAware;
    }

    public Color getCardBackground() {
        return cardBackground;
    }

    public void setCardBackground(Color c) {
        this.cardBackground = c;
        repaint();
    }

    public Color getGlassRim() {
        return glassRim;
    }

    public void setGlassRim(Color c) {
        this.glassRim = c;
        repaint();
    }

    private void invalidateLayoutCache() {
        cachedLines = null;
        cachedLinesWidth = -1;
        revalidate();
        repaint();
    }

    // ======================================================================
    // Anzeigen / Schließen
    // ======================================================================

    /** Zeigt die Toast in der Standard-Ecke des zu {@code ownerComponent} gehörenden Fensters an. */
    public void show(Component ownerComponent) {
        show(ownerComponent, null);
    }

    /** Zeigt die Toast an der angegebenen Ecke des zu {@code ownerComponent} gehörenden Fensters an. */
    public void show(Component ownerComponent, FToastPosition position) {
        this.remainingMillis = duration.millis;
        FToastManager mgr = FToastManager.getInstance(ownerComponent);
        mgr.enqueue(this, position);
    }

    /** Löst die Fade-/Slide-Out-Animation aus; entfernt sich danach selbst aus dem Stack. */
    public void dismiss() {
        if (dismissed) {
            return;
        }
        dismissed = true;
        fadeTarget = 0.0;
        slideTarget = 0.0;
        ensureRunning();
    }

    /** Sofortiges Entfernen ohne Animation (z. B. wenn das Eltern-Fenster geschlossen wird). */
    void dismissImmediate() {
        dismissed = true;
        effectTimer.stop();
        if (manager != null) {
            manager.onToastDismissed(this);
        }
    }

    // --- Paket-interne Anbindung an FToastManager -------------------------------------------------------------

    void attachManager(FToastManager manager, FToastPosition position) {
        this.manager = manager;
        this.position = position;
        this.remainingMillis = duration.millis;
        this.fadeProgress = 0.0;
        this.slideProgress = 0.0;
    }

    FToastPosition getAnchorPosition() {
        return position;
    }

    void playEnter() {
        entering = true;
        fadeTarget = 1.0;
        slideTarget = 1.0;
        ensureRunning();
    }

    // ======================================================================
    // Animation
    // ======================================================================

    private void ensureRunning() {
        if (!effectTimer.isRunning()) {
            effectTimer.start();
        }
    }

    void tick() {
        boolean moving = false;

        if (Math.abs(fadeTarget - fadeProgress) > 0.004) {
            fadeProgress += (fadeTarget - fadeProgress) * 0.22;
            moving = true;
        } else {
            fadeProgress = fadeTarget;
        }

        if (Math.abs(slideTarget - slideProgress) > 0.004) {
            slideProgress += (slideTarget - slideProgress) * 0.20;
            moving = true;
        } else {
            slideProgress = slideTarget;
            entering = false;
        }

        if (!dismissed && duration != FToastDuration.PERMANENT && !paused) {
            remainingMillis -= 16;
            moving = true;
            if (remainingMillis <= 0) {
                remainingMillis = 0;
                dismiss();
            }
        }

        repaint();

        if (dismissed && fadeProgress <= 0.001 && !moving) {
            effectTimer.stop();
            if (manager != null) {
                manager.onToastDismissed(this);
            }
            return;
        }
        if (!moving) {
            effectTimer.stop();
        }
    }

    // ======================================================================
    // Theme-Bindung
    // ======================================================================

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
        cardBackground = theme.getSurface();
        glassRim = theme.getGlassRim();
        titleColor = theme.getText();
        messageColor = theme.getTextMuted();
        repaint();
    }

    // ======================================================================
    // Größe & Textumbruch
    // ======================================================================

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int w = WIDTH;
        int contentW = w - PAD * 2 - ICON_DIM - 8 - CLOSE_DIM;
        List<String> lines = wrappedLines(contentW);

        Font msgFont = messageFont();
        FontMetrics fmMsg = getFontMetrics(msgFont);
        int lineH = fmMsg.getHeight();

        int headerH = Math.max(ICON_DIM, titleFontHeight());
        int msgH = lines.size() * lineH;
        int actionH = (action != null && actionLabel != null) ? 22 : 0;
        int progressH = (duration != FToastDuration.PERMANENT) ? PROGRESS_H + 6 : 4;

        int h = PAD + headerH + 4 + msgH + actionH + progressH + PAD / 2;
        return new Dimension(w, Math.max(58, h));
    }

    private int titleFontHeight() {
        Font f = titleFont();
        return getFontMetrics(f).getHeight();
    }

    private Font titleFont() {
        Font base = getFont() != null ? getFont() : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        return base.deriveFont(Font.BOLD, 13f);
    }

    private Font messageFont() {
        Font base = getFont() != null ? getFont() : new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        return base.deriveFont(Font.PLAIN, 12f);
    }

    private List<String> wrappedLines(int maxWidth) {
        if (cachedLines != null && cachedLinesWidth == maxWidth) {
            return cachedLines;
        }
        FontMetrics fm = getFontMetrics(messageFont());
        List<String> lines = wrapText(message, fm, Math.max(40, maxWidth));
        cachedLines = lines;
        cachedLinesWidth = maxWidth;
        return lines;
    }

    private static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<String>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = (current.length() == 0) ? word : current + " " + word;
                if (fm.stringWidth(candidate) > maxWidth && current.length() > 0) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(candidate);
                }
            }
            lines.add(current.toString());
        }
        return lines;
    }

    // ======================================================================
    // Malen
    // ======================================================================

    @Override
    protected void paintComponent(Graphics g) {
        if (fadeProgress <= 0.0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) fadeProgress));

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            int dir = position.left ? -1 : 1;
            double slideOffset = (1.0 - slideProgress) * SLIDE_DISTANCE * dir;
            g2.translate(slideOffset, 0);

            RoundRectangle2D.Float card = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 14, 14);

            // Schatten
            for (int i = 3; i >= 1; i--) {
                g2.setColor(new Color(0, 0, 0, 18 + i * 8));
                g2.fill(new RoundRectangle2D.Float(0.5f + i * 0.7f, 0.5f + i * 1f, w - 1, h - 1, 14, 14));
            }

            g2.setColor(cardBackground);
            g2.fill(card);

            // linker Akzentstreifen (Typfarbe)
            Shape oldClip = g2.getClip();
            g2.clip(card);
            g2.setColor(type.accentColor);
            g2.fillRect(0, 0, 4, h);
            g2.setClip(oldClip);

            g2.setStroke(new BasicStroke(1f));
            g2.setColor(glassRim);
            g2.draw(card);

            paintContent(g2, w, h);

        } finally {
            g2.dispose();
        }
    }

    private void paintContent(Graphics2D g2, int w, int h) {
        int x = PAD + 4;
        int y = PAD;

        // Icon-Kreis
        g2.setColor(type.accentColor);
        g2.fillOval(x, y, ICON_DIM, ICON_DIM);
        Graphics2D ig = (Graphics2D) g2.create();
        ig.translate(x + ICON_DIM * 0.06, y + ICON_DIM * 0.06);
        type.paintGlyph(ig, ICON_DIM * 0.88f);
        ig.dispose();

        int textX = x + ICON_DIM + 8;
        int textAreaW = w - textX - PAD - CLOSE_DIM;

        // Titel oder Typ-Label
        g2.setFont(titleFont());
        g2.setColor(titleColor);
        String headline = (title != null && !title.isEmpty()) ? title : defaultHeadline();
        FontMetrics fmTitle = g2.getFontMetrics();
        g2.drawString(headline, textX, y + fmTitle.getAscent());

        // Schließen-Button
        int closeX = w - PAD - CLOSE_DIM;
        int closeY = PAD - 2;
        closeRect = new Rectangle(closeX - 4, closeY - 4, CLOSE_DIM + 8, CLOSE_DIM + 8);
        if (dismissible) {
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(messageColor);
            g2.draw(new Line2D.Float(closeX, closeY, closeX + CLOSE_DIM * 0.6f, closeY + CLOSE_DIM * 0.6f));
            g2.draw(new Line2D.Float(closeX + CLOSE_DIM * 0.6f, closeY, closeX, closeY + CLOSE_DIM * 0.6f));
        }

        // Nachricht (mehrzeilig)
        g2.setFont(messageFont());
        g2.setColor(messageColor);
        FontMetrics fmMsg = g2.getFontMetrics();
        List<String> lines = wrappedLines(textAreaW);
        int lineY = y + Math.max(ICON_DIM, fmTitle.getHeight()) + 4 + fmMsg.getAscent();
        for (String line : lines) {
            g2.drawString(line, textX, lineY);
            lineY += fmMsg.getHeight();
        }

        // Action-Link
        if (action != null && actionLabel != null) {
            g2.setFont(titleFont());
            FontMetrics fmAction = g2.getFontMetrics();
            int aw = fmAction.stringWidth(actionLabel);
            int ax = w - PAD - aw;
            int ay = lineY + 4;
            g2.setColor(type.accentColor);
            g2.drawString(actionLabel, ax, ay);
            g2.drawLine(ax, ay + 2, ax + aw, ay + 2);
            actionRect = new Rectangle(ax - 4, ay - fmAction.getAscent() - 2, aw + 8, fmAction.getHeight() + 6);
        } else {
            actionRect = new Rectangle();
        }

        // Fortschrittsbalken
        if (duration != FToastDuration.PERMANENT) {
            double frac = Math.max(0.0, Math.min(1.0, remainingMillis / (double) duration.millis));
            int barY = h - PROGRESS_H - 4;
            g2.setColor(new Color(255, 255, 255, 24));
            g2.fillRoundRect(PAD, barY, w - PAD * 2, PROGRESS_H, PROGRESS_H, PROGRESS_H);
            g2.setColor(type.accentColor);
            g2.fillRoundRect(PAD, barY, (int) ((w - PAD * 2) * frac), PROGRESS_H, PROGRESS_H, PROGRESS_H);
        }
    }

    private String defaultHeadline() {
        switch (type) {
            case SUCCESS:
                return "Erfolgreich";
            case WARNING:
                return "Warnung";
            case ERROR:
                return "Fehler";
            case INFO:
            default:
                return "Hinweis";
        }
    }

    // ======================================================================
    // Statische Convenience-API
    // ======================================================================

    public static FToast info(Component owner, String message) {
        return show(owner, message, FToastType.INFO, FToastDuration.NORMAL, null, null, null);
    }

    public static FToast success(Component owner, String message) {
        return show(owner, message, FToastType.SUCCESS, FToastDuration.SHORT, null, null, null);
    }

    public static FToast warning(Component owner, String message) {
        return show(owner, message, FToastType.WARNING, FToastDuration.NORMAL, null, null, null);
    }

    public static FToast error(Component owner, String message) {
        return show(owner, message, FToastType.ERROR, FToastDuration.LONG, null, null, null);
    }

    public static FToast error(Component owner, String message, String actionLabel, FToastAction action) {
        return show(owner, message, FToastType.ERROR, FToastDuration.LONG, null, actionLabel, action);
    }

    public static FToast show(Component owner, String message, FToastType type) {
        return show(owner, message, type, FToastDuration.NORMAL, null, null, null);
    }

    public static FToast show(Component owner, String message, FToastType type, FToastDuration duration) {
        return show(owner, message, type, duration, null, null, null);
    }

    public static FToast show(Component owner, String message, FToastType type, FToastDuration duration,
                               String actionLabel, FToastAction action) {
        return show(owner, message, type, duration, null, actionLabel, action);
    }

    private static FToast show(Component owner, String message, FToastType type, FToastDuration duration,
                                String title, String actionLabel, FToastAction action) {
        FToast t = new FToast(message, type);
        if (title != null) {
            t.setTitle(title);
        }
        t.setDuration(duration);
        if (actionLabel != null && action != null) {
            t.setAction(actionLabel, action);
        }
        t.show(owner);
        return t;
    }
}
