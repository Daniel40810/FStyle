package com.dan.ffilechooser;

import com.dan.fDialog.FDialog;
import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.ficons.FIconType;
import com.dan.foptionpane.FOptionPane;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.ftable.FScrollPane;
import com.dan.ftable.FTable;
import com.dan.ftable.FTableCellRenderer;
import com.dan.ftable.FTableDensity;
import com.dan.ftextfield.FTextfield;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileSystemView;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

/**
 * F-Style-Dateidialog ({@code com.dan.ffilechooser}): Öffnen, Speichern, Ordner wählen – im Glas-Look der
 * Bibliothek statt im hellen Dialog des Systems.
 *
 * <p>Links die <b>Orte</b> (Benutzerordner, Desktop, Dokumente, Downloads, Laufwerke, zuletzt benutzte Ordner),
 * in der Mitte die <b>Liste</b> mit Symbol je Dateiart, sortierbar nach Name, Art, Größe und Zeit, oben der
 * <b>Pfad</b> als Brotkrumen, der sich auch tippen lässt, rechts auf Wunsch eine <b>Vorschau</b>. Der Ordner
 * wird im Hintergrund gelesen. Der Dialog merkt sich je Zweck den letzten Ordner
 * ({@link #setRememberKey(String)}) und seine Größe.</p>
 *
 * <p>Am kürzesten über die Kette:</p>
 * <pre>
 *   File f = FFileChooser.save(parent)
 *           .title("Protokoll als SQL-Skript speichern")
 *           .fileName("protokoll.sql")
 *           .filter("SQL-Skript", "sql")
 *           .remember("protokoll")
 *           .show();                                  // null bei Abbruch
 *
 *   List&lt;File&gt; l = FFileChooser.open(parent).title("Dateien hinzufügen").multiple().showAll();
 *   File d = FFileChooser.directory(parent).title("Zielordner").show();
 * </pre>
 *
 * <p>Die Methoden der ersten Fassung ({@link #showOpenDialog(Component, String)},
 * {@link #showSaveDialog(Component, String, String)}, {@link #showDirectoryDialog(Component, String)}) gibt es
 * weiter.</p>
 *
 * <p>Tasten: Enter öffnet, Rücktaste und Alt+↑ eine Ebene hoch, Alt+← und Alt+→ zurück und vor, F5 neu lesen,
 * Strg+L Pfad eingeben, Strg+H Verstecktes zeigen; in der Liste springt Tippen zum Namen. Das Namensfeld versteht
 * auch Pfade, {@code ..} und Muster wie {@code *.sql}.</p>
 */
public final class FFileChooser extends FDialog {

    private static final long serialVersionUID = 1L;
    private static final String KEY = "ffilechooser.";
    private static final int RECENT_MAX = 8;
    private static final Dimension MINDESTENS = new Dimension(660, 430);
    private static final Dimension VORGABE = new Dimension(980, 620);

