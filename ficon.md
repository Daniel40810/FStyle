# FIcon — F-Style-Icon-System (`com.dan.ficons`)

Vollständig **programmatisch gemalte** Glyphs (kein PNG-Asset) im ReagenzglasBar-Look:
Türkis→Weinrot-Verlauf, Glasrand, heller Glanzstreifen. Palette-tauglich (BeanInfo, Enum-Dropdown).

## Architektur

```
FIcon (Interface: paintGlyph)
  └─ FIconType (Enum, Standard-Bibliothek der Glyphs)
FIconComponent (JComponent: animiertes, klickbares Icon; trägt ein FIcon)
FIconPaint (Utility: Farben + Mal-Helfer)
FIconSize (Enum: 16/24/32/48)
FIconButtonStyler (Preset-Styler für FIconComponent)
FIconComponentBeanInfo (NetBeans-Palette: gemalte Icons + PropertyDescriptors)
```

**Trennung:** Ein `FIcon` malt **nur das Symbol** (0,0..dim,dim). Hover-Glow, Skalierung,
Puls macht ausschließlich `FIconComponent` — so bleiben Glyphs wiederverwendbar
(z. B. statisch gerendert für BeanInfo-Palette-Icons).

---

## FIcon (Interface)

```java
void paintGlyph(Graphics2D g2, int dim);          // malt Symbol in [0,0 .. dim,dim]
default BufferedImage toImage(int dim);            // rendert in frisches ARGB-Bild
default BufferedImage toImage(FIconSize size);
```
Eigene Symbole = dieses Interface implementieren. Antialiasing ist beim Aufruf schon gesetzt.

## FIconType (Enum implements FIcon) — Standard-Glyphs

| Konstante | Label (deutsch) | Motiv |
|---|---|---|
| `ADD` | Hinzufügen | Kreis mit Plus |
| `DELETE` | Löschen | Mülleimer |
| `SAVE` | Speichern | Diskette |
| `EDIT` | Bearbeiten | Stift (45° rotiert) |
| `SEARCH` | Suchen | Lupe |
| `REFRESH` | Aktualisieren | Kreispfeil |
| `SETTINGS` | Einstellungen | Zahnrad |
| `DATABASE` | Datenbank | Disk-Stapel |
| `GEO` | Geo / Karte | Globus mit Gitter |
| `LOCATION` | Standort | Pin |
| `CLOSE` | Schließen | Weinroter Kreis mit X |
| `MENU` | Menü | 3 Balken |
| `DOWNLOAD` | Download | Pfeil ↓ + Ablage-U |
| `UPLOAD` | Upload | Pfeil ↑ + Ablage-U |
| `MINIMIZE` | Minimieren | Balken (FFrame-Taskbar) |
| `MAXIMIZE` | Maximieren | Fenster-Box (FFrame-Taskbar) |
| `RESTORE` | Wiederherstellen | Doppel-Fenster (FFrame-Taskbar) |
| `CAT` | Katze | Katzenkopf (App-Logo) |
| `FOLDER` | Ordner | Ordner mit Reiter |
| `FILE` | Datei | Blatt mit Eselsohr und Zeilen |
| `DRIVE` | Laufwerk | Flaches Gehäuse mit Anzeige-LED und Lüftungsschlitzen |
| `HOME` | Benutzerordner | Haus mit Tür |

API:
```java
String getLabel();                       // deutscher Anzeigename (Tooltips)
static FIconType find(String name);      // case-insensitiv per name(); null wenn unbekannt
```

Als Enum direkt Palette-tauglich: `FIconComponent.setType(...)` erscheint in NetBeans als Dropdown.

---

## FIconComponent (extends JComponent) — animiertes, klickbares Icon

Ein einziger 16-ms-Timer mit exponentiellem Easing treibt drei Effekte:
- **Hover-Glow**: Türkis-Halo, per `Area`-Ring geclippt (überdeckt das Symbol nicht)
- **Press-Feedback**: kurzes Einsinken (Skalierung < 1)
- **Aktivierungs-Puls**: bei `active == true` pulsiert der Glow dauerhaft (Toggle-/Toolbar-Icon)

**Konstruktoren:** `FIconComponent()` (Default SETTINGS), `FIconComponent(FIconType type)`

**Action-API (klickbar wie Button):**
```java
void addActionListener(ActionListener l);
void removeActionListener(ActionListener l);
```

**Bean-Properties (Getter/Setter, repaint-auslösend):**

