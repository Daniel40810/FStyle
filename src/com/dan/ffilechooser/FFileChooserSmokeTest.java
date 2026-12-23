package com.dan.ffilechooser;

import com.dan.ficons.FIconType;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FThemePreset;
import com.dan.ftable.FTableDensity;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.ListSelectionModel;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;

/**
 * Rauchtest für {@link FFileChooser}.
 *
 * <p>Ohne Bildschirm prüft er, was ohne Fenster geht: Filter und Muster, das Lesen eines Ordners, Arten und
 * Größen, das Auflösen getippter Pfade, die gemalten Symbole und die eingebaute Vorschau. Mit Bildschirm öffnet er
 * den Dialog (nicht modal) über einem eigenen Ordnerbaum im Temp-Verzeichnis und spielt ihn durch: Navigation,
 * Orte, Pfadleiste, Sortieren, Verstecktes, Namensfeld mit Pfaden und Mustern, Speichern mit Endung und Nachfrage,
 * Öffnen, Mehrfachauswahl, Ordnerwahl, Merken, Vorschau, Größe, Styler.</p>
 *
 * <p>Der Test schreibt nichts außerhalb seines Temp-Ordners, löscht ihn am Ende wieder und setzt {@code user.home}
 * für seinen Lauf dorthin. Unter Windows nennt die Shell den Ordner „Dokumente“ unabhängig von {@code user.home};
 * dort öffnet eine Prüfung den echten Dokumente-Ordner – nur lesend. Nicht Teil des Bibliotheks-JARs.</p>
 */
public final class FFileChooserSmokeTest {

    private static int checks;
    private static int failures;
    private static File heim;
    private static File doku;
    private static FFileChooserMemory merker;

    private FFileChooserSmokeTest() {
    }

    public static void main(String[] args) throws Exception {
        long t0 = System.currentTimeMillis();
        heim = Files.createTempDirectory("ffilechooser-").toFile();
        doku = new File(heim, "Documents");
        baum();
        System.setProperty("user.home", heim.getAbsolutePath());
        merker = FFileChooserMemory.session();
        FFileChooser.setMemory(merker);

        testFilter();
        testListing();
        testResolve();
        testMemory();
        testIcons();
        testPreviewBuiltIn();
        if (GraphicsEnvironment.isHeadless()) {
            section("Dialog");
            System.out.println("  info  kein Bildschirm – der Dialog selbst wurde nicht geprüft");
        } else {
            try {
                testSaveDialog();
                testNavigation();
                testPathBarAndPlaces();
                testNameField();
                testSaveResults();
                testOpenAndMulti();
                testDirectoryMode();
                testRemember();
                testTypeAheadAndNewFolder();
                testPreviewPane();
                testSizeAndStyler();
                testPaint();
            } catch (Throwable t) {
                t.printStackTrace();
                check("kein Abbruch durch eine Ausnahme: " + t, false);
            }
        }

        aufraeumen();
        System.out.println();
        System.out.println("Laufzeit: " + (System.currentTimeMillis() - t0) + " ms");
        System.out.println(failures == 0 ? "OK — " + checks + " Prüfungen bestanden." : "FEHLER — " + failures + " von "
                + checks + " Prüfungen fehlgeschlagen.");
        System.exit(failures > 0 ? 1 : 0);
    }

    // ================================================================ der Ordnerbaum

