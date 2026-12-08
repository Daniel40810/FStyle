# com.dan.fdal.color

**Datenzugriffsschicht für das `COLOR_ADMIN`-Schema (Oracle 21c)**  
Teil von: `FStyle` — Swing-Komponenten-Bibliothek  
Paket: `com.dan.fdal.color`  
Java-Version: **Java 8** (Bytecode 52, keine var/Records/Lambdas)

---

## Übersicht

Dieses Package verbindet die Java-Welt (`java.awt.Color`, Swing-Rendering)
mit dem Oracle-Schema `COLOR_ADMIN`, das Farben, Tags, Paletten und
Geometrie-Farbzuordnungen für Oracle Spatial verwaltet.

```
com.dan.proj001.dal.color
├── ConnectionProvider.java     FunctionalInterface für JDBC-Verbindungen
├── ColorAdminException.java    Unchecked-Wrapper für SQLExceptions
├── ColorDTO.java               Farb-Datenobjekt → liefert java.awt.Color
├── PaletteDTO.java             Palette mit colorAt(0..1) für Heatmaps
├── GeomColorDTO.java           Geometrie-Farbzuordnung (Layer + FeatureID)
└── ColorAdminDAO.java          Haupt-DAO: alle Lese- und Schreiboperationen
```

---

## Abhängigkeiten

| Abhängigkeit | Version | Zweck |
|---|---|---|
| `ojdbc8.jar` oder `ojdbc11.jar` | Oracle 21c | JDBC-Treiber |
| `java.awt.Color` | JDK 8+ | AWT-Farbklasse (bereits im JDK) |
| `java.sql.*` | JDK 8+ | JDBC-API (bereits im JDK) |

Kein weiteres Framework nötig. Das Package ist bewusst dependency-frei.

**Oracle JDBC Download:**  
https://www.oracle.com/database/technologies/appdev/jdbc.html

---

## Datenbankvoraussetzungen

Das Package setzt das `COLOR_ADMIN`-Schema voraus, das per DDL-Skript angelegt wird:

| Skript | Zweck |
|---|---|
| `COLOR_ADMIN_DDL_FIXED.sql` | Schema, Tabellen, Views, Package, Synonyme, Grants |
| `COLOR_ADMIN_DATA_FIXED.sql` | 238 Farben, 17 Tags, 8 Paletten (Stammdaten) |

Das Package spricht ausschließlich **PUBLIC SYNONYMS** an (`ca_color`, `ca_color_tag_v`, …),
ist damit unabhängig vom aufrufenden Schema.

### Genutzte DB-Objekte

| Oracle-Objekt | Typ | Genutzt von |
|---|---|---|
| `ca_color` | Table | `insertColor()`, `findColorById/ByName()` |
| `ca_tag` | Table | `findColorsByTag()` |
| `ca_color_tag` | Table | `findColorsByTag()` |
| `ca_palette` | Table | `findPaletteByName()` |
| `ca_palette_color` | Table | `findPaletteByName()` |
| `ca_geom_color` | Table | `assignColorToGeometry()` |
| `ca_color_tag_v` | View | `findColorById/ByName()`, `findAllColors()` |
| `ca_palette_v` | View | `findPaletteByName()` |

---

## Klassen

### `ConnectionProvider`

```java
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}
```

Liefert JDBC-Verbindungen. Das DAO ruft `getConnection()` pro Operation auf
und schließt die Verbindung via `try-with-resources`.

Kompatibel mit:
- `DriverManager` (einfache Einzelverbindung)
- UCP / HikariCP Connection Pool (gibt Verbindung korrekt zurück)

---

### `ColorAdminException`

Unchecked `RuntimeException`, die `SQLException` kapselt.
Hält SQL-Fehler aus dem UI-Code heraus; die Original-Ursache bleibt
über `getCause()` erhalten.

---

### `ColorDTO`

Unveränderliches Datenobjekt für eine Farbe aus `CA_COLOR_TAG_V`.

**Wichtige Methoden:**

| Methode | Rückgabe | Beschreibung |
|---|---|---|
| `toColor()` | `java.awt.Color` | Mit Alpha, gecacht |
| `toOpaqueColor()` | `java.awt.Color` | Alpha = 255 |
| `hasTag(String)` | `boolean` | Case-insensitive Tag-Prüfung |
| `getTags()` | `List<String>` | Unveränderliche Tag-Liste |
| `getHexRgb()` | `String` | `#RRGGBB` → für CSS/SVG |
| `getHexRgba()` | `String` | `#RRGGBBAA` → für SVG mit Alpha |
| `getHue()` | `float` | HSB Hue, normiert **0.0 – 1.0** |
| `getSaturation()` | `float` | HSB Saturation, normiert **0.0 – 1.0** |
| `getBrightness()` | `float` | HSB Brightness, normiert **0.0 – 1.0** |

