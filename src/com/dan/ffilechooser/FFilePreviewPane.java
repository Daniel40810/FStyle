package com.dan.ffilechooser;

import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Die Vorschau rechts im Dateidialog: zum gewählten Eintrag ein Bild oder ein Textanfang, darunter Art, Größe und
 * Zeit. Gelesen wird im Hintergrund und erst, wenn die Auswahl einen Augenblick steht; was zu einer älteren
 * Auswahl gehört, wird verworfen.
 */
final class FFilePreviewPane extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final Set<String> TEXT = Set.of("txt", "md", "sql", "log", "lst", "csv", "json", "xml", "gpx", "yml",
            "yaml", "properties", "ini", "java", "py", "js", "html", "htm", "css", "bat", "cmd", "ps1", "sh", "pls",
            "pks", "pkb", "svg", "gitignore");
    private static final int TEXTBYTES = 6000;
    private static final int TEXTZEILEN = 40;

    private final transient ExecutorService hintergrund;
    private final transient List<FFilePreviewProvider> anbieter;
    private final Timer warten;
    private transient List<FFileEntry> auswahl = List.of();
    private transient FFilePreview vorschau;
    private String titel = "";
    private boolean liest;
    private int lauf;

    FFilePreviewPane(ExecutorService hintergrund, List<FFilePreviewProvider> anbieter) {
        this.hintergrund = hintergrund;
        this.anbieter = anbieter;
        setOpaque(false);
        setPreferredSize(new Dimension(220, 200));
        warten = new Timer(140, e -> lesen());
        warten.setRepeats(false);
    }

    /** Zeigt die Vorschau zu dieser Auswahl; eine leere Auswahl zeigt den Hinweis. */
    void show(List<FFileEntry> gewaehlt) {
        auswahl = List.copyOf(gewaehlt);
        lauf++;
        if (auswahl.isEmpty()) {
            warten.stop();
            titel = "";
            vorschau = null;
            liest = false;
        } else if (auswahl.size() > 1) {
            warten.stop();
            long summe = 0;
            int dateien = 0;
            for (FFileEntry e : auswahl) {
                if (!e.directory()) {
                    summe += Math.max(0, e.size());
                    dateien++;
                }
            }
            titel = auswahl.size() + " Einträge";
            vorschau = FFilePreview.ofDetails(dateien + (dateien == 1 ? " Datei" : " Dateien") + (auswahl.size() > dateien
                    ? ", " + (auswahl.size() - dateien) + " Ordner" : ""), "zusammen " + FFileListing.size(summe));
            liest = false;
        } else {
            titel = auswahl.get(0).name();
            vorschau = FFilePreview.ofDetails(eckdaten(auswahl.get(0)).toArray(new String[0]));
            liest = isShowing();
            if (isShowing()) {
                warten.restart();
            }
        }
        repaint();
    }

    /** Wartet die Vorschau noch auf ihr Bild oder ihren Text? */
    boolean isBusy() {
        return liest;
    }

    FFilePreview shown() {
        return vorschau;
    }

    String title() {
        return titel;
    }

    private static List<String> eckdaten(FFileEntry e) {
        List<String> l = new ArrayList<>();
        l.add(e.type());
        if (!e.directory()) {
            l.add(FFileListing.size(e.size()) + (e.size() >= 1024 ? " (" + String.format("%,d", e.size()).replace(',',
                    '.') + " Byte)" : ""));
        } else if (e.drive() && e.size() > 0) {
            l.add(FFileListing.size(e.size()) + ", frei " + FFileListing.size(e.file().getFreeSpace()));
        }
        if (e.modified() > 0) {
            l.add("geändert " + new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(e.modified())));
        }
        return l;
    }

    private void lesen() {
        if (auswahl.size() != 1) {
            return;
        }
        FFileEntry e = auswahl.get(0);
        int meiner = lauf;
        int bw = Math.max(80, getWidth() - 24);
        int bh = Math.max(80, getHeight() / 2);
        List<String> eck = eckdaten(e);
        hintergrund.execute(() -> {
            FFilePreview p = null;
            try {
                p = e.directory() ? ordner(e) : datei(e.file(), bw, bh, anbieter);
            } catch (Exception | OutOfMemoryError nichts) {
                // dann bleibt es bei den Eckdaten
            }
            FFilePreview fertig = p;
            SwingUtilities.invokeLater(() -> {
                if (meiner != lauf) {
                    return;
                }
                liest = false;
                if (fertig != null) {
                    vorschau = fertig.mit(eck);
                }
                repaint();
            });
        });
    }

    private static FFilePreview ordner(FFileEntry e) {
        if (e.drive()) {
            return null;
        }
        String[] n = e.file().list();
        return n == null ? FFilePreview.ofDetails("nicht lesbar") : FFilePreview.ofDetails(n.length == 1 ? "1 Eintrag"
                : n.length + " Einträge");
    }

    /** Erst die Anbieter der Anwendung, dann Bild und Text aus eigener Kraft. */
    static FFilePreview datei(File f, int bw, int bh, List<FFilePreviewProvider> anbieter) throws Exception {
        for (FFilePreviewProvider a : anbieter) {
            try {
                FFilePreview p = a.preview(f, bw, bh);
                if (p != null) {
                    return p;
                }
            } catch (Exception dannDerNaechste) {
                // ein Anbieter, der an dieser Datei scheitert, hält die anderen nicht auf
            }
        }
        FFilePreview bild = bild(f, bw, bh);
        return bild != null ? bild : text(f);
    }

    /** Liest ein Bild schon beim Dekodieren verkleinert – ein Foto mit 50 Megapixeln füllt nicht den Speicher. */
    static FFilePreview bild(File f, int bw, int bh) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(f)) {
            if (in == null) {
                return null;
            }
            Iterator<ImageReader> it = ImageIO.getImageReaders(in);
            if (!it.hasNext()) {
                return null;
            }
            ImageReader r = it.next();
            try {
                r.setInput(in, true, true);
                int w = r.getWidth(0);
                int h = r.getHeight(0);
                if (w <= 0 || h <= 0) {
                    return null;
                }
                int sprung = (int) Math.max(1, Math.floor(Math.min(w / (double) bw, h / (double) bh)));
                ImageReadParam p = r.getDefaultReadParam();
                p.setSourceSubsampling(sprung, sprung, 0, 0);
                BufferedImage roh = r.read(0, p);
                double m = Math.min(1.0, Math.min(bw / (double) roh.getWidth(), bh / (double) roh.getHeight()));
                int zw = Math.max(1, (int) Math.round(roh.getWidth() * m));
                int zh = Math.max(1, (int) Math.round(roh.getHeight() * m));
                BufferedImage klein = new BufferedImage(zw, zh, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = klein.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(roh, 0, 0, zw, zh, null);
                g.dispose();
                return FFilePreview.ofImage(klein, w + " × " + h + " Pixel");
            } finally {
                r.dispose();
            }
        }
    }

    /** Der Anfang einer Textdatei; {@code null}, wenn die Endung oder der Inhalt nicht nach Text aussieht. */
    static FFilePreview text(File f) throws IOException {
        String endung = FFileListing.extension(f.getName());
        if (!TEXT.contains(endung) && !(endung.isEmpty() && f.length() < 64 * 1024)) {
            return null;
        }
        byte[] b;
        try (InputStream in = Files.newInputStream(f.toPath())) {
            b = in.readNBytes(TEXTBYTES);
        }
        for (byte x : b) {
            if (x == 0) {
                return null;
            }
        }
        String s;
        try {
            // am Ende kann ein Zeichen durchgeschnitten sein: deshalb nachsichtig mit den letzten Bytes
            s = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(
                    CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b, 0, Math.max(0, b.length - (b.length == TEXTBYTES
                            ? 3 : 0)))).toString();
        } catch (CharacterCodingException keinUtf8) {
            s = new String(b, StandardCharsets.ISO_8859_1);
        }
        if (s.startsWith("\uFEFF")) {
            s = s.substring(1);
        }
        StringBuilder t = new StringBuilder();
        int zeilen = 0;
        for (String z : s.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1)) {
            if (zeilen++ == TEXTZEILEN) {
                break;
            }
            t.append(z.replace("\t", "    ")).append('\n');
        }
        return t.toString().isBlank() ? null : FFilePreview.ofText(t.toString());
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(160, 100);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FTheme t = FTheme.getInstance();
        int w = getWidth();
        int h = getHeight();
        Color fl = t.getSurface();
        Color rand = t.getGlassRim();
        g2.setColor(new Color(fl.getRed(), fl.getGreen(), fl.getBlue(), 150));
        g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g2.setColor(new Color(rand.getRed(), rand.getGreen(), rand.getBlue(), 70));
        g2.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g2.clipRect(6, 6, w - 12, h - 12);
        Font klein = t.getFont(FFontRole.CAPTION);
        if (auswahl.isEmpty()) {
            g2.setFont(klein);
            g2.setColor(t.getTextMuted());
            String s = "Vorschau";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, (w - fm.stringWidth(s)) / 2, h / 2 - 6);
            String s2 = "Eintrag wählen";
            g2.drawString(s2, (w - fm.stringWidth(s2)) / 2, h / 2 + fm.getHeight() - 4);
            g2.dispose();
            return;
        }
        int x = 12;
        int y = 12;
        int breite = w - 24;
        g2.setFont(t.getFont(FFontRole.LABEL).deriveFont(Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(t.getText());
        g2.drawString(FFilePlaces.kuerzen(titel, fm, breite), x, y + fm.getAscent());
        y += fm.getHeight() + 8;
        FFilePreview p = vorschau;
        if (p != null && p.getImage() != null) {
            BufferedImage b = p.getImage();
            double m = Math.min(1.0, Math.min(breite / (double) b.getWidth(), (h * 0.55) / b.getHeight()));
            int bw = (int) Math.round(b.getWidth() * m);
            int bh = (int) Math.round(b.getHeight() * m);
            int bx = x + (breite - bw) / 2;
            // Karomuster unter durchsichtigen Bildern, wie man es aus Bildprogrammen kennt
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillRect(bx, y, bw, bh);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(b, bx, y, bw, bh, null);
            g2.setColor(new Color(rand.getRed(), rand.getGreen(), rand.getBlue(), 90));
            g2.drawRect(bx, y, bw - 1, bh - 1);
            y += bh + 10;
        } else if (p != null && p.getText() != null) {
            Font mono = new Font(Font.MONOSPACED, Font.PLAIN, Math.max(10, klein.getSize() - 1));
            g2.setFont(mono);
            FontMetrics mm = g2.getFontMetrics();
            int platz = (int) (h * 0.58);
            int oben = y;
            g2.setColor(new Color(0, 0, 0, 60));
            g2.fillRoundRect(x - 4, y - 2, breite + 8, platz + 4, 8, 8);
            g2.setColor(mischung(t.getText(), t.getTextMuted()));
            Graphics2D gt = (Graphics2D) g2.create();
            gt.clipRect(x - 2, y, breite + 4, platz);
            for (String z : p.getText().split("\n")) {
                if (y + mm.getHeight() > oben + platz) {
                    break;
                }
                gt.drawString(z, x, y + mm.getAscent());
                y += mm.getHeight();
            }
            gt.dispose();
            y = oben + platz + 12;
        }
        g2.setFont(klein);
        FontMetrics km = g2.getFontMetrics();
        g2.setColor(t.getTextMuted());
        if (p != null) {
            for (String z : p.getDetails()) {
                g2.drawString(FFilePlaces.kuerzen(z, km, breite), x, y + km.getAscent());
                y += km.getHeight() + 2;
            }
        }
        if (liest) {
            g2.setColor(t.getPrimary());
            g2.drawString("liest …", x, y + km.getAscent());
        }
        g2.dispose();
    }

    private static Color mischung(Color a, Color b) {
        return new Color((a.getRed() + b.getRed()) / 2, (a.getGreen() + b.getGreen()) / 2, (a.getBlue() + b.getBlue()) / 2);
    }
}
