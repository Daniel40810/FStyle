# FFileChooser — Dateidialog im F-Style (`com.dan.ffilechooser`)

Ersatz für `JFileChooser`: ein `FDialog` mit Orten, Brotkrumen-Pfad, sortierbarer Dateiliste und Vorschau.
Öffnen, mehrere öffnen, Speichern und Ordner wählen – alles gemalt, ohne Bilddateien, in den Farben von `FTheme`.

![FFileChooser](docs/images/gallery/FFileChooser.png)

## Kurz

```java
import com.dan.ffilechooser.FFileChooser;
import com.dan.ffilechooser.FFileFilter;

// Öffnen
File bild = FFileChooser.open(frame).title("Bild öffnen").filter(FFileFilter.images()).remember("bilder").show();

// Mehrere öffnen
List<File> medien = FFileChooser.open(frame).title("Medien hinzufügen").multiple().remember("medien").showAll();

// Speichern
File ziel = FFileChooser.save(frame).title("Protokoll als SQL-Skript speichern").fileName("protokoll.sql")
        .filter("SQL-Skript", "sql").remember("protokoll").show();

// Ordner
File ordner = FFileChooser.directory(frame).title("Zielordner wählen").remember("export").show();
```

`show()` liefert die Datei oder `null` bei Abbruch, `showAll()` eine Liste (leer bei Abbruch). Der Dialog ist
modal und gehört auf den EDT.

Die vier alten Aufrufe gibt es weiter, sie führen auf dieselbe Kette:

```java
FFileChooser.showOpenDialog(parent, title);
FFileChooser.showOpenDialog(parent, title, filter);
FFileChooser.showSaveDialog(parent, title, defaultFileName);
FFileChooser.showDirectoryDialog(parent, title);
```

## Aufbau

```
FFileChooser (extends FDialog)        der Dialog; auch als Bean mit Settern nutzbar
FFileChooserBuilder                   die Kette hinter open(…) / save(…) / directory(…)
FFileChooserMode (Enum)               OPEN, SAVE, DIRECTORY
FFileFilter                           Filter nach Endungen oder Muster
FFileChooserStyler                    Aussehen als Preset
FFileChooserMemory (Interface)        was der Dialog sich merkt – einhängbar
FFilePreview, FFilePreviewProvider    eigene Vorschauen
```

Paketintern: `FFileListing` (liest Ordner), `FFileEntry`, `FFileKind`, `FFileGlyphs` (gemalte Symbole),
`FFilePathBar`, `FFilePlaces`, `FFilePreviewPane`, `FFileToolButton`.

## Die Kette

| Aufruf | Wirkung |
|---|---|
| `title(String)` | Titel in der Leiste |
| `directory(File)` | Startordner, geht dem gemerkten vor |
| `fileName(String)` | Vorschlag im Namensfeld (Speichern: Name ohne Endung vorgewählt) |
| `file(File)` | Ordner und Name in einem |
| `filter(String, String…)` / `filter(FFileFilter)` | Filter; der erste ist gewählt, „Alle Dateien“ kommt von selbst dazu |
| `remember(String)` | Zweck, unter dem sich der Dialog den Ordner merkt |
| `multiple()` | mehrere Dateien wählbar (nur Öffnen) |
| `preview(boolean)` | Vorschau an oder aus; ohne Angabe gilt der gemerkte Schalter |
| `hidden(boolean)` | versteckte und Systemdateien zeigen |
| `place(String, File)` | eigener Eintrag unter „Orte“ |
| `approveText(String)` | Beschriftung des Knopfs statt Öffnen / Speichern / Auswählen |
| `autoExtension(boolean)` | Endung beim Speichern ergänzen (Vorgabe an) |
| `confirmOverwrite(boolean)` | vor dem Überschreiben fragen (Vorgabe an) |
| `styler(FFileChooserStyler)` | Aussehen nur für diesen Dialog |
| `build()` | der fertige, noch nicht gezeigte Dialog |
| `show()` / `showAll()` | zeigen und Ergebnis liefern |

## Was der Dialog kann