    private static void baum() throws IOException {
        for (String d : new String[] {"Documents/Archiv", "Documents/Projekte/Tief/Tiefer/Am Tiefsten", "Desktop",
            "Downloads", "Pictures"}) {
            new File(heim, d).mkdirs();
        }
        schreibe("bericht.md", "# Stand des Archivs\n\nORD_DEMO@PDBORCL\n\n## Bestand\n");
        schreibe("matrix.md", "| Quelle | Methoden |\n|---|---:|\n");
        schreibe("protokoll.sql", "SELECT COUNT(*) FROM ka_medium;\n".repeat(60));
        schreibe("notizen.txt", "Größe und Übersicht\n");
        schreibe("daten.csv", "a;b;c\n1;2;3\n");
        schreibe(".versteckt", "x");
        if (File.separatorChar != '/') {
            // unter Windows versteckt nicht der Punkt, sondern das Attribut
            Files.setAttribute(new File(doku, ".versteckt").toPath(), "dos:hidden", true);
        }
        Files.write(new File(doku, "film.avi").toPath(), new byte[150_000]);
        Files.write(new File(doku, "ton.wav").toPath(), new byte[90_000]);
        BufferedImage b = new BufferedImage(320, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = b.createGraphics();
        g.setColor(new java.awt.Color(0x1B6CA8));
        g.fillRect(0, 0, 320, 200);
        g.setColor(new java.awt.Color(0xE04030));
        g.fillRect(150, 40, 20, 160);
        g.dispose();
        ImageIO.write(b, "png", new File(doku, "leuchtturm.png"));
        for (int i = 1; i <= 40; i++) {
            Files.writeString(new File(doku, String.format("Archiv/lauf_%03d.log", i)).toPath(), "zeile\n".repeat(i));
        }
    }

    /** Löscht den eigenen Ordnerbaum wieder; was sich nicht löschen lässt, bleibt und wird genannt. */
    private static void aufraeumen() {
        try (java.util.stream.Stream<java.nio.file.Path> alles = Files.walk(heim.toPath())) {
            alles.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException bleibt) {
                    // unten gemeldet
                }
            });
        } catch (IOException bleibt) {
            // unten gemeldet
        }
        if (heim.exists()) {
            System.out.println();
            System.out.println("  info  der Temp-Ordner ließ sich nicht ganz löschen: " + heim);
        }
    }

    private static void schreibe(String name, String text) throws IOException {
        Files.writeString(new File(doku, name).toPath(), text, StandardCharsets.UTF_8);
    }

    // ================================================================ ohne Fenster

    private static void testFilter() {
        section("Filter und Muster");
        FFileFilter sql = new FFileFilter("SQL-Skript", "sql", ".PLS");
        check("Endungen ohne Groß/Klein, auch mit Punkt angegeben", sql.acceptName("a.SQL") && sql.acceptName("b.pls")
                && !sql.acceptName("c.txt") && !sql.acceptName("sql"));
        check("Beschreibung nennt die Endungen", sql.getDescription().equals("SQL-Skript (*.sql, *.pls)"));
        check("nennt die Beschreibung sie schon, nicht doppelt", new FFileFilter("Markdown (*.md)", "md").getDescription()
                .equals("Markdown (*.md)"));
        check("die erste Endung ist die zum Anhängen", "sql".equals(sql.getDefaultExtension())
                && FFileFilter.ALL_FILES.getDefaultExtension() == null);
        check("Ordner gehen immer durch", sql.accept(doku) && FFileFilter.ALL_FILES.accept(new File(doku, "x.bin")));
        FFileFilter m = FFileFilter.pattern("bericht*.M?");
        check("Muster mit * und ?, ohne Groß/Klein", m.isPatternFilter() && m.acceptName("Bericht_2026.md") && m.acceptName(
                "bericht.mx") && !m.acceptName("bericht.markdown") && !m.acceptName("xbericht.md"));
        check("Sonderzeichen im Muster zählen wörtlich", FFileFilter.pattern("a(1).*").acceptName("a(1).txt")
                && !FFileFilter.pattern("a.txt").acceptName("abtxt"));
        check("isPattern", FFileFilter.isPattern("*.sql") && FFileFilter.isPattern("a?.b") && !FFileFilter.isPattern("a.b")
                && !FFileFilter.isPattern(null));
        check("Muster heißt in der Auswahl „Muster …“", m.getDescription().equals("Muster bericht*.M?"));
    }

    private static void testListing() throws IOException {
        section("Ordner lesen, Arten, Größen");
        check("Endung: klein, ohne Punkt; „.gitignore“ und „a.“ haben keine", FFileListing.extension("Bild.PNG").equals(
                "png") && FFileListing.extension(".gitignore").isEmpty() && FFileListing.extension("a.").isEmpty()
                && FFileListing.extension("a.tar.gz").equals("gz"));
        check("Art in Worten", FFileListing.typeOf("x.sql").equals("SQL-Skript") && FFileListing.typeOf("x.md").equals(
                "Markdown") && FFileListing.typeOf("x.xyz").equals("XYZ-Datei") && FFileListing.typeOf("LIESMICH").equals(
                        "Datei"));
        check("Symbol je Art", FFileListing.kindOf("a.png") == FFileKind.IMAGE && FFileListing.kindOf("a.wav")
                == FFileKind.AUDIO && FFileListing.kindOf("a.avi") == FFileKind.VIDEO && FFileListing.kindOf("a.sql")
                        == FFileKind.CODE && FFileListing.kindOf("a.pdf") == FFileKind.DOCUMENT && FFileListing.kindOf(
                                "a.zip") == FFileKind.ARCHIVE && FFileListing.kindOf("a.csv") == FFileKind.DATA
                && FFileListing.kindOf("a.q") == FFileKind.OTHER);
        check("Größe in Worten", FFileListing.size(512).equals("512 B") && FFileListing.size(1536).equals("1,5 KB")
                && FFileListing.size(150_000).equals("146,5 KB") && FFileListing.size(5L * 1024 * 1024).equals("5,0 MB")
                && FFileListing.size(-1).isEmpty());
        List<FFileEntry> l = FFileListing.read(doku);
        long ordner = l.stream().filter(FFileEntry::directory).count();
        check("Dokumente: 2 Ordner und 9 Dateien gelesen", ordner == 2 && l.size() == 11);
        FFileEntry film = l.stream().filter(e -> e.name().equals("film.avi")).findFirst().orElseThrow();
        check("Datei: Größe, Zeit, Art, Symbol", film.size() == 150_000 && film.modified() > 0 && film.type().equals(
                "AVI-Film") && film.kind() == FFileKind.VIDEO && !film.directory() && !film.hidden());
        FFileEntry archiv = l.stream().filter(e -> e.name().equals("Archiv")).findFirst().orElseThrow();
        check("Ordner: keine Größe, Art „Ordner“", archiv.directory() && archiv.size() < 0 && archiv.type().equals("Ordner")
                && archiv.kind() == FFileKind.FOLDER);
        check(File.separatorChar == '/' ? "unter Unix versteckt der Punkt am Anfang: „.versteckt“"
                : "unter Windows versteckt das Attribut: „.versteckt“", l.stream().anyMatch(e -> e.name().equals(
                        ".versteckt") && e.hidden()));
        boolean wirft = false;
        try {
            FFileListing.read(new File(doku, "gibt es nicht"));
        } catch (IOException e) {
            wirft = true;
        }
        check("ein Ordner, den es nicht gibt, wirft", wirft);
        List<FFileEntry> w = FFileListing.roots();
        check("Laufwerke: mindestens eines, als Ordner und Laufwerk", !w.isEmpty() && w.stream().allMatch(e -> e.drive()
                && e.directory() && e.kind() == FFileKind.DRIVE));
        // in den Orten ist wenig Platz: gekürzt darf der Name werden, der Buchstabe nicht
        check("Laufwerk in den Orten: der Buchstabe zuerst („C: Lokaler Datenträger“), ohne Buchstaben der Name",
                FFileListing.driveLabel("Lokaler Datenträger (C:)", new File("C:\\")).equals("C: Lokaler Datenträger")
                        && FFileListing.driveLabel("Elements (D:)", new File("D:\\")).equals("D: Elements")
                        && FFileListing.driveLabel("C:\\", new File("C:\\")).equals("C:") && FFileListing.driveLabel("",
                                new File("E:\\")).equals("E:") && FFileListing.driveLabel("/", new File("/")).equals("/"));
    }

    private static void testResolve() {
        section("Getippte Pfade");
        File tief = new File(doku, "Projekte/Tief");
        check("ein Name im Ordner", new File(doku, "a.sql").equals(FFileChooser.resolve(doku, "a.sql")));
        check("ein ganzer Pfad", tief.equals(FFileChooser.resolve(doku, tief.getAbsolutePath())));
        check("„..“ und „.“ werden aufgelöst", heim.equals(FFileChooser.resolve(doku, "..")) && doku.equals(
                FFileChooser.resolve(tief, "../..")) && new File(doku, "x").equals(FFileChooser.resolve(doku, "./x")));
        check("„~“ ist der Benutzerordner", heim.equals(FFileChooser.resolve(doku, "~")) && new File(heim, "Desktop").equals(
                FFileChooser.resolve(null, "~/Desktop")));
        check("in Anführungszeichen, mit Leerzeichen darum", new File(doku, "a b.txt").equals(FFileChooser.resolve(doku,
                "  \"a b.txt\" ")));
        check("ohne Ordner wird aus einem bloßen Namen nichts", FFileChooser.resolve(null, "a.sql") == null
                && FFileChooser.resolve(doku, "  ") == null);
        FFileFilter sql = new FFileFilter("SQL", "sql");
        check("Endung anhängen, wenn keine da ist", new File(doku, "neu.sql").equals(FFileChooser.withExtension(new File(
                doku, "neu"), sql)));
        check("eine vorhandene Endung bleibt, „name.“ bleibt, „Alle Dateien“ hängt nichts an", new File(doku, "neu.txt")
                .equals(FFileChooser.withExtension(new File(doku, "neu.txt"), sql)) && new File(doku, "neu.").equals(
                        FFileChooser.withExtension(new File(doku, "neu."), sql)) && new File(doku, "neu").equals(
                                FFileChooser.withExtension(new File(doku, "neu"), FFileFilter.ALL_FILES)));
    }

    private static void testMemory() {
        section("Merker");
        FFileChooserMemory m = FFileChooserMemory.session();
        m.put("a", "1");
        boolean da = "1".equals(m.get("a"));
        m.put("a", null);
        check("merkt, liefert, vergisst mit null", da && m.get("a") == null && m.get("nie") == null);
        FFileChooser.setMemory(null);
        check("ohne Speicher gilt die Sitzung", FFileChooser.getMemory() != null);
        FFileChooser.setMemory(merker);
    }

    private static void testIcons() {
        section("Symbole");
        boolean voll = true;
        for (FIconType t : new FIconType[] {FIconType.FOLDER, FIconType.FILE, FIconType.DRIVE, FIconType.HOME}) {
            for (int d : new int[] {16, 32, 48}) {
                voll &= deckend(t.toImage(d)) >= 10;
            }
        }
        check("FIconType FOLDER, FILE, DRIVE, HOME malen bei 16, 32 und 48 Pixeln", voll);
        check("über den Namen zu finden, mit deutschem Titel", FIconType.find("folder") == FIconType.FOLDER
                && FIconType.HOME.getLabel().equals("Benutzerordner"));
        boolean arten = true;
        for (FFileKind k : FFileKind.values()) {
            BufferedImage b = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = b.createGraphics();
            FFileGlyphs.icon(k).paintIcon(null, g, 0, 0);
            g.dispose();
            arten &= deckend(b) >= 30;
        }
        check("je Dateiart ein Symbol für die Liste", arten);
        boolean striche = true;
        for (FFileGlyphs.Place p : FFileGlyphs.Place.values()) {
            BufferedImage b = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = b.createGraphics();
            FFileGlyphs.paintPlace(g, p, 0, 0, 16, java.awt.Color.WHITE);
            g.dispose();
            striche &= deckend(b) >= 12;
        }
        for (FFileGlyphs.Tool t : FFileGlyphs.Tool.values()) {
            BufferedImage b = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = b.createGraphics();
            FFileGlyphs.paintTool(g, t, 0, 0, 16, java.awt.Color.WHITE);
            g.dispose();
            striche &= deckend(b) >= 12;
        }
        check("Strichsymbole für alle Orte und Knöpfe", striche);
    }

    private static int deckend(BufferedImage b) {
        int n = 0;
        for (int y = 0; y < b.getHeight(); y++) {
            for (int x = 0; x < b.getWidth(); x++) {
                if ((b.getRGB(x, y) >>> 24) > 8) {
                    n++;
                }
            }
        }
        return n;
    }

    private static void testPreviewBuiltIn() throws Exception {
        section("Eingebaute Vorschau");
        FFilePreview b = FFilePreviewPane.bild(new File(doku, "leuchtturm.png"), 200, 150);
        check("Bild: verkleinert in den Rahmen, mit den echten Maßen darunter", b != null && b.getImage() != null && b
                .getImage().getWidth() <= 200 && b.getImage().getHeight() <= 150 && b.getDetails().equals(List.of(
                        "320 × 200 Pixel")));
        check("kein Bild: null", FFilePreviewPane.bild(new File(doku, "bericht.md"), 200, 150) == null);
        FFilePreview t = FFilePreviewPane.text(new File(doku, "bericht.md"));
        check("Text: der Anfang der Datei", t != null && t.getText().startsWith("# Stand des Archivs\n"));
        File latin = new File(doku, "latin.txt");
        Files.write(latin.toPath(), "Größe\n".getBytes(StandardCharsets.ISO_8859_1));
        FFilePreview l = FFilePreviewPane.text(latin);
        check("kein UTF-8: als Latin-1 gelesen", l != null && l.getText().startsWith("Größe"));
        latin.delete();
        check("Binäres mit Text-Endung und fremde Endungen: null", FFilePreviewPane.text(new File(doku, "film.avi")) == null);
        FFilePreviewProvider eigen = (f, w, h) -> f.getName().endsWith(".avi") ? FFilePreview.ofDetails("8 Bilder", "AVI")
                : null;
        FFilePreviewProvider kaputt = (f, w, h) -> {
            throw new IOException("kann ich nicht");
        };
        FFilePreview a = FFilePreviewPane.datei(new File(doku, "film.avi"), 200, 150, List.of(kaputt, eigen));
        check("ein eigener Anbieter geht vor; einer, der scheitert, hält den nächsten nicht auf", a != null && a.getDetails()
                .equals(List.of("8 Bilder", "AVI")));
        FFilePreview e = FFilePreviewPane.datei(new File(doku, "leuchtturm.png"), 200, 150, List.of(eigen));
        check("fühlt er sich nicht zuständig, greift die eingebaute", e != null && e.getImage() != null);
    }

    // ================================================================ mit Fenster

    private static FFileChooser zeigen(FFileChooserBuilder b) throws Exception {
        FFileChooser fc = ui(() -> {
            FFileChooser f = b.build();
            f.setModalityType(Dialog.ModalityType.MODELESS);
            f.overwriteAnswer(x -> true);
            f.vorbereiten();
            f.setVisible(true);
            return f;
        });
        fertig(fc);
        return fc;
    }

    /** Wartet, bis der Ordner gelesen ist. */
    private static void fertig(FFileChooser fc) throws Exception {
        warte(() -> !fc.isBusy(), 8000);
        ui(() -> null);
    }

    private static void zu(FFileChooser fc) throws Exception {
        ui(() -> {
            if (fc.isDisplayable()) {
                fc.dispose();
            }
            return null;
        });
    }

    private static void testSaveDialog() throws Exception {
        section("Speichern-Dialog über die Kette");
        boolean[] vorher = new boolean[1];
        FFileChooser fc = ui(() -> {
            FFileChooser f = FFileChooser.save(null).title("Protokoll speichern").fileName("protokoll_neu.sql").filter(
                    "SQL-Skript", "sql").filter("Markdown", "md").directory(doku).remember("protokoll").build();
            vorher[0] = !f.isBusy() && f.shownNames().isEmpty();
            return f;
        });
        check("vor dem Zeigen ist noch nichts gelesen", vorher[0]);
        zu(fc);
        fc = zeigen(FFileChooser.save(null).title("Protokoll speichern").fileName("protokoll_neu.sql").filter("SQL-Skript",
                "sql").filter("Markdown", "md").directory(doku).remember("protokoll"));
        FFileChooser f = fc;
        check("Titel, Modus, Knopf", ui(f::getTitle).equals("Protokoll speichern") && ui(f::getMode)
                == FFileChooserMode.SAVE_FILE && ui(() -> f.approveButton().getText()).equals("Speichern"));
        check("der erste Filter ist gewählt, „Alle Dateien“ steht dabei", ui(() -> f.getFilter().getName()).equals(
                "SQL-Skript") && ui(() -> f.filterCombo().getItemCount()) == 3);
        check("der Name steht im Feld", ui(f::getFileName).equals("protokoll_neu.sql"));
        check("Liste: Ordner oben, dann nur SQL", ui(f::shownNames).equals(List.of("Archiv", "Projekte", "protokoll.sql")));
        check("Status zählt", ui(f::statusText).equals("2 Ordner, 1 Datei"));
        // ein langer Pfad (der Temp-Ordner unter Windows) passt nicht ganz hinein: dann steht vorn „…“
        List<String> ganz = ui(() -> f.pathBar().allLabels());
        List<String> pfad = ui(() -> f.pathBar().segmentLabels());
        check("Pfad: beginnt bei „Computer“, endet im Ordner; passt er nicht, steht vorn „…“", ganz.get(0).equals(
                "Computer") && ganz.get(ganz.size() - 1).equals("Documents") && pfad.get(pfad.size() - 1).equals(
                        "Documents") && (pfad.equals(ganz) || pfad.get(0).equals("…") && pfad.subList(1, pfad.size())
                                .equals(ganz.subList(ganz.size() - pfad.size() + 1, ganz.size()))));
        ui(() -> {
            f.setFilter(FFileFilter.ALL_FILES);
            return null;
        });
        check("„Alle Dateien“: acht Dateien, Verstecktes fehlt", ui(f::shownNames).equals(List.of("Archiv", "Projekte",
                "bericht.md", "daten.csv", "film.avi", "leuchtturm.png", "matrix.md", "notizen.txt", "protokoll.sql",
                "ton.wav")));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.HIDDEN).doClick();
            return null;
        });
        check("Schalter „Verstecktes“: gemerkt, und „.versteckt“ steht da", ui(f::isShowHidden) && "true".equals(merker
                .get("ffilechooser.hidden")) && ui(f::shownNames).contains(".versteckt"));
        ui(() -> {
            f.setShowHidden(false);
            return null;
        });

        ui(() -> {
            f.sortBy(2, SortOrder.DESCENDING);
            return null;
        });
        List<String> gross = ui(f::shownNames);
        check("nach Größe abwärts: Ordner bleiben oben, dann die größte Datei", gross.subList(0, 3).equals(List.of("Archiv",
                "Projekte", "film.avi")) && gross.get(3).equals("ton.wav"));
        ui(() -> {
            f.sortBy(0, SortOrder.DESCENDING);
            return null;
        });
        List<String> ab = ui(f::shownNames);
        check("nach Name abwärts: Ordner oben (selbst abwärts), Dateien von hinten", ab.subList(0, 3).equals(List.of(
                "Projekte", "Archiv", "ton.wav")));
        check("die Folge ist gemerkt", "0,DESCENDING".equals(merker.get("ffilechooser.sort")));
        ui(() -> {
            f.sortBy(0, SortOrder.ASCENDING);
            return null;
        });
        zu(fc);
    }

    private static void testNavigation() throws Exception {
        section("Navigation");
        FFileChooser f = zeigen(FFileChooser.open(null).directory(doku));
        check("am Anfang: zurück und vor aus, hoch an", !ui(() -> f.tool(FFileGlyphs.Tool.BACK).isEnabled()) && !ui(() -> f
                .tool(FFileGlyphs.Tool.FORWARD).isEnabled()) && ui(() -> f.tool(FFileGlyphs.Tool.UP).isEnabled()));
        boolean[] sofort = new boolean[1];
        ui(() -> {
            f.activateName("Archiv");
            sofort[0] = f.isBusy();
            return null;
        });
        fertig(f);
        check("gelesen wird im Hintergrund: gleich nach dem Doppelklick ist der Dialog „beschäftigt“", sofort[0]);
        check("Doppelklick auf „Archiv“: 40 Protokolle", ui(f::shownNames).size() == 40 && ui(f::statusText).equals(
                "0 Ordner, 40 Dateien") && new File(doku, "Archiv").equals(ui(f::getCurrentDirectory)));
        check("zurück ist an", ui(() -> f.tool(FFileGlyphs.Tool.BACK).isEnabled()));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.BACK).doClick();
            return null;
        });
        fertig(f);
        check("zurück: wieder Dokumente, vor ist an", doku.equals(ui(f::getCurrentDirectory)) && ui(() -> f.tool(
                FFileGlyphs.Tool.FORWARD).isEnabled()));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.FORWARD).doClick();
            return null;
        });
        fertig(f);
        check("vor: wieder Archiv", new File(doku, "Archiv").equals(ui(f::getCurrentDirectory)));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.UP).doClick();
            return null;
        });
        fertig(f);
        check("hoch: Dokumente", doku.equals(ui(f::getCurrentDirectory)));
        ui(() -> {
            // steht „Computer“ hinter „…“ (langer Pfad), führt der Ort „Computer“ links dorthin
            int computer = f.pathBar().segmentLabels().indexOf("Computer");
            if (computer >= 0) {
                f.pathBar().clickSegment(computer);
            } else {
                f.navigateTo(null, true);
            }
            return null;
        });
        fertig(f);
        check("„Computer“: die Laufwerke, hoch und „Neuer Ordner“ sind aus", ui(f::getCurrentDirectory) == null && ui(
                f::statusText).matches("\\d+ Laufwerke?") && !ui(() -> f.tool(FFileGlyphs.Tool.UP).isEnabled()) && !ui(
                        () -> f.tool(FFileGlyphs.Tool.NEW_FOLDER).isEnabled()));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.BACK).doClick();
            return null;
        });
        fertig(f);
        File weg = new File(doku, "Projekte/weg");
        weg.mkdir();
        ui(() -> {
            f.enterPath(weg.getAbsolutePath());
            return null;
        });
        fertig(f);
        weg.delete();
        ui(() -> {
            f.tool(FFileGlyphs.Tool.REFRESH).doClick();
            return null;
        });
        fertig(f);
        check("ein Ordner, der verschwunden ist: leer, und der Status sagt „Nicht lesbar“", ui(f::shownNames).isEmpty() && ui(
                f::statusText).startsWith("Nicht lesbar"));
        zu(f);
    }

    private static void testPathBarAndPlaces() throws Exception {
        section("Pfadleiste und Orte");
        FFileChooser f = zeigen(FFileChooser.open(null).directory(doku).place("Tiefer Ordner", new File(doku,
                "Projekte/Tief")));
        File tiefst = new File(doku, "Projekte/Tief/Tiefer/Am Tiefsten");
        ui(() -> {
            f.enterPath(tiefst.getAbsolutePath());
            return null;
        });
        fertig(f);
        check("ein getippter Pfad öffnet den Ordner", tiefst.equals(ui(f::getCurrentDirectory)));
        ui(() -> {
            f.resizeTo(660, 430);
            return null;
        });
        Thread.sleep(150);
        List<String> eng = ui(() -> f.pathBar().segmentLabels());
        check("passt der Pfad nicht, stehen die letzten Abschnitte da und davor „…“", eng.get(0).equals("…") && eng.get(
                eng.size() - 1).equals("Am Tiefsten") && eng.size() < tiefst.getAbsolutePath().split("[/\\\\]").length);
        ui(() -> {
            f.pathBar().clickSegment(0);
            return null;
        });
        fertig(f);
        File nachMehr = ui(f::getCurrentDirectory);
        check("„…“ führt in den letzten Ordner, der nicht mehr dasteht", nachMehr != null && tiefst.getAbsolutePath()
                .startsWith(nachMehr.getAbsolutePath()) && !tiefst.equals(nachMehr));
        ui(() -> {
            f.resizeTo(940, 600);
            f.enterPath(new File(doku, "matrix.md").getAbsolutePath());
            return null;
        });
        fertig(f);
        check("der Pfad einer Datei: ihr Ordner, und sie ist gewählt", doku.equals(ui(f::getCurrentDirectory)) && ui(
                f::getFileName).equals("matrix.md"));
        ui(() -> {
            f.enterPath(new File(doku, "nirgends").getAbsolutePath());
            return null;
        });
        check("was es nicht gibt: der Status sagt es, der Ordner bleibt", ui(f::statusText).startsWith("Nicht gefunden: ")
                && doku.equals(ui(f::getCurrentDirectory)));
        ui(() -> {
            f.pathBar().startEditing();
            return null;
        });
        check("Strg+L: Eingabefeld mit dem ganzen Pfad", ui(() -> f.pathBar().isEditing()) && ui(() -> f.pathBar().editor()
                .getText()).equals(doku.getPath()));
        ui(() -> {
            f.pathBar().stopEditing();
            return null;
        });
        check("Esc: wieder Brotkrumen", !ui(() -> f.pathBar().isEditing()));

        List<FFilePlaces.Item> orte = ui(() -> f.places().items());
        List<String> namen = orte.stream().map(FFilePlaces.Item::label).toList();
        check("Orte: Benutzer, Desktop, Dokumente, Downloads, Bilder, der eigene Ort, Laufwerke mit „Computer“", namen
                .subList(0, 7).equals(List.of("Orte", heim.getName(), "Desktop", "Dokumente", "Downloads", "Bilder",
                        "Tiefer Ordner")) && namen.contains("Laufwerke") && namen.contains("Computer"));
        warte(() -> f.places().items().stream().anyMatch(i -> i.kind() == FFileGlyphs.Place.DRIVE), 5000);
        check("die Laufwerke kommen aus dem Hintergrund dazu", ui(() -> f.places().items().stream().anyMatch(i -> i.kind()
                == FFileGlyphs.Place.DRIVE)));
        int downloads = namen.indexOf("Downloads");
        ui(() -> {
            f.places().choose(downloads);
            return null;
        });
        fertig(f);
        check("ein Klick auf „Downloads“ führt hin", new File(heim, "Downloads").equals(ui(f::getCurrentDirectory)) && ui(
                f::statusText).equals("Dieser Ordner ist leer"));
        ui(() -> {
            f.places().choose(0);
            f.places().choose(namen.indexOf("Computer"));
            return null;
        });
        fertig(f);
        check("eine Überschrift tut nichts, „Computer“ zeigt die Laufwerke", ui(f::getCurrentDirectory) == null);
        zu(f);
    }

    private static void testNameField() throws Exception {
        section("Namensfeld: Ordner, Pfade, Muster");
        FFileChooser f = zeigen(FFileChooser.save(null).fileName("bericht_neu.md").directory(doku));
        ui(() -> {
            f.typeName("Archiv", true);
            return null;
        });
        fertig(f);
        check("ein Ordnername und Enter: hinein, der vorgeschlagene Name steht wieder da", new File(doku, "Archiv").equals(
                ui(f::getCurrentDirectory)) && ui(f::getFileName).equals("bericht_neu.md") && !ui(f::isApproved));
        ui(() -> {
            f.typeName("..", true);
            return null;
        });
        fertig(f);
        check("„..“ und Enter: eine Ebene hoch", doku.equals(ui(f::getCurrentDirectory)));
        ui(() -> {
            f.typeName("*.md", true);
            return null;
        });
        check("ein Muster filtert die Liste und steht in der Auswahl der Filter", ui(f::shownNames).equals(List.of("Archiv",
                "Projekte", "bericht.md", "matrix.md")) && ui(() -> f.getFilter().getDescription()).equals("Muster *.md")
                && ui(f::getFileName).equals("bericht_neu.md"));
        ui(() -> {
            f.typeName("*.xyz", true);
            return null;
        });
        check("passt nichts: die Ordner bleiben; das neue Muster ersetzt das alte in der Auswahl", ui(f::shownNames).equals(
                List.of("Archiv", "Projekte")) && ui(() -> f.filterCombo().getItemCount()) == 2);
        ui(() -> {
            f.typeName("bericht_neu.md", false);
            f.selectNames("Projekte");
            f.approveButton().doClick();
            return null;
        });
        fertig(f);
        check("ein Ordner gewählt und der Knopf: hinein, nicht gespeichert – der Name bleibt", new File(doku, "Projekte")
                .equals(ui(f::getCurrentDirectory)) && !ui(f::isApproved) && ui(f::getFileName).equals("bericht_neu.md"));
        ui(() -> {
            f.setFilter(FFileFilter.ALL_FILES);
            f.typeName(new File(heim, "Desktop").getAbsolutePath(), true);
            return null;
        });
        fertig(f);
        check("ein ganzer Pfad zu einem Ordner und Enter: dorthin", new File(heim, "Desktop").equals(ui(
                f::getCurrentDirectory)));
        zu(f);
    }

    private static void testSaveResults() throws Exception {
        section("Speichern: Endung, Ersetzen, Fehler");
        FFileChooser f = zeigen(FFileChooser.save(null).filter("SQL-Skript", "sql").directory(doku).remember("probe"));
        ui(() -> {
            f.resizeTo(1000, 640);
            f.typeName("neu", false);
            f.approveButton().doClick();
            return null;
        });
        check("ohne Endung getippt: die des Filters hängt an", ui(f::isApproved) && new File(doku, "neu.sql").equals(ui(
                f::getSelectedFile)) && !ui(f::isDisplayable));
        check("gemerkt: Ordner für den Zweck, Ordner überhaupt, „zuletzt“, Größe", doku.getAbsolutePath().equals(merker.get(
                "ffilechooser.dir.probe")) && doku.getAbsolutePath().equals(merker.get("ffilechooser.dir")) && merker.get(
                        "ffilechooser.recent").startsWith(doku.getAbsolutePath()) && "1000,640".equals(merker.get(
                                "ffilechooser.size")));

        AtomicInteger gefragt = new AtomicInteger();
        FFileChooser g = zeigen(FFileChooser.save(null).filter("SQL-Skript", "sql").directory(doku));
        ui(() -> {
            g.overwriteAnswer(x -> {
                gefragt.incrementAndGet();
                return false;
            });
            g.typeName("protokoll", true);
            return null;
        });
        check("die Datei gibt es: gefragt; bei „Nein“ bleibt der Dialog offen", gefragt.get() == 1 && !ui(g::isApproved) && ui(
                g::isDisplayable));
        ui(() -> {
            g.overwriteAnswer(x -> true);
            g.typeName("protokoll.sql", true);
            return null;
        });
        check("bei „Ja“ ist sie gewählt", ui(g::isApproved) && new File(doku, "protokoll.sql").equals(ui(
                g::getSelectedFile)));

        FFileChooser h = zeigen(FFileChooser.save(null).directory(doku).confirmOverwrite(false).autoExtension(false));
        ui(() -> {
            h.overwriteAnswer(x -> {
                gefragt.incrementAndGet();
                return false;
            });
            h.typeName("nirgends/x.sql", true);
            return null;
        });
        check("den Ordner gibt es nicht: der Status sagt es, offen bleibt er", ui(h::statusText).startsWith(
                "Ordner nicht gefunden") && !ui(h::isApproved));
        ui(() -> {
            h.typeName("", true);
            return null;
        });
        check("leer: „Bitte einen Dateinamen eingeben“", ui(h::statusText).equals("Bitte einen Dateinamen eingeben"));
        ui(() -> {
            h.typeName("bericht.md", true);
            return null;
        });
        check("ohne Nachfrage (confirmOverwrite aus): gewählt, nicht gefragt", ui(h::isApproved) && gefragt.get() == 1);
        FFileChooser k = zeigen(FFileChooser.save(null).filter("SQL-Skript", "sql").directory(doku).autoExtension(false));
        ui(() -> {
            k.typeName("ohne", true);
            return null;
        });
        check("autoExtension aus: der Name bleibt, wie er getippt ist", new File(doku, "ohne").equals(ui(
                k::getSelectedFile)));
    }

    private static void testOpenAndMulti() throws Exception {
        section("Öffnen und Mehrfachauswahl");
        FFileChooser f = zeigen(FFileChooser.open(null).directory(doku));
        check("eine Datei auf einmal", ui(() -> f.table().getSelectionModel().getSelectionMode())
                == ListSelectionModel.SINGLE_SELECTION);
        ui(() -> {
            f.approveButton().doClick();
            return null;
        });
        check("nichts gewählt: „Bitte eine Datei wählen“", ui(f::statusText).equals("Bitte eine Datei wählen") && !ui(
                f::isApproved));
        ui(() -> {
            f.typeName("gibtsnicht.txt", true);
            return null;
        });
        check("ein Name, den es nicht gibt: „Datei nicht gefunden“", ui(f::statusText).equals(
                "Datei nicht gefunden: gibtsnicht.txt"));
        ui(() -> {
            f.selectNames("daten.csv");
            return null;
        });
        check("die Auswahl schreibt den Namen ins Feld und löscht die Meldung", ui(f::getFileName).equals("daten.csv") && ui(
                f::statusText).equals("2 Ordner, 8 Dateien"));
        ui(() -> {
            f.activateName("leuchtturm.png");
            return null;
        });
        check("Doppelklick auf eine Datei: gewählt und zu", ui(f::isApproved) && new File(doku, "leuchtturm.png").equals(ui(
                f::getSelectedFile)) && ui(f::getSelectedFiles).size() == 1);

        FFileChooser c = zeigen(FFileChooser.open(null).directory(doku));
        ui(() -> {
            c.selectNames("daten.csv");
            c.cancelButton().doClick();
            return null;
        });
        check("Abbrechen: nichts gewählt", !ui(c::isApproved) && ui(c::getSelectedFile) == null && ui(c::getSelectedFiles)
                .isEmpty());

        FFileChooser m = zeigen(FFileChooser.open(null).title("Dateien hinzufügen").multiple().directory(doku));
        check("mehrere auf einmal", ui(() -> m.table().getSelectionModel().getSelectionMode())
                == ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        ui(() -> {
            m.selectNames("ton.wav", "bericht.md", "film.avi", "Archiv");
            return null;
        });
        check("das Feld nennt die Dateien in Anführungszeichen, der Status zählt", ui(m::getFileName).equals(
                "\"bericht.md\" \"film.avi\" \"ton.wav\"") && ui(m::statusText).endsWith(" · 4 gewählt"));
        ui(() -> {
            m.approveButton().doClick();
            return null;
        });
        check("gewählt: die drei Dateien in der Folge der Liste, der Ordner nicht", ui(m::getSelectedFiles).equals(List.of(
                new File(doku, "bericht.md"), new File(doku, "film.avi"), new File(doku, "ton.wav"))) && new File(doku,
                        "bericht.md").equals(ui(m::getSelectedFile)));
        BiFunction<Component, String, File> alt = FFileChooser::showOpenDialog;
        check("die Methoden der ersten Fassung gibt es weiter", alt != null);
    }

    private static void testDirectoryMode() throws Exception {
        section("Ordner wählen");
        FFileChooser f = zeigen(FFileChooser.directory(null).directory(doku));
        check("nur Ordner in der Liste, kein Filter, Knopf „Auswählen“, Symbol Ordner", ui(f::shownNames).equals(List.of(
                "Archiv", "Projekte")) && !ui(() -> f.filterCombo().isVisible()) && ui(() -> f.approveButton().getText())
                        .equals("Auswählen") && ui(f::getLogoType) == FIconType.FOLDER && ui(f::statusText).equals(
                                "2 Ordner"));
        ui(() -> {
            f.typeName("Projekte", true);
            return null;
        });
        fertig(f);
        check("getippt und Enter: hinein, nicht gewählt", new File(doku, "Projekte").equals(ui(f::getCurrentDirectory))
                && !ui(f::isApproved));
        ui(() -> {
            f.selectNames("Tief");
            f.approveButton().doClick();
            return null;
        });
        check("ein gewählter Ordner und der Knopf: dieser Ordner", new File(doku, "Projekte/Tief").equals(ui(
                f::getSelectedFile)));
        FFileChooser g = zeigen(FFileChooser.directory(null).directory(doku));
        ui(() -> {
            g.approveButton().doClick();
            return null;
        });
        check("nichts gewählt: der Ordner, in dem der Dialog steht", doku.equals(ui(g::getSelectedFile)));
        FFileChooser h = zeigen(FFileChooser.directory(null).directory(doku));
        ui(() -> {
            h.typeName("nirgends", false);
            h.approveButton().doClick();
            return null;
        });
        check("ein getippter Ordner, den es nicht gibt: Meldung", ui(h::statusText).equals("Ordner nicht gefunden: nirgends")
                && !ui(h::isApproved));
        zu(h);
    }

    private static void testRemember() throws Exception {
        section("Merken");
        File archiv = new File(doku, "Archiv");
        FFileChooser a = zeigen(FFileChooser.open(null).directory(archiv).remember("laeufe"));
        ui(() -> {
            a.activateName("lauf_007.log");
            return null;
        });
        FFileChooser b = zeigen(FFileChooser.open(null).remember("laeufe"));
        check("derselbe Zweck beginnt im Ordner vom letzten Mal", archiv.equals(ui(b::getCurrentDirectory)));
        zu(b);
        FFileChooser c = zeigen(FFileChooser.open(null).remember("probe"));
        check("ein anderer Zweck in seinem eigenen", doku.equals(ui(c::getCurrentDirectory)));
        zu(c);
        FFileChooser d = zeigen(FFileChooser.open(null).remember("neu-und-leer"));
        check("ein Zweck ohne Erinnerung: der zuletzt überhaupt benutzte Ordner", archiv.equals(ui(d::getCurrentDirectory)));
        warte(() -> d.places().items().stream().anyMatch(i -> i.kind() == FFileGlyphs.Place.RECENT), 5000);
        List<String> zuletzt = ui(() -> d.places().items().stream().filter(i -> i.kind() == FFileGlyphs.Place.RECENT).map(
                FFilePlaces.Item::label).toList());
        check("links unter „Zuletzt“ stehen die benutzten Ordner, der neueste oben", !zuletzt.isEmpty() && zuletzt.get(0)
                .equals("Archiv") && zuletzt.contains("Documents"));
        zu(d);
        FFileChooser e = zeigen(FFileChooser.open(null).remember("laeufe").directory(new File(heim, "Desktop")));
        check("ein gesetzter Ordner geht dem gemerkten vor", new File(heim, "Desktop").equals(ui(e::getCurrentDirectory)));
        zu(e);
        merker.put("ffilechooser.dir.fort", new File(doku, "gab es einmal").getAbsolutePath());
        merker.put("ffilechooser.dir", null);
        FFileChooser g = zeigen(FFileChooser.open(null).remember("fort"));
        // unter Windows nennt die Shell den Ordner „Dokumente“, user.home ändert daran nichts
        File dokumente = FFileChooser.dokumente();
        check("gibt es den gemerkten Ordner nicht mehr: Dokumente", dokumente.isDirectory() && dokumente.equals(ui(
                g::getCurrentDirectory)) && (File.separatorChar != '/' || dokumente.equals(doku)));
        zu(g);
        FFileChooser h = zeigen(FFileChooser.save(null).file(new File(doku, "matrix.md")));
        check("file(…): Ordner und Name, die Datei ist gewählt", doku.equals(ui(h::getCurrentDirectory)) && ui(
                h::getFileName).equals("matrix.md") && ui(() -> h.table().getSelectedRowCount()) == 1);
        zu(h);
    }

    private static void testTypeAheadAndNewFolder() throws Exception {
        section("Tippen in der Liste, neuer Ordner");
        FFileChooser f = zeigen(FFileChooser.open(null).directory(doku));
        ui(() -> {
            f.typeAheadForTest("pro");
            return null;
        });
        check("„pro“ springt zum ersten Namen, der so beginnt (Ordner zuerst)", ui(f::statusText) != null && ui(() -> f
                .table().getSelectedRow()) == ui(() -> f.shownNames().indexOf("Projekte")));
        Thread.sleep(1000);
        ui(() -> {
            f.typeAheadForTest("m");
            return null;
        });
        check("nach einer Pause beginnt das Tippen neu: „m“ wählt matrix.md", ui(f::getFileName).equals("matrix.md"));
        boolean[] neu = new boolean[2];
        ui(() -> {
            neu[0] = f.newFolder("Neu angelegt");
            return null;
        });
        fertig(f);
        check("neuer Ordner: angelegt, in der Liste und gewählt", neu[0] && new File(doku, "Neu angelegt").isDirectory() && ui(
                f::shownNames).contains("Neu angelegt") && ui(() -> f.table().getSelectedRow()) == ui(() -> f.shownNames()
                        .indexOf("Neu angelegt")));
        ui(() -> {
            neu[1] = f.newFolder("Neu angelegt");
            return null;
        });
        check("denselben noch einmal: Meldung", !neu[1] && ui(f::statusText).startsWith("Ordner „Neu angelegt“ ließ sich"
                + " nicht anlegen"));
        new File(doku, "Neu angelegt").delete();
        zu(f);
    }

    private static void testPreviewPane() throws Exception {
        section("Vorschau");
        FFilePreviewProvider eigen = (x, w, h) -> x.getName().endsWith(".wav") ? FFilePreview.ofDetails("Ton, 2 Kanäle")
                : null;
        FFileChooser.addPreviewProvider(eigen);
        FFileChooser f = zeigen(FFileChooser.open(null).multiple().directory(doku).preview(true));
        check("eingeschaltet und gemerkt", ui(f::isPreviewVisible) && "true".equals(merker.get("ffilechooser.preview")) && ui(
                () -> f.tool(FFileGlyphs.Tool.PREVIEW).isSelected()));
        ui(() -> {
            f.selectNames("leuchtturm.png");
            return null;
        });
        warte(() -> !f.preview().isBusy() && f.preview().shown() != null && f.preview().shown().getImage() != null, 6000);
        FFilePreview p = ui(() -> f.preview().shown());
        check("ein Bild: verkleinert, darunter Art, Größe, Zeit und Maße", p.getImage() != null && p.getDetails().get(0)
                .equals("PNG-Bild") && p.getDetails().get(p.getDetails().size() - 1).equals("320 × 200 Pixel") && ui(() -> f
                        .preview().title()).equals("leuchtturm.png"));
        ui(() -> {
            f.selectNames("bericht.md");
            return null;
        });
        warte(() -> !f.preview().isBusy() && f.preview().shown().getText() != null, 6000);
        check("eine Textdatei: ihr Anfang", ui(() -> f.preview().shown().getText()).startsWith("# Stand des Archivs"));
        ui(() -> {
            f.selectNames("ton.wav");
            return null;
        });
        warte(() -> !f.preview().isBusy() && f.preview().shown().getDetails().contains("Ton, 2 Kanäle"), 6000);
        check("der eigene Anbieter liefert seine Zeile", ui(() -> f.preview().shown().getDetails()).contains(
                "Ton, 2 Kanäle"));
        ui(() -> {
            f.selectNames("Archiv");
            return null;
        });
        warte(() -> !f.preview().isBusy() && f.preview().shown().getDetails().contains("40 Einträge"), 6000);
        check("ein Ordner: wie viele Einträge", ui(() -> f.preview().shown().getDetails()).contains("40 Einträge"));
        ui(() -> {
            f.selectNames("film.avi", "ton.wav", "Archiv");
            return null;
        });
        check("mehrere: Zahl und Summe", ui(() -> f.preview().title()).equals("3 Einträge") && ui(() -> f.preview().shown()
                .getDetails()).equals(List.of("2 Dateien, 1 Ordner", "zusammen 234,4 KB")));
        ui(() -> {
            f.tool(FFileGlyphs.Tool.PREVIEW).doClick();
            return null;
        });
        check("ausgeschaltet und gemerkt", !ui(f::isPreviewVisible) && "false".equals(merker.get("ffilechooser.preview")));
        FFileChooser.removePreviewProvider(eigen);
        zu(f);
    }

    private static void testSizeAndStyler() throws Exception {
        section("Größe und Styler");
        merker.put("ffilechooser.size", "1010,650");
        FFileChooser f = zeigen(FFileChooser.open(null).directory(doku));
        check("der nächste Dialog hat die gemerkte Größe", ui(f::getSize).equals(new Dimension(1010, 650)));
        ui(() -> {
            f.resizeTo(300, 200);
            return null;
        });
        check("kleiner als das Minimum geht nicht", ui(f::getSize).equals(ui(f::getMinimumSize)) && ui(f::isResizable));
        zu(f);
        check("beim Schließen gemerkt", "660,430".equals(merker.get("ffilechooser.size")));
        merker.put("ffilechooser.size", "kaputt");
        FFileChooser g = zeigen(FFileChooser.open(null).directory(doku).styler(FFileChooserStyler.comfortable()));
        check("ein unlesbarer Wert: die Vorgabe; Styler „comfortable“: hohe Zeilen, breite Orte", ui(g::getSize).equals(
                new Dimension(980, 620)) && ui(g::getListDensity) == FTableDensity.NORMAL && ui(g::getPlacesWidth) == 200
                && ui(g::getPreviewWidth) == 280);
        zu(g);
        FFileChooserStyler s = new FFileChooserStyler() {
            @Override
            public void apply(FFileChooser fc) {
                super.apply(fc);
                fc.setApproveText("Nehmen");
            }
        };
        s.placesWidth = 0;
        s.paneColor = new java.awt.Color(0x102030);
        FFileChooser.setDefaultStyler(s);
        FFileChooser h = zeigen(FFileChooser.open(null).directory(doku));
        check("der Standard-Styler gilt für jeden neuen Dialog und lässt sich erweitern", ui(h::getPlacesWidth) == 0 && ui(
                h::getComponentPaneColor).equals(new java.awt.Color(0x102030)) && ui(() -> h.approveButton().getText())
                        .equals("Nehmen"));
        zu(h);
        FFileChooser.setDefaultStyler(null);
        merker.put("ffilechooser.size", null);
    }

    private static void testPaint() throws Exception {
        section("Malen");
        FFileChooser f = zeigen(FFileChooser.open(null).multiple().directory(doku).preview(true));
        ui(() -> {
            f.selectNames("leuchtturm.png");
            return null;
        });
        warte(() -> !f.preview().isBusy(), 6000);
        List<String> fehler = new ArrayList<>();
        for (FThemePreset p : FThemePreset.values()) {
            for (Dimension d : Arrays.asList(new Dimension(660, 430), new Dimension(1200, 760))) {
                ui(() -> {
                    FTheme.getInstance().applyPreset(p);
                    f.resizeTo(d.width, d.height);
                    return null;
                });
                Thread.sleep(120);
                try {
                    int deckend = ui(() -> {
                        BufferedImage b = new BufferedImage(f.getWidth(), f.getHeight(), BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g = b.createGraphics();
                        f.paint(g);
                        g.dispose();
                        return deckend(b);
                    });
                    if (deckend < d.width * d.height / 2) {
                        fehler.add(p + " " + d.width + ": fast leer");
                    }
                } catch (Exception e) {
                    fehler.add(p + " " + d.width + ": " + e);
                }
            }
        }
        check("der ganze Dialog malt in allen Themen, klein und groß", fehler.isEmpty());
        if (!fehler.isEmpty()) {
            System.out.println("        " + fehler);
        }
        ui(() -> {
            FTheme.getInstance().applyPreset(FThemePreset.LABORATORY_DARK);
            return null;
        });
        zu(f);
    }

    // ================================================================ Hilfen

    private static <T> T ui(Callable<T> c) throws Exception {
        Object[] aus = new Object[1];
        Exception[] f = new Exception[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                aus[0] = c.call();
            } catch (Exception e) {
                f[0] = e;
            }
        });
        if (f[0] != null) {
            throw f[0];
        }
        @SuppressWarnings("unchecked")
        T t = (T) aus[0];
        return t;
    }

    private static void warte(BooleanSupplier b, long ms) throws Exception {
        long ende = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < ende) {
            boolean[] w = new boolean[1];
            SwingUtilities.invokeAndWait(() -> {
                try {
                    w[0] = b.getAsBoolean();
                } catch (RuntimeException e) {
                    w[0] = false;
                }
            });
            if (w[0]) {
                return;
            }
            Thread.sleep(20);
        }
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
    }
}
