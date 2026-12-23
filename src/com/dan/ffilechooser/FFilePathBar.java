package com.dan.ffilechooser;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

/**
 * Der Pfad als Brotkrumen: Jeder Abschnitt führt mit einem Klick in seinen Ordner. Ist der Pfad länger als die
 * Leiste, stehen die letzten Abschnitte da und davor „…“ – wichtig ist, wo man ist, nicht, wo der Pfad beginnt.
 * Ein Klick daneben (oder Strg+L im Dialog) macht die Leiste zum Eingabefeld für einen ganzen Pfad.
 */
final class FFilePathBar extends JComponent {

    private static final long serialVersionUID = 1L;
    static final String COMPUTER = "Computer";
    private static final String MEHR = "…";
    private static final int ABSTAND = 8;      // links und rechts des Texts eines Abschnitts
    private static final int TRENNER = 14;     // Platz für das Zeichen zwischen zwei Abschnitten

    /** Wohin die Leiste meldet. */
    interface Listener {
        /** Ein Abschnitt wurde gewählt; {@code null} ist die Übersicht der Laufwerke. */
        void navigate(File dir);

        /** Ein Pfad wurde eingegeben und mit Enter bestätigt. */
        void entered(String text);
    }

    private record Segment(String label, File target, boolean mehr) {
    }

    private final JTextField feld = new JTextField();
    private Listener listener;
    private File pfad;
    private List<Segment> alle = new ArrayList<>();
    private List<Segment> sichtbar = new ArrayList<>();
    private List<Rectangle> felder = new ArrayList<>();
    private int unterMaus = -1;
    private int breiteBeimOrdnen = -1;