**Orte** links: Benutzerordner, Desktop, Dokumente, Downloads, Bilder, Musik, Videos (soweit vorhanden), darunter
die Laufwerke und die zuletzt benutzten Ordner. Laufwerke stehen mit dem Buchstaben voran („C: Lokaler Datenträger“),
damit beim Kürzen nicht der Buchstabe wegfällt. Eigene Einträge kommen mit `place(…)` dazu.

**Pfad** als Brotkrumen: Klick auf einen Abschnitt geht dorthin. Klick neben die Abschnitte oder `Strg+L` macht
ein Eingabefeld daraus; `Enter` geht zum getippten Pfad, `Esc` lässt es.

**Liste** mit Name, Typ, Größe, Geändert. Ein Klick auf den Spaltenkopf sortiert; Ordner bleiben oben, Größen
zählen als Zahl, Namen nach deutscher Sortierung. Der Typ steht nach der Endung, je Dateiart ein eigenes Symbol.
Gelesen wird im Hintergrund – ein langsames Laufwerk hält die Oberfläche nicht an.

**Namensfeld** versteht mehr als einen Namen:

| Eingabe | Wirkung |
|---|---|
| `bericht.md` | diese Datei im gezeigten Ordner |
| `C:\Daten\bericht.md`, `~/Dokumente/x.sql` | voller Pfad |
| `..`, `Export`, `C:\Daten` | geht in den Ordner |
| `*.sql`, `proto*.md` | setzt das Muster als Filter |

**Speichern:** fehlt die Endung, wird die des gewählten Filters ergänzt (`protokoll` → `protokoll.sql`); ein Name
mit eigener Endung bleibt unverändert. Vorhandene Dateien werden erst nach Rückfrage überschrieben. Der Ordner
muss bestehen – „Neuer Ordner“ in der Leiste legt einen an.

**Vorschau** rechts, schaltbar: Bilder verkleinert mit Pixelmaßen, Textdateien mit ihrem Anfang, alles andere mit
Typ, Größe und Datum. Geladen wird nebenher; wer weiterklickt, wartet nicht.

**Größe:** an den Rändern und am Griff unten rechts ziehen. Größe, Sortierung und die Schalter für Vorschau und
Verstecktes gelten beim nächsten Dialog wieder.

### Tasten

| Taste | Wirkung |
|---|---|
| `Enter` | Ordner öffnen oder Wahl bestätigen |
| `Rücktaste`, `Alt+↑` | eine Ebene höher |
| `Alt+←`, `Alt+→` | zurück, vor |
| `F5` | neu lesen |
| `Strg+L` | Pfad tippen |
| `Strg+H` | versteckte Dateien an/aus |
| Buchstaben in der Liste | springt zum Eintrag, der so beginnt |
| `Esc` | Pfadeingabe verlassen, sonst abbrechen |

## Merken (`FFileChooserMemory`)

Ohne Zutun merkt sich der Dialog alles für die Laufzeit des Programms. Eine Anwendung hängt ihren Speicher
einmal beim Start ein:

```java
Properties p = …;                      // z. B. ~/.meineapp/dateiwahl.properties
FFileChooser.setMemory(new FFileChooserMemory() {
    @Override public String get(String key) { return p.getProperty(key); }
    @Override public void put(String key, String value) {
        if (value == null) p.remove(key); else p.setProperty(key, value);
        // … Datei schreiben
    }
});
```

Schlüssel (alle beginnen mit `ffilechooser.`):

| Schlüssel | Inhalt |
|---|---|
| `dir` | letzter Ordner überhaupt |
| `dir.<zweck>` | letzter Ordner je `remember("<zweck>")` |
| `recent` | bis zu 8 zuletzt benutzte Ordner, getrennt mit `File.pathSeparator` |
| `size` | Fenstergröße `breite,höhe` |
| `preview`, `hidden` | Schalter |
| `sort` | Spalte und Richtung |

Startordner: `directory(…)` → gemerkter Ordner des Zwecks → letzter Ordner überhaupt → Dokumente. Ein gemerkter
Ordner, den es nicht mehr gibt, wird übergangen.

## Eigene Vorschau (`FFilePreviewProvider`)