    private static volatile FFileChooserMemory memory = FFileChooserMemory.session();
    private static volatile FFileChooserStyler defaultStyler;
    private static final List<FFilePreviewProvider> PROVIDERS = new CopyOnWriteArrayList<>();
    private static final ExecutorService HINTERGRUND = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "FFileChooser");
        t.setDaemon(true);
        return t;
    });

    /** Ein Ort im Verlauf; {@code dir == null} ist die Übersicht der Laufwerke. */
    private record Ort(File dir) {
    }

    private FFileChooserMode mode = FFileChooserMode.OPEN_FILE;
    private File currentDirectory;
    private boolean located;
    private boolean approved;
    private transient List<File> selectedFiles = List.of();
    private boolean multiSelection;
    private boolean showHidden;
    private boolean autoExtension = true;
    private boolean confirmOverwrite = true;
    private String rememberKey;
    private String vorschlag = "";
    private File startDirectory;
    private File pendingSelect;
    private String approveText;
    private String fehlertext;

    private final List<FFileFilter> filters = new ArrayList<>();
    private FFileFilter activeFilter = FFileFilter.ALL_FILES;
    private final List<Ort> zurueck = new ArrayList<>();
    private final List<Ort> vor = new ArrayList<>();
    private final List<FFilePlaces.Item> eigeneOrte = new ArrayList<>();
    private transient List<FFileEntry> roh = List.of();
    private transient List<FFileEntry> laufwerke = List.of();
    private transient List<File> zuletzt = List.of();
    private transient Predicate<File> ueberschreiben;
    private boolean busy;
    private int lauf;
    private String ladefehler;
    private String tippen = "";
    private long getipptUm;
    private boolean feldVonAuswahl;

    private final Modell modell = new Modell();
    private TableRowSorter<Modell> sorter;
    private FTable table;
    private FScrollPane listenRahmen;
    private FFilePathBar pathBar;
    private FFilePlaces places;
    private FScrollPane ortRahmen;
    private FFilePreviewPane preview;
    private FTextfield fileNameField;
    private FComboBox filterCombo;
    private FButton approveButton;
    private FButton cancelButton;
    private JLabel status;
    private FFileToolButton backBtn;
    private FFileToolButton forwardBtn;
    private FFileToolButton upBtn;
    private FFileToolButton refreshBtn;
    private FFileToolButton newFolderBtn;
    private FFileToolButton hiddenBtn;
    private FFileToolButton previewBtn;
    private boolean comboStill;

    // ================================================================ Bibliotheksweite Einstellungen

    /** Hängt den Speicher ein, in dem sich alle Dateidialoge Ordner, Größe und Schalter merken. */
    public static void setMemory(FFileChooserMemory m) {
        memory = m == null ? FFileChooserMemory.session() : m;
    }

    public static FFileChooserMemory getMemory() {
        return memory;
    }

    /** Meldet eine eigene Vorschau an; sie wird vor der eingebauten gefragt. */
    public static void addPreviewProvider(FFilePreviewProvider p) {
        if (p != null && !PROVIDERS.contains(p)) {
            PROVIDERS.add(p);
        }
    }

    public static void removePreviewProvider(FFilePreviewProvider p) {
        PROVIDERS.remove(p);
    }

    /** Das Aussehen, das jeder neue Dateidialog bekommt; {@code null}: nach dem Thema. */
    public static void setDefaultStyler(FFileChooserStyler s) {
        defaultStyler = s;
    }

    public static FFileChooserStyler getDefaultStyler() {
        return defaultStyler;
    }

    // ================================================================ Die Kette

    /** Beginnt die Kette für einen Öffnen-Dialog. */
    public static FFileChooserBuilder open(Component parent) {
        return new FFileChooserBuilder(parent, FFileChooserMode.OPEN_FILE);
    }

    /** Beginnt die Kette für einen Speichern-Dialog. */
    public static FFileChooserBuilder save(Component parent) {
        return new FFileChooserBuilder(parent, FFileChooserMode.SAVE_FILE);
    }

    /** Beginnt die Kette für die Wahl eines Ordners. */
    public static FFileChooserBuilder directory(Component parent) {
        return new FFileChooserBuilder(parent, FFileChooserMode.SELECT_DIRECTORY);
    }

    // ================================================================ Konstruktion

    public FFileChooser() {
        this(null);
    }

    public FFileChooser(Window owner) {
        super(owner, "Datei öffnen", ModalityType.APPLICATION_MODAL);
        filters.add(FFileFilter.ALL_FILES);
        ueberschreiben = f -> FOptionPane.showConfirmDialog(this, "„" + f.getName() + "“ gibt es schon.\nErsetzen?",
                "Datei ersetzen", FOptionPane.YES_NO_OPTION) == FOptionPane.YES_OPTION;
        showHidden = "true".equals(memory.get(KEY + "hidden"));
        buildUi();
        setResizable(true);
        setMinimumSize(MINDESTENS);
        setPreferredDialogSize(gemerkteGroesse());
        setLogoType(FIconType.SEARCH);
        setComponentPaneColor(FTheme.getInstance().getBackground());
        FFileChooserStyler s = defaultStyler;
        if (s != null) {
            s.apply(this);
        }
        setLocationRelativeTo(owner);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                fokusSetzen();
            }
        });
        // Bewusst noch keine Navigation: Modus, Filter und Startordner stehen erst nach den Settern fest.
        // showDialog() liest den Ordner genau einmal.
    }

    private static Dimension gemerkteGroesse() {
        String s = memory.get(KEY + "size");
        if (s != null) {
            try {
                String[] t = s.split(",");
                Dimension schirm = Toolkit.getDefaultToolkit().getScreenSize();
                return new Dimension(Math.max(MINDESTENS.width, Math.min(schirm.width, Integer.parseInt(t[0].trim()))),
                        Math.max(MINDESTENS.height, Math.min(schirm.height, Integer.parseInt(t[1].trim()))));
            } catch (RuntimeException unlesbar) {
                // dann die Vorgabe
            }
        }
        return new Dimension(VORGABE);
    }

    // ================================================================ Öffentliche API

    public void setMode(FFileChooserMode mode) {
        this.mode = mode == null ? FFileChooserMode.OPEN_FILE : mode;
        switch (this.mode) {
            case SAVE_FILE -> {
                setTitle("Speichern unter");
                setLogoType(FIconType.SAVE);
                fileNameField.setLabelText("Dateiname");
            }
            case SELECT_DIRECTORY -> {
                setTitle("Ordner auswählen");
                setLogoType(FIconType.FOLDER);
                fileNameField.setLabelText("Ordner");
            }
            default -> {
                setTitle("Datei öffnen");
                setLogoType(FIconType.SEARCH);
                fileNameField.setLabelText("Dateiname");
            }
        }
        approveButton.setText(approveText != null ? approveText : vorgabeKnopf());
        filterCombo.setVisible(this.mode != FFileChooserMode.SELECT_DIRECTORY);
        auswahlart();
        if (located) {
            filtern();
        }
    }

    private String vorgabeKnopf() {
        return switch (mode) {
            case SAVE_FILE -> "Speichern";
            case SELECT_DIRECTORY -> "Auswählen";
            default -> "Öffnen";
        };
    }

    public FFileChooserMode getMode() {
        return mode;
    }

    /** Der Ordner, in dem der Dialog beginnt (geht dem gemerkten Ordner vor). */
    public void setCurrentDirectory(File dir) {
        if (dir == null) {
            return;
        }
        if (located) {
            if (dir.isDirectory()) {
                navigateTo(dir, true);
            }
        } else {
            startDirectory = dir;
        }
    }

    /** Der Ordner, in dem der Dialog steht; {@code null} in der Übersicht der Laufwerke. */
    public File getCurrentDirectory() {
        return located ? currentDirectory : startDirectory;
    }

    /**
     * Ordner und Name in einem: Der Dialog beginnt im Ordner der Datei, ihr Name steht im Feld; gibt es sie, ist
     * sie in der Liste gewählt. Eine Datei ohne Ordner ({@code new File("a.sql")}) setzt nur den Namen.
     */
    public void setSelectedFile(File file) {
        if (file == null) {
            return;
        }
        if (file.getParentFile() != null) {
            setCurrentDirectory(file.getParentFile());
        }
        setFileName(file.getName());
        pendingSelect = file.getParentFile() != null ? file : null;
    }

    public void addFilter(FFileFilter filter) {
        if (filter == null || filters.contains(filter)) {
            return;
        }
        filters.add(filter);
        comboStill = true;
        try {
            comboItem(filterCombo, filter);
        } finally {
            comboStill = false;
        }
    }

    /** Wählt den Filter (und nimmt ihn auf, wenn er noch fehlt). */
    public void setFilter(FFileFilter filter) {
        if (filter == null) {
            return;
        }
        addFilter(filter);
        activeFilter = filter;
        comboStill = true;
        try {
            filterCombo.setSelectedItem(filter);
        } finally {
            comboStill = false;
        }
        if (located) {
            filtern();
        }
    }

    public FFileFilter getFilter() {
        return activeFilter;
    }

    public void setFileName(String name) {
        vorschlag = name == null ? "" : name;
        fileNameField.setText(vorschlag);
        feldVonAuswahl = false;
    }

    public String getFileName() {
        return fileNameField.getText();
    }

    /** Mehrere Dateien auf einmal (nur beim Öffnen); das Ergebnis liefert {@link #getSelectedFiles()}. */
    public void setMultiSelection(boolean multi) {
        multiSelection = multi;
        auswahlart();
    }

    public boolean isMultiSelection() {
        return multiSelection;
    }

    private void auswahlart() {
        table.setSelectionMode(multiSelection && mode == FFileChooserMode.OPEN_FILE
                ? ListSelectionModel.MULTIPLE_INTERVAL_SELECTION : ListSelectionModel.SINGLE_SELECTION);
    }

    /**
     * Der Zweck dieses Dialogs, etwa {@code "protokoll"}: Unter ihm merkt sich der Dialog den letzten Ordner und
     * beginnt beim nächsten Mal dort. Ohne Zweck gilt der zuletzt überhaupt benutzte Ordner.
     */
    public void setRememberKey(String key) {
        rememberKey = key == null || key.isBlank() ? null : key.trim();
    }

    public String getRememberKey() {
        return rememberKey;
    }

    /** Versteckte Dateien und Systemdateien zeigen (auch Strg+H). */
    public void setShowHidden(boolean show) {
        showHidden = show;
        hiddenBtn.setSelected(show);
        memory.put(KEY + "hidden", Boolean.toString(show));
        if (located) {
            filtern();
        }
    }

    public boolean isShowHidden() {
        return showHidden;
    }

    /** Die Vorschau rechts ein- oder ausblenden. */
    public void setPreviewVisible(boolean visible) {
        preview.setVisible(visible);
        previewBtn.setSelected(visible);
        memory.put(KEY + "preview", Boolean.toString(visible));
        if (visible) {
            preview.show(gewaehlt());
        }
        preview.getParent().revalidate();
    }

    public boolean isPreviewVisible() {
        return preview.isVisible();
    }

    /** Ein eigener Ort in der linken Leiste, etwa der Exportordner der Anwendung. */
    public void addPlace(String label, File dir) {
        if (label != null && dir != null) {
            eigeneOrte.add(FFilePlaces.Item.place(label, dir, FFileGlyphs.Place.FOLDER));
            if (located) {
                orteSetzen();
            }
        }
    }

    /** Beim Speichern die Endung des gewählten Filters anhängen, wenn der Name keine hat (Vorgabe: ja). */
    public void setAutoExtension(boolean auto) {
        autoExtension = auto;
    }

    public boolean isAutoExtension() {
        return autoExtension;
    }

    /** Beim Speichern fragen, bevor eine vorhandene Datei gewählt wird (Vorgabe: ja). */
    public void setConfirmOverwrite(boolean confirm) {
        confirmOverwrite = confirm;
    }

    public boolean isConfirmOverwrite() {
        return confirmOverwrite;
    }

    /** Der Text des Knopfs, mit dem gewählt wird; {@code null}: „Öffnen“, „Speichern“, „Auswählen“. */
    public void setApproveText(String text) {
        approveText = text;
        approveButton.setText(text != null ? text : vorgabeKnopf());
    }

    /** Wie hoch die Zeilen der Liste sind (Vorgabe: {@link FTableDensity#COMPACT}). */
    public void setListDensity(FTableDensity d) {
        if (d != null) {
            table.setDensity(d);
        }
    }

    public FTableDensity getListDensity() {
        return table.getDensity();
    }

    /** Breite der Orte-Leiste in Pixeln; 0 blendet sie aus. */
    public void setPlacesWidth(int w) {
        ortRahmen.setVisible(w > 0);
        ortRahmen.setPreferredSize(new Dimension(Math.max(0, w), 10));
        ortRahmen.getParent().revalidate();
    }

    public int getPlacesWidth() {
        return ortRahmen.isVisible() ? ortRahmen.getPreferredSize().width : 0;
    }

    /** Breite der Vorschau in Pixeln. */
    public void setPreviewWidth(int w) {
        preview.setPreferredSize(new Dimension(Math.max(160, w), 10));
        preview.getParent().revalidate();
    }

    public int getPreviewWidth() {
        return preview.getPreferredSize().width;
    }

    /** Wurde gewählt (und nicht abgebrochen)? */
    public boolean isApproved() {
        return approved;
    }

    /** Die gewählte Datei oder der gewählte Ordner; bei Mehrfachauswahl die erste; {@code null} bei Abbruch. */
    public File getSelectedFile() {
        return approved && !selectedFiles.isEmpty() ? selectedFiles.get(0) : null;
    }

    /** Alles Gewählte; leer bei Abbruch. */
    public List<File> getSelectedFiles() {
        return approved ? selectedFiles : List.of();
    }

    /** Zeigt den Dialog modal an und liefert die gewählte Datei/den Ordner oder {@code null} bei Abbruch. */
    public File showDialog() {
        vorbereiten();
        setVisible(true);
        return getSelectedFile();
    }

    /** Wie {@link #showDialog()}, liefert aber alles Gewählte; leer bei Abbruch. */
    public List<File> showDialogMulti() {
        vorbereiten();
        setVisible(true);
        return getSelectedFiles();
    }

    public static File showOpenDialog(Component parent, String title) {
        return open(parent).title(title).show();
    }

    public static File showOpenDialog(Component parent, String title, FFileFilter filter) {
        return open(parent).title(title).filter(filter).show();
    }

    public static File showSaveDialog(Component parent, String title, String defaultFileName) {
        return save(parent).title(title).fileName(defaultFileName).show();
    }

    public static File showDirectoryDialog(Component parent, String title) {
        return directory(parent).title(title).show();
    }

    static Window toWindow(Component c) {
        if (c == null) {
            return null;
        }
        return c instanceof Window w ? w : SwingUtilities.getWindowAncestor(c);
    }

    // ================================================================ UI-Aufbau

    private void buildUi() {
        JPanel wurzel = new JPanel(new BorderLayout(0, 8));
        wurzel.setOpaque(false);
        wurzel.setBorder(new EmptyBorder(8, 10, 8, 10));
        wurzel.add(buildNavBar(), BorderLayout.NORTH);
        wurzel.add(buildCenter(), BorderLayout.CENTER);
        wurzel.add(buildBottomBar(), BorderLayout.SOUTH);
        JPanel pane = getComponentPane();
        pane.setLayout(new BorderLayout());
        pane.add(wurzel, BorderLayout.CENTER);

        taste(KeyEvent.VK_ESCAPE, 0, () -> {
            if (pathBar.isEditing()) {
                pathBar.stopEditing();
            } else {
                cancel();
            }
        });
        taste(KeyEvent.VK_F5, 0, this::refresh);
        taste(KeyEvent.VK_LEFT, KeyEvent.ALT_DOWN_MASK, this::goBack);
        taste(KeyEvent.VK_RIGHT, KeyEvent.ALT_DOWN_MASK, this::goForward);
        taste(KeyEvent.VK_UP, KeyEvent.ALT_DOWN_MASK, this::goUp);
        taste(KeyEvent.VK_L, KeyEvent.CTRL_DOWN_MASK, () -> pathBar.startEditing());
        taste(KeyEvent.VK_H, KeyEvent.CTRL_DOWN_MASK, () -> setShowHidden(!showHidden));
    }

    private void taste(int code, int maske, Runnable r) {
        String name = "ffc." + code + "." + maske;
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(code, maske), name);
        getRootPane().getActionMap().put(name, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                r.run();
            }
        });
    }

    private JComponent buildNavBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);

        backBtn = knopf(FFileGlyphs.Tool.BACK, "Zurück (Alt+←)", this::goBack);
        forwardBtn = knopf(FFileGlyphs.Tool.FORWARD, "Vor (Alt+→)", this::goForward);
        upBtn = knopf(FFileGlyphs.Tool.UP, "Eine Ebene hoch (Alt+↑, Rücktaste)", this::goUp);
        refreshBtn = knopf(FFileGlyphs.Tool.REFRESH, "Neu lesen (F5)", this::refresh);
        newFolderBtn = knopf(FFileGlyphs.Tool.NEW_FOLDER, "Neuer Ordner", this::createNewFolder);
        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 1));
        links.setOpaque(false);
        links.add(backBtn);
        links.add(forwardBtn);
        links.add(upBtn);
        links.add(refreshBtn);
        links.add(newFolderBtn);

        pathBar = new FFilePathBar();
        pathBar.setListener(new FFilePathBar.Listener() {
            @Override
            public void navigate(File dir) {
                navigateTo(dir, true);
            }

            @Override
            public void entered(String text) {
                pfadEingegeben(text);
            }
        });

        hiddenBtn = knopf(FFileGlyphs.Tool.HIDDEN, "Versteckte Dateien zeigen (Strg+H)", () -> setShowHidden(hiddenBtn
                .isSelected()));
        hiddenBtn.setToggle(true);
        hiddenBtn.setSelected(showHidden);
        previewBtn = knopf(FFileGlyphs.Tool.PREVIEW, "Vorschau", () -> setPreviewVisible(previewBtn.isSelected()));
        previewBtn.setToggle(true);
        JPanel rechts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 1));
        rechts.setOpaque(false);
        rechts.add(hiddenBtn);
        rechts.add(previewBtn);

        bar.add(links, BorderLayout.WEST);
        bar.add(pathBar, BorderLayout.CENTER);
        bar.add(rechts, BorderLayout.EAST);
        return bar;
    }

    private static FFileToolButton knopf(FFileGlyphs.Tool tool, String tip, Runnable r) {
        FFileToolButton b = new FFileToolButton(tool, tip);
        b.onAction(r);
        return b;
    }

    private JComponent buildCenter() {
        table = new FTable(modell);
        table.setAutoCreateColumnsFromModel(false);
        table.setDensity(FTableDensity.COMPACT);
        table.setFillsViewportHeight(true);
        Zelle zelle = new Zelle();
        int[] breite = {330, 118, 80, 112};
        int[] mindestens = {160, 66, 76, 112};
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn c = table.getColumnModel().getColumn(i);
            c.setCellRenderer(zelle);
            c.setPreferredWidth(breite[i]);
            // wird es eng, gibt der Name nach: Größe und Zeit bleiben ganz lesbar
            c.setMinWidth(mindestens[i]);
            if (i > 0) {
                c.setMaxWidth(breite[i] * 2);
            }
        }
        sorter = new TableRowSorter<>(modell);
        for (int i = 0; i < 4; i++) {
            sorter.setComparator(i, vergleich(i));
        }
        sorter.setMaxSortKeys(1);
        sorter.setSortKeys(List.of(gemerkteFolge()));
        table.setRowSorter(sorter);
        sorter.addRowSorterListener(e -> {
            if (!sorter.getSortKeys().isEmpty()) {
                RowSorter.SortKey k = sorter.getSortKeys().get(0);
                memory.put(KEY + "sort", k.getColumn() + "," + k.getSortOrder());
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectionChanged();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int v = table.rowAtPoint(e.getPoint());
                    if (v >= 0) {
                        activate(modell.zeilen.get(table.convertRowIndexToModel(v)));
                    }
                }
            }
        });
        InputMap im = table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "ffc.oeffnen");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "ffc.hoch");
        table.getActionMap().put("ffc.oeffnen", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                List<FFileEntry> g = gewaehlt();
                if (g.size() == 1) {
                    activate(g.get(0));
                } else {
                    annehmen(false);
                }
            }
        });
        table.getActionMap().put("ffc.hoch", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                goUp();
            }
        });
        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (c >= ' ' && c != KeyEvent.VK_DELETE && !e.isControlDown() && !e.isAltDown()) {
                    typeAhead(c);
                }
            }
        });
        listenRahmen = new FScrollPane(table);

        places = new FFilePlaces();
        places.onChoose(i -> navigateTo(i.dir(), true));
        ortRahmen = new FScrollPane(places);
        ortRahmen.setHorizontalScrollBarPolicy(FScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        ortRahmen.setPreferredSize(new Dimension(168, 10));

        preview = new FFilePreviewPane(HINTERGRUND, PROVIDERS);
        preview.setVisible("true".equals(memory.get(KEY + "preview")));
        previewBtn.setSelected(preview.isVisible());

        JPanel mitte = new JPanel(new BorderLayout(8, 0));
        mitte.setOpaque(false);
        mitte.add(ortRahmen, BorderLayout.WEST);
        mitte.add(listenRahmen, BorderLayout.CENTER);
        mitte.add(preview, BorderLayout.EAST);
        return mitte;
    }

    private static RowSorter.SortKey gemerkteFolge() {
        String s = memory.get(KEY + "sort");
        if (s != null) {
            try {
                String[] t = s.split(",");
                int spalte = Integer.parseInt(t[0].trim());
                if (spalte >= 0 && spalte < 4) {
                    return new RowSorter.SortKey(spalte, SortOrder.valueOf(t[1].trim()));
                }
            } catch (RuntimeException unlesbar) {
                // dann nach dem Namen
            }
        }
        return new RowSorter.SortKey(0, SortOrder.ASCENDING);
    }

    private JComponent buildBottomBar() {
        FTheme t = FTheme.getInstance();
        JPanel bar = new JPanel(new BorderLayout(0, 6));
        bar.setOpaque(false);

        fileNameField = new FTextfield();
        fileNameField.setLabelText("Dateiname");
        fileNameField.addActionListener(e -> annehmen(true));
        fileNameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                feldVonAuswahl = false;
                fehler(null);
            }
        });

        filterCombo = new FComboBox(filters.toArray());
        filterCombo.addActionListener(e -> {
            if (comboStill || !(filterCombo.getSelectedItem() instanceof FFileFilter f)) {
                return;
            }
            activeFilter = f;
            if (located) {
                filtern();
            }
        });
        Dimension d = filterCombo.getPreferredSize();
        filterCombo.setPreferredSize(new Dimension(250, d.height));

        JPanel zeile1 = new JPanel(new BorderLayout(8, 0));
        zeile1.setOpaque(false);
        zeile1.add(fileNameField, BorderLayout.CENTER);
        zeile1.add(filterCombo, BorderLayout.EAST);

        status = new JLabel(" ");
        status.setFont(t.getFont(FFontRole.CAPTION));
        status.setForeground(t.getTextMuted());
        status.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 8));
        status.setMinimumSize(new Dimension(40, 10));

        cancelButton = new FButton("Abbrechen");
        cancelButton.setVariant(FButtonVariant.GHOST);
        cancelButton.addActionListener(e -> cancel());
        approveButton = new FButton("Öffnen");
        approveButton.setVariant(FButtonVariant.PRIMARY);
        approveButton.addActionListener(e -> annehmen(false));
        JPanel paar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        paar.setOpaque(false);
        paar.add(cancelButton);
        paar.add(approveButton);
        JPanel knoepfe = new JPanel(new BorderLayout());
        knoepfe.setOpaque(false);
        knoepfe.add(paar, BorderLayout.CENTER);
        knoepfe.add(new Griff(), BorderLayout.EAST);

        JPanel zeile2 = new JPanel(new BorderLayout(8, 0));
        zeile2.setOpaque(false);
        zeile2.add(status, BorderLayout.CENTER);
        zeile2.add(knoepfe, BorderLayout.EAST);

        bar.add(zeile1, BorderLayout.NORTH);
        bar.add(zeile2, BorderLayout.SOUTH);
        return bar;
    }

    /** Der Griff unten rechts: Ziehen ändert die Größe des Dialogs. */
    private final class Griff extends JComponent {
        private static final long serialVersionUID = 1L;
        private Point start;
        private Dimension groesse;

        Griff() {
            setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));
            setToolTipText("Ziehen ändert die Größe");
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    start = e.getLocationOnScreen();
                    groesse = FFileChooser.this.getSize();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (start != null) {
                        Point p = e.getLocationOnScreen();
                        resizeTo(groesse.width + p.x - start.x, groesse.height + p.y - start.y);
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    start = null;
                }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(14, 30);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = FTheme.getInstance().getTextMuted();
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
            int w = getWidth();
            int h = getHeight();
            for (int i = 0; i < 3; i++) {
                g2.drawLine(w - 2, h - 4 - i * 4, w - 4 - i * 4, h - 2);
            }
            g2.dispose();
        }
    }

    /** Setzt die Größe des Dialogs, nicht kleiner als das Minimum. */
    void resizeTo(int w, int h) {
        setSize(Math.max(getMinimumSize().width, w), Math.max(getMinimumSize().height, h));
        validate();
        repaint();
    }

    // ================================================================ Liste: Modell, Zellen, Folge

    private static final String[] SPALTEN = {"Name", "Typ", "Größe", "Geändert"};

    private final class Modell extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private transient List<FFileEntry> zeilen = new ArrayList<>();

        void setzen(List<FFileEntry> l) {
            zeilen = new ArrayList<>(l);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return zeilen.size();
        }

        @Override
        public int getColumnCount() {
            return SPALTEN.length;
        }

        @Override
        public String getColumnName(int c) {
            return SPALTEN[c];
        }

        @Override
        public Class<?> getColumnClass(int c) {
            return FFileEntry.class;
        }

        @Override
        public Object getValueAt(int r, int c) {
            return zeilen.get(r);
        }
    }

    /** Zelle der Liste: Symbol und Name, Art, Größe rechtsbündig, Zeit; Verstecktes blasser. */
    private final class Zelle extends FTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final SimpleDateFormat zeit = new SimpleDateFormat("dd.MM.yy HH:mm");

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row,
                int column) {
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            setIcon(null);
            setToolTipText(null);
            setHorizontalAlignment(SwingConstants.LEFT);
            if (value instanceof FFileEntry e) {
                switch (t.convertColumnIndexToModel(column)) {
                    case 0 -> {
                        setText(e.name());
                        setIcon(FFileGlyphs.icon(e.kind()));
                        setIconTextGap(8);
                        // ein abgeschnittener Name steht ganz im Tooltip
                        setToolTipText(e.name());
                    }
                    case 1 -> setText(e.type());
                    case 2 -> {
                        setText(e.size() < 0 ? "" : FFileListing.size(e.size()));
                        setHorizontalAlignment(SwingConstants.RIGHT);
                    }
                    default -> setText(e.modified() <= 0 ? "" : zeit.format(new Date(e.modified())));
                }
                Color f = getForeground();
                boolean blass = e.hidden() || t.convertColumnIndexToModel(column) > 0;
                if (blass && !selected) {
                    Color m = t instanceof FTable ft ? ft.getTextSecondaryColor() : f;
                    setForeground(e.hidden() ? new Color(m.getRed(), m.getGreen(), m.getBlue(), 150) : m);
                }
            }
            return this;
        }
    }

    /** Ordner stehen immer oben, gleich in welche Richtung sortiert wird; bei Gleichstand entscheidet der Name. */
    private Comparator<FFileEntry> vergleich(int spalte) {
        Collator namen = Collator.getInstance(Locale.GERMAN);
        namen.setStrength(Collator.SECONDARY);
        return (a, b) -> {
            boolean auf = sorter.getSortKeys().isEmpty() || sorter.getSortKeys().get(0)
                    .getSortOrder() != SortOrder.DESCENDING;
            if (a.directory() != b.directory()) {
                return (a.directory() ? -1 : 1) * (auf ? 1 : -1);
            }
            int r = switch (spalte) {
                case 1 -> namen.compare(a.type(), b.type());
                case 2 -> Long.compare(a.size(), b.size());
                case 3 -> Long.compare(a.modified(), b.modified());
                default -> 0;
            };
            if (r == 0) {
                r = namen.compare(a.name(), b.name());
                if (r == 0) {
                    r = a.name().compareTo(b.name());
                }
                // der Name ordnet bei Gleichstand immer aufwärts
                if (spalte != 0 && !auf) {
                    r = -r;
                }
            }
            return r;
        };
    }

    /** Was in der Liste gewählt ist, in der Reihenfolge der Anzeige. */
    private List<FFileEntry> gewaehlt() {
        List<FFileEntry> l = new ArrayList<>();
        for (int v : table.getSelectedRows()) {
            if (v >= 0 && v < table.getRowCount()) {
                l.add(modell.zeilen.get(table.convertRowIndexToModel(v)));
            }
        }
        return l;
    }

    /** Wählt die Zeile dieser Datei und rollt sie in die Sicht; {@code false}, wenn sie nicht dasteht. */
    private boolean waehle(File f) {
        for (int i = 0; i < modell.zeilen.size(); i++) {
            if (modell.zeilen.get(i).file().equals(f)) {
                int v = table.convertRowIndexToView(i);
                if (v >= 0) {
                    table.setRowSelectionInterval(v, v);
                    Rectangle r = table.getCellRect(v, 0, true);
                    r.x = table.getVisibleRect().x;
                    r.width = 1;
                    table.scrollRectToVisible(r);
                    return true;
                }
            }
        }
        return false;
    }

    private void typeAhead(char c) {
        long jetzt = System.currentTimeMillis();
        tippen = jetzt - getipptUm > 900 ? String.valueOf(c) : tippen + c;
        getipptUm = jetzt;
        String anfang = tippen.toLowerCase(Locale.ROOT);
        int n = table.getRowCount();
        int ab = Math.max(0, table.getSelectedRow());
        // ein einzelner Buchstabe springt zum nächsten Treffer, mehrere bleiben beim ersten, der passt
        int beginn = tippen.length() == 1 ? ab + 1 : ab;
        for (int k = 0; k < n; k++) {
            int v = (beginn + k) % n;
            FFileEntry e = modell.zeilen.get(table.convertRowIndexToModel(v));
            if (e.name().toLowerCase(Locale.ROOT).startsWith(anfang)) {
                table.setRowSelectionInterval(v, v);
                table.scrollRectToVisible(table.getCellRect(v, 0, true));
                return;
            }
        }
    }

    // ================================================================ Navigation

    /** Der erste Ordner: der gesetzte, sonst der gemerkte, sonst Dokumente. Liest genau einmal. */
    void vorbereiten() {
        if (located) {
            return;
        }
        File start = startDirectory;
        if (start == null || !start.isDirectory()) {
            start = gemerkterOrdner();
        }
        if (start == null) {
            start = dokumente();
        }
        orteSetzen();
        orteNachlesen();
        navigateTo(start, false);
    }

    private File gemerkterOrdner() {
        for (String k : rememberKey == null ? new String[] {KEY + "dir"} : new String[] {KEY + "dir." + rememberKey,
            KEY + "dir"}) {
            String p = memory.get(k);
            if (p != null && !p.isBlank()) {
                File f = new File(p);
                if (f.isDirectory()) {
                    return f;
                }
            }
        }
        return null;
    }

    private static File heim() {
        return new File(System.getProperty("user.home", "."));
    }

    /**
     * Der Ordner „Dokumente“: unter Windows der, den die Shell nennt (auch wenn OneDrive ihn umgeleitet hat), sonst
     * {@code Documents} oder {@code Dokumente} im Benutzerordner, zuletzt der Benutzerordner selbst.
     */
    static File dokumente() {
        File heim = heim();
        try {
            File d = FileSystemView.getFileSystemView().getDefaultDirectory();
            if (d != null && d.isDirectory() && !d.equals(heim)) {
                return d;
            }
        } catch (RuntimeException ohneSicht) {
            // dann der Benutzerordner
        }
        for (String n : new String[] {"Documents", "Dokumente"}) {
            File d = new File(heim, n);
            if (d.isDirectory()) {
                return d;
            }
        }
        return heim;
    }

    /** Die Orte, die sich ohne Warten nennen lassen; Laufwerke und „Zuletzt“ kommen aus dem Hintergrund dazu. */
    private void orteSetzen() {
        List<FFilePlaces.Item> l = new ArrayList<>();
        l.add(FFilePlaces.Item.header("Orte"));
        File heim = heim();
        l.add(FFilePlaces.Item.place(heim.getName().isEmpty() ? "Benutzer" : heim.getName(), heim, FFileGlyphs.Place.HOME));
        ort(l, "Desktop", FFileGlyphs.Place.DESKTOP, new File(heim, "Desktop"));
        File doku = dokumente();
        if (!doku.equals(heim)) {
            l.add(FFilePlaces.Item.place("Dokumente", doku, FFileGlyphs.Place.DOCUMENTS));
        }
        ort(l, "Downloads", FFileGlyphs.Place.DOWNLOADS, new File(heim, "Downloads"));
        ort(l, "Bilder", FFileGlyphs.Place.PICTURES, new File(heim, "Pictures"), new File(heim, "Bilder"));
        ort(l, "Musik", FFileGlyphs.Place.MUSIC, new File(heim, "Music"), new File(heim, "Musik"));
        ort(l, "Videos", FFileGlyphs.Place.VIDEOS, new File(heim, "Videos"));
        l.addAll(eigeneOrte);
        l.add(FFilePlaces.Item.header("Laufwerke"));
        l.add(FFilePlaces.Item.place(FFilePathBar.COMPUTER, null, FFileGlyphs.Place.COMPUTER));
        for (FFileEntry e : laufwerke) {
            l.add(FFilePlaces.Item.place(FFileListing.driveLabel(e.name(), e.file()), e.file(), FFileGlyphs.Place.DRIVE));
        }
        if (!zuletzt.isEmpty()) {
            l.add(FFilePlaces.Item.header("Zuletzt"));
            for (File f : zuletzt) {
                l.add(FFilePlaces.Item.place(FFilePathBar.name(f), f, FFileGlyphs.Place.RECENT));
            }
        }
        places.setItems(l);
        places.setCurrent(currentDirectory, located && currentDirectory == null);
    }

    private static void ort(List<FFilePlaces.Item> l, String name, FFileGlyphs.Place art, File... kandidaten) {
        for (File f : kandidaten) {
            if (f.isDirectory()) {
                l.add(FFilePlaces.Item.place(name, f, art));
                return;
            }
        }
    }

    /** Laufwerke mit ihren Namen und die zuletzt benutzten Ordner: Beides kann an einem toten Netzlaufwerk hängen. */
    private void orteNachlesen() {
        List<File> kandidaten = gemerkteOrdner();
        HINTERGRUND.execute(() -> {
            List<FFileEntry> w = FFileListing.roots();
            List<File> da = new ArrayList<>();
            for (File f : kandidaten) {
                if (f.isDirectory()) {
                    da.add(f);
                }
            }
            SwingUtilities.invokeLater(() -> {
                laufwerke = w;
                zuletzt = da;
                orteSetzen();
            });
        });
    }

    private static List<File> gemerkteOrdner() {
        List<File> l = new ArrayList<>();
        String s = memory.get(KEY + "recent");
        if (s != null) {
            for (String p : s.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                if (!p.isBlank()) {
                    l.add(new File(p));
                }
            }
        }
        return l;
    }

    /** Geht in einen Ordner ({@code null}: die Übersicht der Laufwerke) und liest ihn im Hintergrund. */
    void navigateTo(File dir, boolean merken) {
        if (merken && located && !Objects.equals(currentDirectory, dir)) {
            zurueck.add(new Ort(currentDirectory));
            vor.clear();
        }
        located = true;
        currentDirectory = dir;
        pathBar.setPath(dir);
        places.setCurrent(dir, dir == null);
        backBtn.setEnabled(!zurueck.isEmpty());
        forwardBtn.setEnabled(!vor.isEmpty());
        upBtn.setEnabled(dir != null);
        newFolderBtn.setEnabled(dir != null);
        fehler(null);
        laden();
    }

    private void laden() {
        int meiner = ++lauf;
        busy = true;
        ladefehler = null;
        statusZeigen();
        File dir = currentDirectory;
        HINTERGRUND.execute(() -> {
            List<FFileEntry> l;
            String f = null;
            try {
                l = dir == null ? FFileListing.roots() : FFileListing.read(dir);
            } catch (IOException | RuntimeException x) {
                l = List.of();
                f = x instanceof java.nio.file.AccessDeniedException ? "kein Zugriff" : x instanceof java.nio.file
                        .NoSuchFileException ? "nicht gefunden" : String.valueOf(x.getMessage());
            }
            List<FFileEntry> gelesen = l;
            String grund = f;
            SwingUtilities.invokeLater(() -> {
                if (meiner != lauf) {
                    return;
                }
                roh = gelesen;
                busy = false;
                ladefehler = grund;
                filtern();
            });
        });
    }

    /** Legt Modus, Filter und „Verstecktes“ über das Gelesene; die Auswahl bleibt, soweit es sie noch gibt. */
    private void filtern() {
        Set<File> vorher = new LinkedHashSet<>();
        for (FFileEntry e : gewaehlt()) {
            vorher.add(e.file());
        }
        List<FFileEntry> l = new ArrayList<>();
        for (FFileEntry e : roh) {
            if (e.hidden() && !showHidden) {
                continue;
            }
            if (!e.directory() && (mode == FFileChooserMode.SELECT_DIRECTORY || !activeFilter.acceptName(e.name()))) {
                continue;
            }
            l.add(e);
        }
        modell.setzen(l);
        if (pendingSelect != null && !busy) {
            if (waehle(pendingSelect)) {
                vorher.clear();
            }
            pendingSelect = null;
        }
        // Die alte Auswahl kommt wieder, soweit es sie noch gibt – aber sie schreibt nicht ins Namensfeld:
        // Wer gerade tippt, während die Liste neu gelesen wird, behält, was er getippt hat.
        boolean feld = feldVonAuswahl;
        String text = fileNameField.getText();
        for (File f : vorher) {
            for (int i = 0; i < l.size(); i++) {
                if (l.get(i).file().equals(f)) {
                    int v = table.convertRowIndexToView(i);
                    table.addRowSelectionInterval(v, v);
                }
            }
        }
        if (!vorher.isEmpty() && !text.equals(fileNameField.getText())) {
            fileNameField.setText(text);
            feldVonAuswahl = feld;
        }
        statusZeigen();
    }

    private void goUp() {
        if (currentDirectory != null) {
            navigateTo(currentDirectory.getParentFile(), true);
        }
    }

    private void goBack() {
        if (!zurueck.isEmpty()) {
            Ort o = zurueck.remove(zurueck.size() - 1);
            vor.add(new Ort(currentDirectory));
            navigateTo(o.dir(), false);
        }
    }

    private void goForward() {
        if (!vor.isEmpty()) {
            Ort o = vor.remove(vor.size() - 1);
            zurueck.add(new Ort(currentDirectory));
            navigateTo(o.dir(), false);
        }
    }

    private void refresh() {
        if (located) {
            laden();
            orteNachlesen();
        }
    }

    /** Ein in die Brotkrumen getippter Pfad: ein Ordner öffnet sich, eine Datei wird im Ordner gewählt. */
    private void pfadEingegeben(String text) {
        File f = resolve(currentDirectory, text);
        if (f != null && f.isDirectory()) {
            navigateTo(f, true);
        } else if (f != null && f.isFile() && f.getParentFile() != null) {
            pendingSelect = f;
            navigateTo(f.getParentFile(), true);
        } else {
            fehler("Nicht gefunden: " + text);
        }
    }

    private void createNewFolder() {
        if (currentDirectory == null) {
            return;
        }
        String name = FOptionPane.showInputDialog(this, "Name des neuen Ordners:", "Neuer Ordner", FOptionPane.PLAIN_MESSAGE);
        newFolder(name);
    }

    /** Legt den Ordner an und wählt ihn; {@code false} mit Meldung, wenn es nicht ging. */
    boolean newFolder(String name) {
        if (name == null || name.trim().isEmpty() || currentDirectory == null) {
            return false;
        }
        File neu = new File(currentDirectory, name.trim());
        if (!neu.getName().equals(name.trim()) || !neu.mkdir()) {
            fehler("Ordner „" + name.trim() + "“ ließ sich nicht anlegen");
            return false;
        }
        pendingSelect = neu;
        laden();
        return true;
    }

    // ================================================================ Auswahl und Bestätigung

    private void onSelectionChanged() {
        List<FFileEntry> g = gewaehlt();
        if (preview.isVisible()) {
            preview.show(g);
        }
        String text = namenText(g);
        if (text != null) {
            fileNameField.setText(text);
            feldVonAuswahl = true;
            fehler(null);
        }
        statusZeigen();
    }

    /** Was die Auswahl ins Namensfeld schreibt; {@code null}: das Feld bleibt, wie es ist. */
    private String namenText(List<FFileEntry> g) {
        if (g.isEmpty()) {
            return null;
        }
        if (mode == FFileChooserMode.SELECT_DIRECTORY) {
            return g.size() == 1 && g.get(0).directory() ? g.get(0).name() : null;
        }
        List<FFileEntry> dateien = g.stream().filter(e -> !e.directory()).toList();
        if (dateien.isEmpty()) {
            return null;
        }
        if (dateien.size() == 1) {
            return dateien.get(0).name();
        }
        StringBuilder s = new StringBuilder();
        for (FFileEntry e : dateien) {
            s.append(s.length() == 0 ? "" : " ").append('"').append(e.name()).append('"');
        }
        return s.toString();
    }

    /** Doppelklick oder Enter auf einer Zeile: Ein Ordner öffnet sich, eine Datei wird gewählt. */
    private void activate(FFileEntry e) {
        if (e.directory()) {
            navigateTo(e.file(), true);
            if (mode == FFileChooserMode.SELECT_DIRECTORY || feldVonAuswahl) {
                fileNameField.setText(mode == FFileChooserMode.SAVE_FILE ? vorschlag : "");
                feldVonAuswahl = false;
            }
        } else if (mode != FFileChooserMode.SELECT_DIRECTORY) {
            fileNameField.setText(e.name());
            feldVonAuswahl = true;
            annehmen(false);
        }
    }

    /**
     * Löst auf, was im Namensfeld oder in der Pfadleiste steht: ein ganzer Pfad, ein Name im Ordner, {@code ..},
     * {@code ~} für den Benutzerordner. {@code null}, wenn daraus kein Pfad wird.
     */
    static File resolve(File dir, String text) {
        String t = text == null ? "" : text.trim();
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            t = t.substring(1, t.length() - 1).trim();
        }
        if (t.isEmpty()) {
            return null;
        }
        if (t.equals("~") || t.startsWith("~/") || t.startsWith("~\\")) {
            t = heim().getPath() + t.substring(1);
        }
        if (t.matches("[A-Za-z]:")) {
            t = t + File.separator;
        }
        try {
            File f = new File(t);
            if (!f.isAbsolute()) {
                if (dir == null) {
                    return null;
                }
                f = new File(dir, t);
            }
            return f.toPath().normalize().toFile();
        } catch (InvalidPathException unsinn) {
            return null;
        }
    }

    /** Hängt die erste Endung des Filters an, wenn der Name keine hat. */
    static File withExtension(File f, FFileFilter filter) {
        String endung = filter == null ? null : filter.getDefaultExtension();
        if (endung == null || !FFileListing.extension(f.getName()).isEmpty() || f.getName().endsWith(".")) {
            return f;
        }
        return new File(f.getParentFile(), f.getName() + "." + endung);
    }

    /**
     * Der Knopf (oder Enter im Namensfeld): prüft, was dasteht, und schließt mit dem Ergebnis – oder sagt in der
     * Statuszeile, was fehlt, und bleibt offen.
     */
    private void annehmen(boolean enterImFeld) {
        fehler(null);
        String text = fileNameField.getText().trim();
        List<FFileEntry> g = gewaehlt();
        if (mode == FFileChooserMode.SELECT_DIRECTORY) {
            if (!text.isEmpty() && !feldVonAuswahl) {
                File f = resolve(currentDirectory, text);
                if (f == null || !f.isDirectory()) {
                    fehler("Ordner nicht gefunden: " + text);
                } else if (enterImFeld) {
                    navigateTo(f, true);
                    fileNameField.setText("");
                } else {
                    fertig(List.of(f), f);
                }
                return;
            }
            File z = g.size() == 1 && g.get(0).directory() ? g.get(0).file() : currentDirectory;
            if (z == null) {
                fehler("Bitte einen Ordner wählen");
            } else {
                fertig(List.of(z), currentDirectory != null ? currentDirectory : z);
            }
            return;
        }
        // Ein gewählter Ordner und der Knopf: hinein, wie man es vom System kennt. Enter im Namensfeld meint den Text.
        if (g.size() == 1 && g.get(0).directory() && (!enterImFeld || text.isEmpty())) {
            navigateTo(g.get(0).file(), true);
            if (feldVonAuswahl) {
                fileNameField.setText(mode == FFileChooserMode.SAVE_FILE ? vorschlag : "");
                feldVonAuswahl = false;
            }
            return;
        }
        List<File> dateien = g.stream().filter(e -> !e.directory()).map(FFileEntry::file).toList();
        if (mode == FFileChooserMode.OPEN_FILE && dateien.size() > 1 && (text.isEmpty() || feldVonAuswahl)) {
            fertig(dateien, currentDirectory);
            return;
        }
        if (text.isEmpty()) {
            fehler(mode == FFileChooserMode.SAVE_FILE ? "Bitte einen Dateinamen eingeben" : "Bitte eine Datei wählen");
            return;
        }
        if (!feldVonAuswahl && FFileFilter.isPattern(text)) {
            musterSetzen(text);
            fileNameField.setText(mode == FFileChooserMode.SAVE_FILE ? vorschlag : "");
            return;
        }
        File f = resolve(currentDirectory, text);
        if (f == null) {
            fehler("Kein gültiger Pfad: " + text);
            return;
        }
        if (f.isDirectory()) {
            navigateTo(f, true);
            fileNameField.setText(mode == FFileChooserMode.SAVE_FILE ? vorschlag : "");
            feldVonAuswahl = false;
            return;
        }
        if (mode == FFileChooserMode.OPEN_FILE) {
            if (f.isFile()) {
                fertig(List.of(f), f.getParentFile());
            } else {
                fehler("Datei nicht gefunden: " + f.getName());
            }
            return;
        }
        if (autoExtension) {
            f = withExtension(f, activeFilter);
        }
        File ordner = f.getParentFile();
        if (ordner == null || !ordner.isDirectory()) {
            fehler("Ordner nicht gefunden: " + (ordner == null ? text : ordner.getPath()));
            return;
        }
        if (f.exists() && confirmOverwrite && !ueberschreiben.test(f)) {
            return;
        }
        fertig(List.of(f), ordner);
    }

    /** Ein getipptes Muster wird zum Filter; ein älteres Muster macht ihm Platz. */
    private void musterSetzen(String muster) {
        comboStill = true;
        try {
            for (FFileFilter alt : new ArrayList<>(filters)) {
                if (alt.isPatternFilter()) {
                    filters.remove(alt);
                    filterCombo.removeItem(alt);
                }
            }
        } finally {
            comboStill = false;
        }
        setFilter(FFileFilter.pattern(muster));
    }

    private void fertig(List<File> ergebnis, File ordner) {
        selectedFiles = List.copyOf(ergebnis);
        approved = true;
        if (ordner != null) {
            String p = ordner.getAbsolutePath();
            memory.put(KEY + "dir", p);
            if (rememberKey != null) {
                memory.put(KEY + "dir." + rememberKey, p);
            }
            List<String> l = new ArrayList<>();
            l.add(p);
            for (File f : gemerkteOrdner()) {
                if (!f.getPath().equals(p) && l.size() < RECENT_MAX) {
                    l.add(f.getPath());
                }
            }
            memory.put(KEY + "recent", String.join(File.pathSeparator, l));
        }
        dispose();
    }

    private void cancel() {
        approved = false;
        selectedFiles = List.of();
        dispose();
    }

    @Override
    public void dispose() {
        if (isDisplayable() && getWidth() > 0) {
            memory.put(KEY + "size", getWidth() + "," + getHeight());
        }
        lauf++;
        super.dispose();
    }

    // ================================================================ Status und Fokus

    private void fehler(String text) {
        fehlertext = text;
        if (text != null) {
            Toolkit.getDefaultToolkit().beep();
        }
        if (status != null) {
            statusZeigen();
        }
    }

    private void statusZeigen() {
        FTheme t = FTheme.getInstance();
        if (fehlertext != null) {
            status.setForeground(t.getAccent().brighter());
            status.setText(fehlertext);
        } else if (busy) {
            status.setForeground(t.getPrimary());
            status.setText("liest " + (currentDirectory == null ? "die Laufwerke" : FFilePathBar.name(currentDirectory))
                    + " …");
        } else if (ladefehler != null) {
            status.setForeground(t.getAccent().brighter());
            status.setText("Nicht lesbar: " + ladefehler);
        } else {
            status.setForeground(t.getTextMuted());
            status.setText(zaehlung());
        }
        status.setToolTipText(status.getText());
    }

    private String zaehlung() {
        long ordner = modell.zeilen.stream().filter(FFileEntry::directory).count();
        long dateien = modell.zeilen.size() - ordner;
        if (currentDirectory == null) {
            return ordner + (ordner == 1 ? " Laufwerk" : " Laufwerke");
        }
        StringBuilder s = new StringBuilder();
        if (modell.zeilen.isEmpty()) {
            s.append(roh.isEmpty() ? "Dieser Ordner ist leer" : "Nichts passt zum Filter – " + roh.size() + (roh.size() == 1
                    ? " Eintrag" : " Einträge") + " ausgeblendet");
        } else {
            s.append(ordner).append(" Ordner");
            if (mode != FFileChooserMode.SELECT_DIRECTORY) {
                s.append(", ").append(dateien).append(dateien == 1 ? " Datei" : " Dateien");
            }
        }
        int g = table.getSelectedRowCount();
        if (g > 1) {
            s.append(" · ").append(g).append(" gewählt");
        }
        return s.toString();
    }

    /** Beim Speichern steht der Cursor im Namen, markiert ist er ohne die Endung; sonst hat die Liste den Fokus. */
    private void fokusSetzen() {
        if (mode == FFileChooserMode.SAVE_FILE) {
            fileNameField.requestFocusInWindow();
            String n = fileNameField.getText();
            int p = n.lastIndexOf('.');
            fileNameField.select(0, p > 0 ? p : n.length());
        } else {
            table.requestFocusInWindow();
        }
    }

    // ================================================================ Für Prüfklassen (paketweit)

    /** Wird gerade ein Ordner gelesen? */
    public boolean isBusy() {
        return busy;
    }

    FTable table() {
        return table;
    }

    FFilePathBar pathBar() {
        return pathBar;
    }

    FFilePlaces places() {
        return places;
    }

    FFilePreviewPane preview() {
        return preview;
    }

    FTextfield fileNameField() {
        return fileNameField;
    }

    FComboBox filterCombo() {
        return filterCombo;
    }

    FButton approveButton() {
        return approveButton;
    }

    FButton cancelButton() {
        return cancelButton;
    }

    String statusText() {
        return status.getText();
    }

    FFileToolButton tool(FFileGlyphs.Tool t) {
        return switch (t) {
            case BACK -> backBtn;
            case FORWARD -> forwardBtn;
            case UP -> upBtn;
            case REFRESH -> refreshBtn;
            case NEW_FOLDER -> newFolderBtn;
            case HIDDEN -> hiddenBtn;
            case PREVIEW -> previewBtn;
        };
    }

    /** Die Namen, wie sie in der Liste stehen, von oben nach unten. */
    List<String> shownNames() {
        List<String> l = new ArrayList<>();
        for (int v = 0; v < table.getRowCount(); v++) {
            l.add(modell.zeilen.get(table.convertRowIndexToModel(v)).name());
        }
        return l;
    }

    /** Wählt die Zeilen mit diesen Namen (die erste ersetzt die Auswahl). */
    void selectNames(String... namen) {
        table.clearSelection();
        for (String n : namen) {
            for (int v = 0; v < table.getRowCount(); v++) {
                if (modell.zeilen.get(table.convertRowIndexToModel(v)).name().equals(n)) {
                    table.addRowSelectionInterval(v, v);
                }
            }
        }
    }

    /** Wie ein Doppelklick auf die Zeile mit diesem Namen. */
    boolean activateName(String name) {
        for (FFileEntry e : modell.zeilen) {
            if (e.name().equals(name)) {
                activate(e);
                return true;
            }
        }
        return false;
    }

    /** Tippt Text ins Namensfeld, als käme er von der Tastatur, und drückt auf Wunsch Enter. */
    void typeName(String text, boolean enter) {
        fileNameField.setText(text);
        feldVonAuswahl = false;
        if (enter) {
            annehmen(true);
        }
    }

    void typeAheadForTest(String text) {
        for (char c : text.toCharArray()) {
            typeAhead(c);
        }
    }

    void enterPath(String text) {
        pfadEingegeben(text);
    }

    void overwriteAnswer(Predicate<File> p) {
        ueberschreiben = p;
    }

    void sortBy(int spalte, SortOrder folge) {
        sorter.setSortKeys(List.of(new RowSorter.SortKey(spalte, folge)));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void comboItem(javax.swing.JComboBox combo, Object item) {
        combo.addItem(item);
    }
}
