package com.dan.ffilechooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.filechooser.FileSystemView;

/**
 * Liest einen Ordner für die Liste: je Eintrag ein Zugriff auf das Dateisystem (Name, Art, Größe, Zeit,
 * versteckt). Läuft im Hintergrund – ein Netzlaufwerk oder ein Ordner mit zehntausend Dateien hält das Fenster
 * nicht an. Dazu die Namen der Dateiarten und die Größe in Worten.
 */
final class FFileListing {

    private FFileListing() {
    }

    /** Endung → Art in Worten und Symbol. Was hier fehlt, heißt „XYZ-Datei“. */
    private static final Map<String, Object[]> ARTEN = Map.ofEntries(
            art("png", "PNG-Bild", FFileKind.IMAGE), art("jpg", "JPEG-Bild", FFileKind.IMAGE),
            art("jpeg", "JPEG-Bild", FFileKind.IMAGE), art("gif", "GIF-Bild", FFileKind.IMAGE),
            art("bmp", "BMP-Bild", FFileKind.IMAGE), art("tif", "TIFF-Bild", FFileKind.IMAGE),
            art("tiff", "TIFF-Bild", FFileKind.IMAGE), art("webp", "WebP-Bild", FFileKind.IMAGE),
            art("svg", "SVG-Grafik", FFileKind.IMAGE), art("ico", "Symbol", FFileKind.IMAGE),
            art("tga", "TGA-Bild", FFileKind.IMAGE), art("ppm", "Netpbm-Bild", FFileKind.IMAGE),
            art("pgm", "Netpbm-Bild", FFileKind.IMAGE), art("pbm", "Netpbm-Bild", FFileKind.IMAGE),
            art("wav", "WAVE-Ton", FFileKind.AUDIO), art("mp3", "MP3-Ton", FFileKind.AUDIO),
            art("flac", "FLAC-Ton", FFileKind.AUDIO), art("ogg", "Ogg-Ton", FFileKind.AUDIO),
            art("aif", "AIFF-Ton", FFileKind.AUDIO), art("aiff", "AIFF-Ton", FFileKind.AUDIO),
            art("au", "AU-Ton", FFileKind.AUDIO), art("m4a", "MPEG-4-Ton", FFileKind.AUDIO),
            art("avi", "AVI-Film", FFileKind.VIDEO), art("mp4", "MPEG-4-Film", FFileKind.VIDEO),
            art("mov", "QuickTime-Film", FFileKind.VIDEO), art("mkv", "Matroska-Film", FFileKind.VIDEO),
            art("mpg", "MPEG-Film", FFileKind.VIDEO), art("webm", "WebM-Film", FFileKind.VIDEO),
            art("txt", "Text", FFileKind.TEXT), art("md", "Markdown", FFileKind.TEXT),
            art("log", "Protokoll", FFileKind.TEXT), art("lst", "Protokoll", FFileKind.TEXT),
            art("csv", "CSV-Tabelle", FFileKind.DATA), art("json", "JSON", FFileKind.DATA),
            art("xml", "XML", FFileKind.DATA), art("gpx", "GPX-Spur", FFileKind.DATA),
            art("yml", "YAML", FFileKind.DATA), art("yaml", "YAML", FFileKind.DATA),
            art("properties", "Einstellungen", FFileKind.DATA), art("ini", "Einstellungen", FFileKind.DATA),
            art("dmp", "Datenbank-Export", FFileKind.DATA), art("dbf", "Datenbankdatei", FFileKind.DATA),
            art("sql", "SQL-Skript", FFileKind.CODE), art("pls", "PL/SQL", FFileKind.CODE),
            art("pks", "PL/SQL-Kopf", FFileKind.CODE), art("pkb", "PL/SQL-Rumpf", FFileKind.CODE),
            art("java", "Java-Quelltext", FFileKind.CODE), art("class", "Java-Klasse", FFileKind.CODE),
            art("py", "Python-Skript", FFileKind.CODE), art("js", "JavaScript", FFileKind.CODE),
            art("html", "HTML-Seite", FFileKind.CODE), art("htm", "HTML-Seite", FFileKind.CODE),
            art("css", "Stylesheet", FFileKind.CODE), art("bat", "Stapeldatei", FFileKind.CODE),
            art("cmd", "Stapeldatei", FFileKind.CODE), art("ps1", "PowerShell-Skript", FFileKind.CODE),
            art("sh", "Shell-Skript", FFileKind.CODE), art("exe", "Programm", FFileKind.OTHER),
            art("pdf", "PDF-Dokument", FFileKind.DOCUMENT), art("doc", "Word-Dokument", FFileKind.DOCUMENT),
            art("docx", "Word-Dokument", FFileKind.DOCUMENT), art("xls", "Excel-Tabelle", FFileKind.DOCUMENT),
            art("xlsx", "Excel-Tabelle", FFileKind.DOCUMENT), art("ppt", "Präsentation", FFileKind.DOCUMENT),
            art("pptx", "Präsentation", FFileKind.DOCUMENT), art("odt", "Textdokument", FFileKind.DOCUMENT),
            art("rtf", "RTF-Dokument", FFileKind.DOCUMENT),
            art("zip", "ZIP-Archiv", FFileKind.ARCHIVE), art("jar", "Java-Archiv", FFileKind.ARCHIVE),
            art("gz", "GZIP-Archiv", FFileKind.ARCHIVE), art("tgz", "TAR-Archiv", FFileKind.ARCHIVE),
            art("tar", "TAR-Archiv", FFileKind.ARCHIVE), art("7z", "7-Zip-Archiv", FFileKind.ARCHIVE),
            art("rar", "RAR-Archiv", FFileKind.ARCHIVE));

