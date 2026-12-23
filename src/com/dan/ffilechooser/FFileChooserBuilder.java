package com.dan.ffilechooser;

import java.awt.Component;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Die Kette, mit der ein {@link FFileChooser} beschrieben und gezeigt wird. Sie beginnt bei
 * {@link FFileChooser#open(Component)}, {@link FFileChooser#save(Component)} oder
 * {@link FFileChooser#directory(Component)} und endet mit {@link #show()} oder {@link #showAll()}:
 *
 * <pre>
 *   File f = FFileChooser.save(parent)
 *           .title("Bericht speichern")
 *           .fileName("bericht.md")
 *           .filter("Markdown", "md")
 *           .remember("bericht")
 *           .show();
 * </pre>
 */
public final class FFileChooserBuilder {

    private final Component parent;
    private final FFileChooserMode mode;
    private String title;
    private File directory;
    private String fileName;
    private File file;
    private final List<FFileFilter> filters = new ArrayList<>();
    private String remember;
    private boolean multiple;
    private Boolean preview;
    private Boolean hidden;
    private String approveText;
    private Boolean autoExtension;
    private Boolean confirmOverwrite;
    private FFileChooserStyler styler;
    private final List<Object[]> places = new ArrayList<>();

    FFileChooserBuilder(Component parent, FFileChooserMode mode) {
        this.parent = parent;
        this.mode = mode;
    }

    /** Der Titel des Dialogs; ohne ihn „Datei öffnen“, „Speichern unter“ oder „Ordner auswählen“. */
    public FFileChooserBuilder title(String title) {
        this.title = title;
        return this;
    }

    /** Der Ordner, in dem der Dialog beginnt – geht dem gemerkten Ordner vor. */
    public FFileChooserBuilder directory(File dir) {
        this.directory = dir;
        return this;
    }

    /** Der vorgeschlagene Name (beim Speichern). */
    public FFileChooserBuilder fileName(String name) {
        this.fileName = name;
        return this;
    }

    /** Ordner und Name in einem; eine vorhandene Datei ist in der Liste gewählt. */
    public FFileChooserBuilder file(File file) {
        this.file = file;
        return this;
    }

    /** Ein Filter nach Endungen. Der erste ist gewählt; „Alle Dateien“ steht immer dabei. */
    public FFileChooserBuilder filter(String description, String... extensions) {
        return filter(new FFileFilter(description, extensions));
    }

    public FFileChooserBuilder filter(FFileFilter filter) {
        if (filter != null) {
            filters.add(filter);
        }
        return this;
    }

    /** Der Zweck, unter dem sich der Dialog den letzten Ordner merkt, etwa {@code "protokoll"}. */
    public FFileChooserBuilder remember(String key) {
        this.remember = key;
        return this;
    }

    /** Mehrere Dateien auf einmal wählen (beim Öffnen); das Ergebnis liefert {@link #showAll()}. */
    public FFileChooserBuilder multiple() {
        this.multiple = true;
        return this;
    }

    /** Die Vorschau ein- oder ausblenden; ohne Angabe so, wie sie zuletzt stand. */
    public FFileChooserBuilder preview(boolean visible) {
        this.preview = visible;
        return this;
    }

    /** Versteckte Dateien zeigen; ohne Angabe so, wie zuletzt geschaltet. */
    public FFileChooserBuilder hidden(boolean show) {
        this.hidden = show;
        return this;
    }

    /** Ein eigener Ort in der linken Leiste. */
    public FFileChooserBuilder place(String label, File dir) {
        places.add(new Object[] {label, dir});
        return this;
    }

    /** Der Text des Knopfs, mit dem gewählt wird. */
    public FFileChooserBuilder approveText(String text) {
        this.approveText = text;
        return this;
    }

    /** Beim Speichern die Endung des Filters anhängen, wenn der Name keine hat (Vorgabe: ja). */
    public FFileChooserBuilder autoExtension(boolean auto) {
        this.autoExtension = auto;
        return this;
    }

    /** Beim Speichern vor dem Ersetzen fragen (Vorgabe: ja). */
    public FFileChooserBuilder confirmOverwrite(boolean confirm) {
        this.confirmOverwrite = confirm;
        return this;
    }

    /** Ein eigenes Aussehen nur für diesen Dialog. */
    public FFileChooserBuilder styler(FFileChooserStyler styler) {
        this.styler = styler;
        return this;
    }

    /** Baut den Dialog, ohne ihn zu zeigen – für weitere Einstellungen; gezeigt wird mit {@code showDialog()}. */
    public FFileChooser build() {
        FFileChooser fc = new FFileChooser(FFileChooser.toWindow(parent));
        for (FFileFilter f : filters) {
            fc.addFilter(f);
        }
        if (!filters.isEmpty()) {
            fc.setFilter(filters.get(0));
        }
        fc.setMultiSelection(multiple);
        fc.setMode(mode);
        if (title != null) {
            fc.setTitle(title);
        }
        if (approveText != null) {
            fc.setApproveText(approveText);
        }
        fc.setRememberKey(remember);
        if (directory != null) {
            fc.setCurrentDirectory(directory);
        }
        if (file != null) {
            fc.setSelectedFile(file);
        }
        if (fileName != null) {
            fc.setFileName(fileName);
        }
        if (preview != null) {
            fc.setPreviewVisible(preview);
        }
        if (hidden != null) {
            fc.setShowHidden(hidden);
        }
        if (autoExtension != null) {
            fc.setAutoExtension(autoExtension);
        }
        if (confirmOverwrite != null) {
            fc.setConfirmOverwrite(confirmOverwrite);
        }
        for (Object[] p : places) {
            fc.addPlace((String) p[0], (File) p[1]);
        }
        if (styler != null) {
            styler.apply(fc);
        }
        return fc;
    }

    /** Zeigt den Dialog; die gewählte Datei oder der gewählte Ordner, {@code null} bei Abbruch. */
    public File show() {
        return build().showDialog();
    }

    /** Zeigt den Dialog; alles Gewählte, leer bei Abbruch. */
    public List<File> showAll() {
        return build().showDialogMulti();
    }
}