**Hinweis HSB-Normierung:** Oracle speichert alle HSB-Werte als `NUMBER(5,4)` im
Bereich 0..1 — identisch zu `Color.RGBtoHSB()`. Kein Konvertierungsaufwand.

**Hinweis Hex-Format:** `getHexRgb()` → `#RRGGBB` ist direkt kompatibel mit
`Color.decode(dto.getHexRgb())`. Java's `Color.decode()` akzeptiert **kein** Alpha
in der Hex-Zeichenkette.

**Factory:**
```java
ColorDTO dto = ColorDTO.fromResultSet(rs);             // ohne Tags
ColorDTO dto = ColorDTO.fromResultSet(rs, "tags");     // mit LISTAGG-Spalte
```

---

### `PaletteDTO`

Palette mit geordneter `List<ColorDTO>`.

**Wichtigste Methode:**

```java
ColorDTO c = palette.colorAt(0.75);   // t ∈ [0.0 .. 1.0], diskrete Auswahl
Color awtC = c.toColor();
```

Ideal für Heatmaps, Höhenstufenkarten und alle Fälle, wo ein numerischer
Wert auf eine Farbe gemappt werden soll.

```java
List<Color> swingColors = palette.toAwtColors();   // alle Farben als AWT-Liste
```

---

### `GeomColorDTO`

Geometrie-Farbzuordnung aus `CA_GEOM_COLOR`.

Verbindet `layerName` + `featureId` mit einer `colorId` und einem optionalen
Gültigkeitszeitraum (`validFrom` / `validTo` als `LocalDate`).

---

### `ColorAdminDAO`

Haupt-DAO. Alle Methoden werfen `ColorAdminException` (unchecked).

#### Konstruktoren

```java
// Pool / eigener Provider:
new ColorAdminDAO(connectionProvider)

// Einfach, direkt (DriverManager):
new ColorAdminDAO("jdbc:oracle:thin:@localhost:1521/FREEPDB1", "schema", "pwd")
```

#### Methoden — Übersicht

**Farben lesen:**

| Methode | Beschreibung |
|---|---|
| `findColorById(int)` | Einzelfarbe nach PK (mit Tags) |
| `findColorByName(String)` | Einzelfarbe nach Name (mit Tags) |
| `findAllColors()` | Alle Farben, sortiert nach Name |
| `findColorsByTag(String)` | Alle Farben mit einem bestimmten Tag |

**Paletten:**

| Methode | Beschreibung |
|---|---|
| `findPaletteByName(String)` | Palette + geordnete Farbliste |

**Geometrie-Zuordnung:**

| Methode | Beschreibung |
|---|---|
| `findColorForGeometry(layer, feature)` | Aktuell gültige Farbe für ein Feature |
| `loadLayerColorMap(layer)` | `Map<featureId, Color>` — ganzer Layer in einem Query |
| `assignColorToGeometry(...)` | Feature einfärben (mit/ohne Gültigkeitszeitraum) |

**Hilfsmethoden:**

| Methode | Beschreibung |
|---|---|
| `nearestColor(r, g, b, palette)` | Ähnlichste Farbe via eukl. RGB-Abstand (reines SQL) |
| `insertColor(name, Color)` | Neue Farbe anlegen (HSB wird aus RGB berechnet) |

---

## Nutzungsbeispiele

### Einfachster Start

```java
ColorAdminDAO dao = new ColorAdminDAO(
    "jdbc:oracle:thin:@localhost:1521/FREEPDB1",
    "mein_schema", "passwort"
);

// Farbe als AWT-Color
Color c = dao.findColorByName("ForestGreen").toColor();
graphics.setColor(c);
```

### Layer-Rendering (Batch)

```java
// Alle Feature-Farben eines Layers in einem Query laden
Map<String, Color> colorMap = dao.loadLayerColorMap("STADTTEILE_KOELN");

// Im paintComponent:
Color fill = colorMap.getOrDefault(featureId, Color.LIGHT_GRAY);
g2.setColor(fill);
g2.fill(shape);
```

### Heatmap-Palette

```java
PaletteDTO viridis = dao.findPaletteByName("Viridis");

// Wert 0.0..1.0 auf Farbe mappen (z.B. normierter Messwert)
double normValue = (messwert - min) / (max - min);
Color c = viridis.colorAt(normValue).toColor();
```

### Feature einfärben

```java
// Unbegrenzt gültig ab heute
dao.assignColorToGeometry("STADTTEILE_KOELN", "ALTSTADT",
    dao.findColorByName("SteelBlue").getColorId());

// Mit Gültigkeitszeitraum (z.B. Saisonfarben)
dao.assignColorToGeometry("VEGETATION", "WALD_NORD",
    dao.findColorByName("ForestGreen").getColorId(),
    LocalDate.of(2025, 4, 1),
    LocalDate.of(2025, 10, 31));
```

### Mit Connection Pool (HikariCP)