| Property | Typ | Default | Bedeutung |
|---|---|---|---|
| `icon` | FIcon | SETTINGS | freies Glyph (auch eigene FIcon-Impl.) |
| `type` | FIconType | SETTINGS | Symbol aus der Standard-Bibliothek |
| `glowColor` | Color | Türkis 0x00B5AD | Hover-Glow |
| `activeGlowColor` | Color | Türkis | Glow im Aktiv-Zustand |
| `hoverGlowEnabled` | boolean | true | |
| `pressEnabled` | boolean | true | |
| `active` | boolean | false | dauerhafter Puls |
| `animated` | boolean | true | Puls animiert vs. statisch |
| `iconGap` | int | 7 | Rand fürs Glow (px) |
| `glowLayers` | int | 6 | Glow-Weichheit (min 2) |
| `maxGlowAlpha` | float | 120 | Spitzen-Deckkraft 0..255 |
| `hoverLift` | float | 0.07 | Skalierungs-Plus bei Hover (0..0.5) |
| `pressSink` | float | 0.06 | Skalierungs-Minus bei Press (0..0.5) |
| `easeIn` / `easeOut` | double | 0.22 / 0.16 | Hover-Easing (0.02..1.0) |
| `pulseSpeed` | double | 0.09 | Puls-Geschwindigkeit (0.01..0.5) |

Default-`preferredSize`: 32×32. Hand-Cursor. `setEnabled(false)` → 40 % Alpha, keine Events.

---

## FIconPaint (Utility, final, nicht instanziierbar)

**Farbidentität (public static final Color):**

| Konstante | Wert | Nutzung |
|---|---|---|
| `TURQUOISE` | 0x00B5AD | Primärfarbe |
| `WINE_RED` | 0x8B0024 | Akzent |
| `GLASS_RIM` | (140,200,255,150) | Glasrand |
| `GLASS_BODY` | (180,220,255,40) | Glasfläche |
| `HIGHLIGHT` | (255,255,255,150) | Glanz |
| `INK` | 0xEAFBFF | helle "Tinte" (Striche) |
| `DARK_HOLE` | 0x121820 | Aussparungen |

**Helfer:**
```java
static void hints(Graphics2D g2);                       // AA + STROKE_PURE + QUALITY
static Paint liquid(float x, float y, float w, float h);          // vertikal Türkis→Wein
static Paint liquidDiagonal(float x1, float y1, float x2, float y2);
static void rim(Graphics2D g2, Shape s, float stroke);            // Glasrand um Form
static void shine(Graphics2D g2, float x, float y, float w, float h); // Glanzstreifen (Aufrufer clippt!)
static BufferedImage render(FIcon icon, int dim);                 // Glyph → ARGB-Bild
static Color alpha(Color c, int a);                                // Farbe mit anderem Alpha
```

## FIconSize (Enum)

`SIZE_16(16)`, `SIZE_24(24)`, `SIZE_32(32)`, `SIZE_48(48)`
- `public final int px`, `int getPx()`
- `static FIconSize nearest(int px)` — nächstliegende Standardgröße

## FIconButtonStyler — Preset-Styler (Model/Enum/Styler-Trennung)

Public Felder: `glowColor`, `activeGlowColor` (Weinrot), `iconSize` (30), `iconGap` (7),
`maxGlowAlpha` (120), `hoverGlow` (true), `press` (true).

```java
void apply(FIconComponent c);            // Preset auf Komponente anwenden
FIconComponent build(FIconType type);    // erzeugen + stylen in einem Zug

static FIconButtonStyler toolbar();      // Türkis-Standard
static FIconButtonStyler menu();         // kompakt (22px, dezenter Glow)
static FIconButtonStyler accent();       // groß (40px), Weinrot-Glow
```

## FIconComponentBeanInfo (extends SimpleBeanInfo)

- `getIcon(kind)` — 16×16 / 32×32 vollständig gemalt (Glas-Hintergrund + GEO-Glyph)
- `getPropertyDescriptors()` — `type` ("Symbol"), `active` ("Aktiv (Puls)"),
  `glowColor`, `hoverGlowEnabled`, `animated`

---

## Typische Patterns

**Toolbar-Icon mit Aktion:**
```java
FIconComponent btn = FIconButtonStyler.toolbar().build(FIconType.REFRESH);
btn.addActionListener(e -> reload());
```

**Eigenes Glyph:**
```java
FIcon custom = (g2, dim) -> {
    g2.setPaint(FIconPaint.liquid(0, 0, dim, dim));
    g2.fillOval(0, 0, dim, dim);
    FIconPaint.rim(g2, new Ellipse2D.Float(0, 0, dim, dim), dim * 0.05f);
};
iconComponent.setIcon(custom);
```

**Neues Enum-Glyph ergänzen** (Muster jeder Konstante):
```java
NEU("Anzeigename") {
    public void paintGlyph(Graphics2D g2, int dim) {
        float d = dim, pad = d * 0.12f, sz = d - 2 * pad;
        Shape form = ...;
        g2.setPaint(liquid(pad, pad, sz, sz));   // 1) Füllung
        g2.fill(form);
        clipShine(g2, form, pad, pad, sz, sz);   // 2) Glanz (privater Helfer im Enum)
        rim(g2, form, Math.max(1f, d * 0.045f)); // 3) Glasrand
        // 4) Details mit INK / DARK_HOLE / WINE_RED
    }
},
```

**Statisches Bild (z. B. für BeanInfo):**
```java
BufferedImage img = FIconType.DATABASE.toImage(FIconSize.SIZE_32);
```