```java
FFileChooser.addPreviewProvider((file, maxWidth, maxHeight) -> {
    if (!file.getName().toLowerCase().endsWith(".tif")) {
        return null;                               // nicht zuständig – der nächste ist dran
    }
    BufferedImage bild = meinTiffLeser(file, maxWidth, maxHeight);
    return FFilePreview.ofImage(bild, "TIFF-Bild", bild.getWidth() + " × " + bild.getHeight() + " Pixel");
});
```

Anbieter werden vor der eingebauten Vorschau gefragt und laufen **nicht** auf dem EDT. `null` heißt „nicht
zuständig“, eine Ausnahme ebenso. Es gibt `FFilePreview.ofImage(…)`, `ofText(…)` und `ofDetails(…)`.

## Aussehen (`FFileChooserStyler`)

```java
FFileChooserStyler s = FFileChooserStyler.fromTheme();   // Vorgabe: alles nach FTheme
s.paneColor = new Color(0x0E1A26);
s.density = FTableDensity.NORMAL;
FFileChooser.setDefaultStyler(s);                        // für alle Dialoge der Anwendung
```

Felder: `paneColor`, `taskbarColor1`, `taskbarColor2`, `density` (Vorgabe `COMPACT`), `placesWidth` (168),
`previewWidth` (220). Presets: `fromTheme()`, `comfortable()` (höhere Zeilen, breitere Spalten), `plain()` (ohne
Orte). Wer mehr braucht, leitet ab und überschreibt `apply(FFileChooser)` – dort steht der fertige Dialog zur
Verfügung, etwa um eine eigene Einfärbung über die Wurzel laufen zu lassen.

## Als Bean

Der Dialog lässt sich auch ohne Kette bauen:

```java
FFileChooser fc = new FFileChooser(frame);
fc.setMode(FFileChooserMode.SAVE);
fc.setTitle("Bericht speichern");
fc.addFilter(FFileFilter.of("Markdown", "md"));
fc.setFileName("stand_des_archivs.md");
fc.setRememberKey("bericht");
File f = fc.showDialog();                // oder showDialogMulti()
```

Weitere Setter: `setCurrentDirectory`, `setSelectedFile`, `setFilter`, `setMultiSelection`, `setShowHidden`,
`setPreviewVisible`, `addPlace`, `setAutoExtension`, `setConfirmOverwrite`, `setApproveText`, `setListDensity`,
`setPlacesWidth`, `setPreviewWidth`. Nach dem Schließen: `isApproved()`, `getSelectedFile()`, `getSelectedFiles()`.

## Filter (`FFileFilter`)

```java
FFileFilter.of("SQL-Skript", "sql")            // „SQL-Skript (*.sql)“
FFileFilter.of("Bilder", "png", "jpg", "gif")
FFileFilter.images()                           // png, jpg, jpeg, gif, bmp
FFileFilter.pattern("proto*.md")               // Muster mit * und ?
FFileFilter.ALL_FILES
```

Endungen ohne Rücksicht auf Groß und Klein; ein führender Punkt schadet nicht. Die erste Endung ist die, die
beim Speichern ergänzt wird (`getDefaultExtension()`).

## Icons

Für den Dialog kamen vier Konstanten zu `FIconType`: `FOLDER`, `FILE`, `DRIVE`, `HOME` – wie alle anderen überall
verwendbar, siehe [`ficon.md`](ficon.md).

## Grenzen

- Dateien umbenennen, löschen oder verschieben kann der Dialog nicht – nur „Neuer Ordner“.
- Keine Netzwerkumgebung; verbundene Netzlaufwerke erscheinen als Laufwerk.
- Verknüpfungen (`.lnk`) werden als Datei gezeigt, nicht aufgelöst.
- Java 21, wie das übrige Projekt.

## Demo und Test

- `com.dan.ffilechooser.FFileChooserDemo` – vier Knöpfe, Themenwahl, Protokoll der Ergebnisse.
- `com.dan.ffilechooser.FFileChooserSmokeTest` – 126 Prüfungen in einem eigenen Temp-Baum (Filter, Lesen,
  Sortieren, Navigieren, Namensfeld, Speichern mit Endung und Rückfrage, Mehrfachwahl, Merken, Vorschau,
  Styler, alte Aufrufe). Endet mit `OK — 126 Prüfungen bestanden.`

Beide liegen wie die übrigen Demos und SmokeTests neben der Komponente in `src`.