```java
HikariDataSource ds = new HikariDataSource(hikariConfig);
ColorAdminDAO dao = new ColorAdminDAO(() -> ds.getConnection());
```

### Fehlerbehandlung

```java
try {
    ColorDTO c = dao.findColorByName("UnbekannterName");
    if (c == null) {
        // Farbe nicht vorhanden
    }
} catch (ColorAdminException e) {
    // e.getCause() → ursprüngliche SQLException
    logger.severe("Farb-Zugriff fehlgeschlagen: " + e.getMessage());
}
```

---

## Design-Entscheidungen

### Kein Virtual-Column für Hex-Werte

Oracle's Virtual-Column-Engine berechnet zur DDL-Zeit worst-case-Längen
konservativ — `LPAD(TO_CHAR(r,'X'), 2, '0')` kann dabei als länger als 2
eingestuft werden, obwohl `r BETWEEN 0 AND 255` per CHECK-Constraint garantiert ist.

**Lösung:** Hex-Berechnung ins PL/SQL-Package `CA_HEX_UTIL` ausgelagert,
das in den Views aufgerufen wird. Die Tabelle `CA_COLOR` enthält nur reine
Datenspalten (r, g, b, alpha, hue, saturation, brightness).

### HSB 0..1 statt 0..360

Oracle: `NUMBER(5,4)` → 0.0000 .. 1.0000  
Java: `Color.RGBtoHSB()` → float-Array `[0..1, 0..1, 0..1]`

Direkter Roundtrip ohne Konvertierung. `insertColor()` ruft intern
`Color.RGBtoHSB()` auf und schreibt die Werte 1:1 in die DB.

### `loadLayerColorMap()` statt N einzelner Queries

Beim Rendering eines Spatial-Layers mit vielen Features ist ein
Batch-Query (`WHERE layer_name = ?`) deutlich effizienter als N
Einzelabfragen. Die zurückgegebene `HashMap` ermöglicht O(1)-Lookup
im `paintComponent`.

### `nearestColor()` als reines SQL

Der euklidische RGB-Abstand `POWER(r-?,2) + POWER(g-?,2) + POWER(b-?,2)`
läuft vollständig in Oracle — kein Roundtrip aller Farben nach Java.
Bei Bedarf kann dieser durch Delta-E (CIELAB) im PL/SQL-Package
`CA_COLOR_UTIL` ersetzt werden.

### `MERGE` statt `INSERT` für Tag-Zuordnungen

Die Stammdaten-Skripte nutzen `MERGE INTO ca_color_tag ... WHEN NOT MATCHED THEN INSERT`,
damit die Skripte idempotent sind (mehrfaches Ausführen schadet nicht) und
keine `ORA-01427`-Fehler durch doppelte Farbnamen aus Testdaten entstehen.

---

## Datenbankschema (Kurzreferenz)

```
CA_COLOR          color_id, color_name, r, g, b, alpha, hue, saturation, brightness
CA_TAG            tag_id, tag_name, description
CA_COLOR_TAG      color_id ⟶ CA_COLOR, tag_id ⟶ CA_TAG          [N:M]
CA_PALETTE        palette_id, palette_name, description
CA_PALETTE_COLOR  palette_id ⟶ CA_PALETTE, color_id ⟶ CA_COLOR  [N:M, sort_order]
CA_GEOM_COLOR     geom_color_id, layer_name, feature_id, color_id, valid_from, valid_to

CA_COLORS_V       Flat-View auf CA_COLOR (ohne Tags)
CA_COLOR_TAG_V    CA_COLOR + Tags als LISTAGG-String ("warm,terrain,green")
CA_PALETTE_V      CA_PALETTE + geordnete Farben
```

---

## Erweiterungsideen

| Idee | Aufwand | Nutzen |
|---|---|---|
| `findColorsByTags(List<String>)` — Mehrfach-Tag-Filter | gering | hoch |
| Delta-E (CIELAB) in `nearestColor()` via PL/SQL-Package | mittel | hoch |
| `ColorCache` — In-Memory-Cache für häufig gelesene Paletten | gering | mittel |
| `insertTag()` / `assignTag()` — Tags schreibend verwalten | gering | mittel |
| XML/JSON-Export einer Palette (für Java-Swing-ColorChooser) | mittel | mittel |
| APEX-Integration: REST-Endpoint über `CA_COLOR_TAG_V` | mittel | hoch |

---

## Dateistruktur im Projekt

```
proj001-lib/
└── src/
    └── com/
        └── dan/
            └── proj001/
                └── dal/
                    └── color/
                        ├── README.md                 ← diese Datei
                        ├── ConnectionProvider.java
                        ├── ColorAdminException.java
                        ├── ColorDTO.java
                        ├── PaletteDTO.java
                        ├── GeomColorDTO.java
                        └── ColorAdminDAO.java
```

---

*Proj001 · com.dan · Stand: 2025*
