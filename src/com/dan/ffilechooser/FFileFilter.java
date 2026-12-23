package com.dan.ffilechooser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Unveränderlicher Dateifilter für {@link FFileChooser}: nach Endungen oder nach einem Muster mit
 * {@code *} und {@code ?}. Ordner werden von {@link #accept(File)} immer akzeptiert (für die Navigation).
 */
public final class FFileFilter {

    /** Vordefinierter Filter, der jede Datei akzeptiert. */
    public static final FFileFilter ALL_FILES = new FFileFilter("Alle Dateien");

    private final String description;
    private final List<String> extensions;
    /** Muster über den ganzen Namen oder {@code null} (dann zählen die Endungen). */
    private final Pattern pattern;
    private final String glob;

    public FFileFilter(String description, String... extensions) {
        this.description = description;
        List<String> ext = new ArrayList<>();
        for (String e : extensions) {
            String x = e.toLowerCase(Locale.ROOT);
            ext.add(x.startsWith(".") ? x.substring(1) : x);
        }
        this.extensions = ext;
        this.pattern = null;
        this.glob = null;
    }

    private FFileFilter(String glob, Pattern pattern) {
        this.description = glob;
        this.extensions = new ArrayList<>();
        this.pattern = pattern;
        this.glob = glob;
    }

    /** Wie der Konstruktor, liest sich in einer Kette besser. */
    public static FFileFilter of(String description, String... extensions) {
        return new FFileFilter(description, extensions);
    }

    /**
     * Filter aus einem Muster, wie man es in das Namensfeld tippt: {@code *.sql}, {@code bericht*},
     * {@code bild_??.png}. Groß- und Kleinschreibung zählen nicht.
     */
    public static FFileFilter pattern(String glob) {
        StringBuilder re = new StringBuilder();
        for (char c : glob.toCharArray()) {
            switch (c) {
                case '*' -> re.append(".*");
                case '?' -> re.append('.');
                default -> re.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return new FFileFilter(glob, Pattern.compile(re.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
    }

    /** Enthält der Text ein Muster ({@code *} oder {@code ?})? */
    public static boolean isPattern(String text) {
        return text != null && (text.indexOf('*') >= 0 || text.indexOf('?') >= 0);
    }

    /** true, wenn die Datei zu diesem Filter passt (Ordner immer true). */
    public boolean accept(File f) {
        if (f == null) {
            return false;
        }
        return f.isDirectory() || acceptName(f.getName());
    }

    /** true, wenn ein Dateiname zu diesem Filter passt – ohne die Datei anzufassen. */
    public boolean acceptName(String fileName) {
        if (fileName == null) {
            return false;
        }
        if (pattern != null) {
            return pattern.matcher(fileName).matches();
        }
        if (extensions.isEmpty()) {
            return true;
        }
        String name = fileName.toLowerCase(Locale.ROOT);
        for (String ext : extensions) {
            if (name.endsWith("." + ext)) {
                return true;
            }
        }
        return false;
    }

    public List<String> getExtensions() {
        return new ArrayList<>(extensions);
    }

    /** Die erste Endung (die beim Speichern angehängt wird) oder {@code null}. */
    public String getDefaultExtension() {
        return extensions.isEmpty() ? null : extensions.get(0);
    }

    /** Aus einem getippten Muster entstanden? */
    public boolean isPatternFilter() {
        return pattern != null;
    }

    /** Die Beschreibung ohne die Liste der Endungen. */
    public String getName() {
        return description;
    }

    /** Anzeigetext für die Filter-ComboBox, z. B. "Bilder (*.png, *.jpg)". */
    public String getDescription() {
        if (pattern != null) {
            return "Muster " + glob;
        }
        if (extensions.isEmpty()) {
            return description;
        }
        // nennt die Beschreibung die Endungen schon selbst („Markdown (*.md)“), nicht noch einmal
        if (description.contains("*.")) {
            return description;
        }
        StringBuilder sb = new StringBuilder(description).append(" (");
        for (int i = 0; i < extensions.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("*.").append(extensions.get(i));
        }
        return sb.append(")").toString();
    }

    @Override
    public String toString() {
        return getDescription();
    }

    /** Bequemer Bild-Filter (PNG/JPG/JPEG/GIF/BMP). */
    public static FFileFilter images() {
        return new FFileFilter("Bilder", "png", "jpg", "jpeg", "gif", "bmp");
    }
}