    FFilePathBar() {
        setLayout(null);
        setOpaque(false);
        feld.setVisible(false);
        feld.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        add(feld);
        feld.addActionListener(e -> {
            String t = feld.getText().trim();
            stopEditing();
            if (!t.isEmpty() && listener != null) {
                listener.entered(t);
            }
        });
        feld.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ffc.abbruch");
        feld.getActionMap().put("ffc.abbruch", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                stopEditing();
            }
        });
        feld.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!e.isTemporary()) {
                    stopEditing();
                }
            }
        });
        MouseAdapter maus = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = abschnittBei(e.getX(), e.getY());
                if (i != unterMaus) {
                    unterMaus = i;
                    setCursor(Cursor.getPredefinedCursor(i >= 0 ? Cursor.HAND_CURSOR : Cursor.TEXT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                unterMaus = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int i = abschnittBei(e.getX(), e.getY());
                if (i >= 0) {
                    clickSegment(i);
                } else {
                    startEditing();
                }
            }
        };
        addMouseListener(maus);
        addMouseMotionListener(maus);
        setToolTipText("Klick auf einen Abschnitt: dorthin. Klick daneben oder Strg+L: Pfad eingeben");
    }

    void setListener(Listener l) {
        listener = l;
    }

    /** Der Ordner, in dem der Dialog steht; {@code null} ist die Übersicht der Laufwerke. */
    void setPath(File dir) {
        pfad = dir;
        alle = new ArrayList<>();
        alle.add(new Segment(COMPUTER, null, false));
        List<Segment> kette = new ArrayList<>();
        for (File f = dir; f != null; f = f.getParentFile()) {
            kette.add(0, new Segment(name(f), f, false));
        }
        alle.addAll(kette);
        breiteBeimOrdnen = -1;
        unterMaus = -1;
        repaint();
    }

    /** Wie ein Abschnitt heißt: der Name des Ordners, bei einer Wurzel der Pfad ohne den Strich am Ende. */
    static String name(File f) {
        String n = f.getName();
        if (!n.isEmpty()) {
            return n;
        }
        String p = f.getPath();
        return p.length() > 1 && (p.endsWith("\\") || p.endsWith("/")) ? p.substring(0, p.length() - 1) : p;
    }

    private Font schrift() {
        return FTheme.getInstance().getFont(FFontRole.BODY);
    }

    /** Ordnet die Abschnitte in die Breite: von hinten, so viele hineinpassen; davor „…“. */
    private void ordnen() {
        int w = getWidth();
        if (w == breiteBeimOrdnen) {
            return;
        }
        breiteBeimOrdnen = w;
        FontMetrics fm = getFontMetrics(schrift());
        int platz = w - 4;
        int ab = alle.size() - 1;
        int summe = breite(fm, alle.get(ab).label());
        while (ab > 0 && summe + TRENNER + breite(fm, alle.get(ab - 1).label()) + (ab - 1 > 0 ? TRENNER + breite(fm, MEHR)
                : 0) <= platz) {
            ab--;
            summe += TRENNER + breite(fm, alle.get(ab).label());
        }
        sichtbar = new ArrayList<>();
        if (ab > 0) {
            // „…“ führt in den letzten Ordner, der nicht mehr dasteht
            sichtbar.add(new Segment(MEHR, alle.get(ab - 1).target(), true));
        }
        sichtbar.addAll(alle.subList(ab, alle.size()));
        felder = new ArrayList<>();
        int x = 2;
        int h = getHeight();
        for (int i = 0; i < sichtbar.size(); i++) {
            int b = breite(fm, sichtbar.get(i).label());
            felder.add(new Rectangle(x, 3, Math.min(b, Math.max(20, w - x - 2)), h - 6));
            x += b + TRENNER;
        }
    }

    private static int breite(FontMetrics fm, String text) {
        return fm.stringWidth(text) + 2 * ABSTAND;
    }

    private int abschnittBei(int x, int y) {
        ordnen();
        for (int i = 0; i < felder.size(); i++) {
            if (felder.get(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /** Die Abschnitte, wie sie dastehen (mit „…“, wenn vorn etwas fehlt). */
    List<String> segmentLabels() {
        ordnen();
        List<String> l = new ArrayList<>();
        for (Segment s : sichtbar) {
            l.add(s.label());
        }
        return l;
    }

    /** Alle Abschnitte von „Computer“ bis zum Ordner, auch die, die gerade hinter „…“ stehen. */
    List<String> allLabels() {
        List<String> l = new ArrayList<>();
        for (Segment s : alle) {
            l.add(s.label());
        }
        return l;
    }

    /** Wie ein Klick auf den Abschnitt mit dieser Nummer. */
    void clickSegment(int i) {
        ordnen();
        if (i < 0 || i >= sichtbar.size() || listener == null) {
            return;
        }
        // „Computer“ und ein „…“ vor dem ersten Ordner haben kein Ziel: die Übersicht der Laufwerke
        listener.navigate(sichtbar.get(i).target());
    }

    boolean isEditing() {
        return feld.isVisible();
    }

    /** Macht die Leiste zum Eingabefeld, der Pfad ist ganz markiert. */
    void startEditing() {
        FTheme t = FTheme.getInstance();
        feld.setFont(schrift());
        feld.setForeground(t.getText());
        feld.setCaretColor(t.getText());
        feld.setBackground(t.getSurface());
        feld.setSelectionColor(t.getPrimary());
        feld.setSelectedTextColor(t.getText());
        feld.setText(pfad == null ? "" : pfad.getPath());
        feld.setBounds(1, 2, getWidth() - 2, getHeight() - 4);
        feld.setVisible(true);
        feld.selectAll();
        feld.requestFocusInWindow();
        repaint();
    }

    void stopEditing() {
        if (feld.isVisible()) {
            feld.setVisible(false);
            repaint();
        }
    }

    JTextField editor() {
        return feld;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(200, 30);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(60, 30);
    }

    @Override
    public void doLayout() {
        if (feld.isVisible()) {
            feld.setBounds(1, 2, getWidth() - 2, getHeight() - 4);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FTheme t = FTheme.getInstance();
        int w = getWidth();
        int h = getHeight();
        Color rand = t.getGlassRim();
        g2.setColor(new Color(t.getSurface().getRed(), t.getSurface().getGreen(), t.getSurface().getBlue(), 150));
        g2.fillRoundRect(0, 1, w - 1, h - 3, 12, 12);
        g2.setColor(new Color(rand.getRed(), rand.getGreen(), rand.getBlue(), feld.isVisible() ? 200 : 70));
        g2.drawRoundRect(0, 1, w - 1, h - 3, 12, 12);
        if (!feld.isVisible()) {
            ordnen();
            g2.setFont(schrift());
            FontMetrics fm = g2.getFontMetrics();
            int grund = (h - fm.getHeight()) / 2 + fm.getAscent();
            Color p = t.getPrimary();
            g2.clipRect(1, 0, w - 2, h);
            for (int i = 0; i < sichtbar.size(); i++) {
                Rectangle r = felder.get(i);
                boolean letzter = i == sichtbar.size() - 1;
                if (i == unterMaus) {
                    g2.setColor(new Color(p.getRed(), p.getGreen(), p.getBlue(), 60));
                    g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
                }
                g2.setColor(letzter || i == unterMaus ? t.getText() : t.getTextMuted());
                g2.drawString(sichtbar.get(i).label(), r.x + ABSTAND, grund);
                if (!letzter) {
                    g2.setColor(new Color(t.getTextMuted().getRed(), t.getTextMuted().getGreen(), t.getTextMuted()
                            .getBlue(), 150));
                    int mx = r.x + r.width + TRENNER / 2;
                    int my = h / 2;
                    g2.drawLine(mx - 2, my - 4, mx + 2, my);
                    g2.drawLine(mx + 2, my, mx - 2, my + 4);
                }
            }
        }
        g2.dispose();
    }
}