    private static Map.Entry<String, Object[]> art(String endung, String name, FFileKind kind) {
        return Map.entry(endung, new Object[] {name, kind});
    }

    /** Die Endung in Kleinbuchstaben ohne Punkt; leer, wenn es keine gibt („.gitignore“ hat keine). */
    static String extension(String name) {
        int p = name.lastIndexOf('.');
        return p <= 0 || p == name.length() - 1 ? "" : name.substring(p + 1).toLowerCase(Locale.ROOT);
    }

    static String typeOf(String name) {
        String e = extension(name);
        Object[] a = ARTEN.get(e);
        return a != null ? (String) a[0] : e.isEmpty() ? "Datei" : e.toUpperCase(Locale.ROOT) + "-Datei";
    }

    static FFileKind kindOf(String name) {
        Object[] a = ARTEN.get(extension(name));
        return a != null ? (FFileKind) a[1] : FFileKind.OTHER;
    }

    /**
     * Liest den Ordner. Was sich nicht lesen lässt, fehlt in der Liste; lässt sich der Ordner selbst nicht
     * lesen, fliegt die Ausnahme.
     */
    static List<FFileEntry> read(File dir) throws IOException {
        List<FFileEntry> l = new ArrayList<>();
        Path ordner = dir.toPath();
        boolean dos = Files.getFileStore(ordner).supportsFileAttributeView("dos");
        try (DirectoryStream<Path> s = Files.newDirectoryStream(ordner)) {
            for (Path p : s) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                try {
                    String name = p.getFileName().toString();
                    BasicFileAttributes a;
                    boolean versteckt;
                    // unter Unix versteckt der Punkt am Anfang – auch dort, wo das Dateisystem DOS-Attribute kennt
                    boolean punkt = File.separatorChar == '/' && name.startsWith(".");
                    if (dos) {
                        DosFileAttributes d = Files.readAttributes(p, DosFileAttributes.class);
                        a = d;
                        versteckt = d.isHidden() || d.isSystem() || punkt;
                    } else {
                        a = Files.readAttributes(p, BasicFileAttributes.class);
                        versteckt = punkt;
                    }
                    boolean ordnerArt = a.isDirectory();
                    l.add(new FFileEntry(p.toFile(), name, ordnerArt, false, ordnerArt ? -1 : a.size(), a
                            .lastModifiedTime().toMillis(), versteckt, ordnerArt ? "Ordner" : typeOf(name), ordnerArt
                                    ? FFileKind.FOLDER : kindOf(name)));
                } catch (IOException | RuntimeException nichtLesbar) {
                    // ein gesperrter oder gerade verschwundener Eintrag: ohne ihn weiter
                }
            }
        }
        return l;
    }

    /** Die Laufwerke, mit dem Namen, den das System nennt („Daten (D:)“), und ihrer Größe. */
    /**
     * Der Name eines Laufwerks für schmale Stellen wie die Orte: der Buchstabe zuerst – „C: Lokaler Datenträger“ statt
     * „Lokaler Datenträger (C:)“. Wird der Name gekürzt, fällt so der Rest weg und nicht der Buchstabe.
     */
    static String driveLabel(String name, File root) {
        String p = root.getPath();
        if (p.length() < 2 || p.charAt(1) != ':' || !Character.isLetter(p.charAt(0))) {
            return name;
        }
        String buchstabe = p.substring(0, 2);
        String rest = name == null ? "" : name.replace("(" + buchstabe + ")", "").trim();
        return rest.isEmpty() || rest.equalsIgnoreCase(buchstabe) || rest.equalsIgnoreCase(p) ? buchstabe : buchstabe + " "
                + rest;
    }

    static List<FFileEntry> roots() {
        List<FFileEntry> l = new ArrayList<>();
        File[] w = File.listRoots();
        if (w == null) {
            return l;
        }
        FileSystemView sicht = FileSystemView.getFileSystemView();
        for (File f : w) {
            String name = f.getPath();
            try {
                String n = sicht.getSystemDisplayName(f);
                if (n != null && !n.isBlank()) {
                    name = n;
                }
            } catch (RuntimeException ohneNamen) {
                // ein leeres Kartenfach: der Pfad genügt
            }
            l.add(new FFileEntry(f, name, true, true, f.getTotalSpace(), 0, false, "Laufwerk", FFileKind.DRIVE));
        }
        return l;
    }

    /** Bytes lesbar: „512 B“, „1,4 KB“, „12,0 MB“. */
    static String size(long bytes) {
        if (bytes < 0) {
            return "";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.GERMANY, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return String.format(Locale.GERMANY, "%.1f MB", mb);
        }
        return String.format(Locale.GERMANY, "%.1f GB", mb / 1024.0);
    }
}
