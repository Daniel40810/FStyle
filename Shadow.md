# FShadow — Shadow.md

> **FShadow** — Ein wiederverwendbarer, cache-beschleunigter Schatten-Renderer im "ReagenzglasBar"-Stil für Java Swing (Java 8+, keine externen Abhängigkeiten).

---

## Inhaltsverzeichnis
1. [Übersicht](#übersicht)
2. [Kern-Klassen & Enums](#kern-klassen--enums)
3. [Konfiguration (Properties)](#konfiguration-properties)
4. [Paint-API](#paint-api)
5. [Animation & Hover-Effekte](#animation--hover-effekte)
4. [Caching & Performance](#caching--performance)
5. [BeanInfo / IDE-Integration](#beaninfo--ide-integration)
6. [Verwendungs-Beispiele](#verwendungs-beispiele)
7. [Best Practices & Tipps](#best-practices--tipps)
8. [Migration & Integration in andere Projekte](#migration--integration-in-andere-projekte)

---

## Übersicht

`FShadow` ist **keine Swing-Komponente** (kein `JComponent`), sondern ein **eigenständiges Hilfsobjekt**. Man konfiguriert es einmal und ruft dann in beliebig vielen `paintComponent(Graphics)`-Methoden eine der `paint(...)`-Überladungen auf. Damit lässt sich **ein und dieselbe Schatten-Konfiguration** über ein ganzes Komponenten-Set hinweg wiederverwenden (DRY-Prinzip).

**Features auf einen Blick**
- 4 Schatten-Stile: `SOFT` (weich, Gauss), `HARD` (hart, Versatz), `GLOW` (farbiger Aura-Glow), `INNER` (Innenschatten)
- 4 Masken-Formen: `RECT`, `ROUNDED`, `OVAL`, `AUTO` (übernimmt die Form einer übergebenen `Shape`)
- 8 Kompass-Richtungen + `CENTER` (allseitig)
- Interner **Blur-Cache** (nur Neuberechnung bei Parameter-Änderung)
- **Animation-System** (Hover-Puls, Entry-Reveal, Exit-Fade) mit 16 ms Timer + Easing
- Java-Bean-kompatibel (Getter/Setter + `FShadowBeanInfo` für NetBeans/IntelliJ Property-Sheet)
- Java 8+, **null-Abhängigkeiten**, ~300 Zeilen Kern-Code

---

## Kern-Klassen & Enums

| Klasse / Enum | Paket | Zweck |
|---------------|-------|-------|
| `FShadow` | `com.dan.fshadow` | Haupt-Renderer (Konfiguration + Paint + Animation + Cache) |
| `ShadowStyle` | `com.dan.fshadow` | Enum: `SOFT`, `HARD`, `GLOW`, `INNER` |
| `ShadowShape` | `com.dan.fshadow` | Enum: `RECT`, `ROUNDED`, `OVAL`, `AUTO` |
| `ShadowDirection` | `com.dan.fshadow` | Enum: `CENTER`, `N`, `NE`, `E`, `SE`, `S`, `SW`, `W`, `NW` (+ `rotate(steps)`) |
| `FShadowBeanInfo` | `com.dan.fshadow` | BeanInfo für IDE-Property-Sheets (Icons, Tooltips) |
| `FShadowDemo` | `com.dan.fshadow` | Demo-Anwendung (4 Demo-Komponenten) |

---

### ShadowStyle
```java
public enum ShadowStyle {
    SOFT,   // klassischer weicher Drop-Shadow (Gauss-Blur), Standard
    HARD,   // harter, scharf umrissener Versatz-Schatten ohne Blur
    GLOW,   // farbiger Schein, strahlt zentriert nach außen (shadowColor = Leuchtfarbe), Richtung wird ignoriert
    INNER   // Innenschatten: Schatten liegt *innerhalb* der Form, erzeugt eingesenkten Eindruck
}
```

### ShadowShape
```java
public enum ShadowShape {
    RECT,      // rechteckige Maske
    ROUNDED,   // abgerundetes Rechteck (Radius = FShadow.arc)
    OVAL,      // ovale/elliptische Maske, füllt Bounding-Box
    AUTO       // übernimmt Form der übergebenen Shape; bei Bounding-Box-Aufruf wie ROUNDED
}
```

### ShadowDirection
```java
public enum ShadowDirection {
    CENTER(0, 0), N(0,-1), S(0,1), E(1,0), W(-1,0),
    NE(1,-1), NW(-1,-1), SE(1,1), SW(-1,1);

    public int getDx();           // -1, 0, +1
    public int getDy();           // -1, 0, +1
    public ShadowDirection rotate(int steps); // 45°-Schritte im Uhrzeigersinn, CENTER bleibt
}
```
Der tatsächliche Pixel-Versatz = `direction.dx/dy * size * spread`.

---

## Konfiguration (Properties)

Alle Felder sind **public** *und* via JavaBean-Getter/Setter erreichbar. Änderungen an relevanten Feldern invalidieren den internen Blur-Cache automatisch (`invalidateCache()`).

| Property | Typ | Default | Beschreibung | Cache-Invalidierung |
|----------|-----|---------|--------------|---------------------|
| `shadowColor` | `Color` | `Color.BLACK` | Schattenfarbe; bei `GLOW` = Leuchtfarbe (z.B. `new Color(0x00B5AD)`) | ✅ |
| `size` | `int` | `10` | Weichheit / Ausdehnung in Pixeln (≥0) | ✅ |
| `opacity` | `float` | `0.45f` | Grund-Deckkraft 0..1 | ✅ |
| `arc` | `int` | `18` | Eckenradius für `ROUNDED` / `AUTO` (≥0) | ✅ |
| `style` | `ShadowStyle` | `SOFT` | Schatten-Stil | ✅ |
| `shape` | `ShadowShape` | `AUTO` | Maskenform bei Bounding-Box-Paint | ✅ |
| `direction` | `ShadowDirection` | `SE` | Wurfrichtung | ❌ (nur Draw-Offset) |
| `spread` | `float` | `0.6f` | Relativer Richtungs-Versatz 0..1 (0 = zentriert, 1 = voller size-Versatz) | ❌ |

### Konfigurations-Beispiel
```java
FShadow shadow = new FShadow();
shadow.setStyle(ShadowStyle.SOFT);
shadow.setShape(ShadowShape.ROUNDED);
shadow.setDirection(ShadowDirection.SE);
shadow.setSize(16);
shadow.setOpacity(0.40f);
shadow.setArc(26);
shadow.setShadowColor(Color.BLACK);
shadow.setSpread(0.6f);
```

**Konvenienz-Konstruktor:**
```java
new FShadow(ShadowStyle.SOFT, 12, 0.45f);
```

---

## Paint-API

### 1. `paint(Graphics2D g2, Shape shape)` — **Empfohlene Variante**
Zeichnet den Schatten unter eine beliebige `Shape`. Die Maske entsteht **direkt aus der Form** → **kein Bleeding**, ideal für `CurvedLine`, `GeneralPath`, beliebige Custom-Shapes.

```java
@Override
protected void paintComponent(Graphics g) {
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);

    Shape body = new RoundRectangle2D.Float(10, 10, getWidth()-20, getHeight()-20, 24, 24);

    shadow.paint(g2, body);          // 1. Schatten zeichnen
    g2.setColor(getBackground());
    g2.fill(body);                    // 2. Inhalt zeichnen
    g2.dispose();
}
```

### 2. `paint(Graphics2D g2, int x, int y, int w, int h)` — Bounding-Box-Variante
Verwendet `shape`-Property (`RECT`, `ROUNDED`, `OVAL`, `AUTO`). Bei `AUTO` verhält es sich wie `ROUNDED` mit `arc`.

```java
shadow.paint(g2, 10, 10, getWidth()-20, getHeight()-20);
```

### Wichtige Hinweise
- `Graphics2D` wird **nicht** gedisposed → Caller verantwortet `g2.dispose()`.
- Schatten wird **unter** der Form gezeichnet → Caller malt Form **nach** `shadow.paint()`.
- `INNER`-Schatten: wird **in** die Form gezeichnet (Caller malt Form **vorher**, dann `inner.paint()`, dann optional Border).

---

## Animation & Hover-Effekte

Das Animationssystem ist **opt-in** (`animated = true`). Es nutzt einen internen `javax.swing.Timer` (16 ms ≈ 60 FPS) mit Easing:  
`progress += (target - progress) * speed`.

### Eigenschaften

| Property | Typ | Default | Beschreibung |
|----------|-----|---------|--------------|
| `animated` | `boolean` | `false` | Master-Switch für Animationen |
| `animationSpeed` | `float` | `0.18f` | Easing-Geschwindigkeit pro Frame (0..1) |
| `pulseStrength` | `float` | `0.25f` | Zusätzliche Opazität beim Hover-Puls (additiv) |
| `pulseSizeFactor` | `float` | `0.35f` | Relativer Größen-Zuwachs beim Hover-Puls (0..1) |
| `overshootFactor` | `double` | `0.12` | Überschwingen beim Entry-Reveal (0..0.3) |

### API

| Methode | Zweck |
|---------|-------|
| `setAnimated(boolean)` | Animation global an/aus |
| `attach(Component target)` | Ziel-Komponente für `repaint()` während Animation registrieren |
| `hoverIn()` | Hover-Puls starten (von außen aufrufen, z.B. `mouseEntered`) |
| `hoverOut()` | Hover-Puls beenden (`mouseExited`) |
| `entryReveal()` | Entry-Reveal starten (z.B. beim ersten Anzeigen) |
| `exitReveal(Runnable onDone)` | Exit-Fade starten, Callback bei Ende |
| `getAnimState()` | Liefert `AnimState`: `IDLE`, `HOVER_PULSE`, `ENTRY`, `EXIT` |

### Typisches Hover-Setup
```java
shadow.setAnimated(true);
shadow.attach(this);  // this = JComponent, die repaint() erhält

addMouseListener(new MouseAdapter() {
    @Override public void mouseEntered(MouseEvent e) { shadow.hoverIn(); }
    @Override public void mouseExited(MouseEvent e)  { shadow.hoverOut(); }
});
```

### Entry-Reveal (Einblend-Animation)
```java
// Beim Hinzufügen zur UI:
shadow.entryReveal();

// Oder beim Entfernen:
shadow.exitReveal(() -> container.remove(panel));
```

---

## Caching & Performance

- **Blur-Buffer** (`BufferedImage`) wird bei erster Paint-Erstellung erzeugt und bei unveränderten Parametern wiederverwendet.
- Cache-Key basiert auf: `style`, `shape`, `size`, `opacity`, `shadowColor`, `arc`, `shape-Geometrie` (normalisiert auf Origin).
- **Invalidierung** erfolgt automatisch in allen relevanten Settern (`setStyle`, `setSize`, `setOpacity`, `setShadowColor`, `setArc`, `setShape`).
- `direction` und `spread` ändern **nur den Draw-Offset** → **keine** Cache-Invalidierung (sehr günstig).
- Wiederholtes `repaint()` ohne Parameter-Änderung = **ein `drawImage`-Call** → extrem schnell.

### Manuelle Cache-Invalidierung (falls nötig)
```java
// Öffentliche Methode existiert nicht direkt, aber alle relevanten Setter rufen invalidateCache() auf.
// Falls man internen Zustand manuell ändert:
shadow.setSize(shadow.getSize()); // Triggert Invalidation via Setter
```

---

## BeanInfo / IDE-Integration

`FShadowBeanInfo` liefert:
- **Palette-Icons** (16×16 & 32×32, im Code gemalt: Glas-Karte mit Schatten)
- **Property-Descriptions** für NetBeans/IntelliJ Property-Sheet (Tooltips)
- `FShadow` erscheint als **JavaBean** (nicht als platzierbare Palette-Komponente), z.B. als Property-Typ eines Containers.

---

## Verwendungs-Beispiele

### 1. Glas-Karte (Soft Shadow + Hover-Puls)
```java
public class GlassCard extends JComponent {
    private final FShadow shadow = new FShadow();

    GlassCard() {
        shadow.setStyle(ShadowStyle.SOFT);
        shadow.setShape(ShadowShape.ROUNDED);
        shadow.setDirection(ShadowDirection.SE);
        shadow.setSize(16);
        shadow.setOpacity(0.40f);
        shadow.setArc(26);
        shadow.setAnimated(true);
        shadow.attach(this);

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { shadow.hoverIn(); }
            @Override public void mouseExited(MouseEvent e)  { shadow.hoverOut(); }
        });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);

        int pad = 28;
        Shape body = new RoundRectangle2D.Float(pad, pad, getWidth()-pad*2, getHeight()-pad*2, 26, 26);

        shadow.paint(g2, body);                    // Schatten
        g2.setPaint(new GradientPaint(...));       // Inhalt
        g2.fill(body);
        g2.dispose();
    }
}
```

### 2. Glow-Badge (Leuchtender Rand)
```java
public class GlowBadge extends JComponent {
    private final FShadow glow = new FShadow();

    GlowBadge() {
        glow.setStyle(ShadowStyle.GLOW);
        glow.setShape(ShadowShape.ROUNDED);
        glow.setShadowColor(new Color(0x00B5AD));   // Türkis = Leuchtfarbe
        glow.setSize(22);
        glow.setOpacity(0.55f);
        glow.setArc(40);
        // GLOW ignoriert direction + spread
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);

        Shape pill = new RoundRectangle2D.Float(x, y, w, h, 40, 40);
        glow.paint(g2, pill);                       // Glow zeichnen
        g2.setColor(bgColor);
        g2.fill(pill);                              // Badge-Hintergrund
        g2.dispose();
    }
}
```

### 3. Curved Surface (Beliebige Shape, AUTO-Maske, kein Bleeding)
```java
public class CurvedSurface extends JComponent {
    private final FShadow shadow = new FShadow();

    CurvedSurface() {
        shadow.setStyle(ShadowStyle.SOFT);
        shadow.setShape(ShadowShape.AUTO);          // <-- Schlüssel: übernimmt Shape-Form
        shadow.setDirection(ShadowDirection.S);
        shadow.setSize(18);
        shadow.setOpacity(0.45f);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);

        GeneralPath p = new GeneralPath();
        // ... kubische Kurven definieren ...
        p.closePath();

        shadow.paint(g2, p);        // Maske = exakt diese Shape
        g2.setPaint(gradient);
        g2.fill(p);
        g2.dispose();
    }
}
```

### 4. Inset Field (Eingesenkter Inner Shadow)
```java
public class InsetField extends JComponent {
    private final FShadow inner = new FShadow();

    InsetField() {
        inner.setStyle(ShadowStyle.INNER);
        inner.setShape(ShadowShape.ROUNDED);
        inner.setDirection(ShadowDirection.SE);
        inner.setSize(12);
        inner.setOpacity(0.55f);
        inner.setArc(18);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);

        Shape body = new RoundRectangle2D.Float(pad, pad, w, h, 18, 18);

        g2.setColor(bgDark);
        g2.fill(body);              // 1. Hintergrund füllen
        inner.paint(g2, body);      // 2. Inner Shadow zeichnen
        g2.setColor(borderColor);
        g2.draw(body);              // 3. Border
        g2.dispose();
    }
}
```

### 5. Mehrere Komponenten, **ein** Shadow-Objekt (DRY)
```java
public class MyPanel extends JPanel {
    private final FShadow sharedShadow = new FShadow(ShadowStyle.SOFT, 12, 0.4f);

    MyPanel() {
        sharedShadow.setShape(ShadowShape.ROUNDED);
        sharedShadow.setArc(16);
        sharedShadow.setDirection(ShadowDirection.SE);
        // sharedShadow wird in mehreren Child-Komponenten verwendet
        add(new ChildA(sharedShadow));
        add(new ChildB(sharedShadow));
        add(new ChildC(sharedShadow));
    }
}

class ChildA extends JComponent {
    private final FShadow shadow;
    ChildA(FShadow shadow) { this.shadow = shadow; }
    // paintComponent nutzt shadow.paint(...)
}
```

---

## Best Practices & Tipps

| Tipp | Begründung |
|------|------------|
| **Eine Instanz pro Look**, nicht pro Komponente | Cache wird geteilt, Speicher & CPU gespart |
| `shape = AUTO` + `paint(g2, shape)` für Custom-Shapes | Verhindert Bleeding an Kurven/Kanten |
| `INNER`-Schatten: **Form zuerst füllen**, dann `inner.paint()` | Inner Shadow liegt *auf* dem Hintergrund |
| `animated = true` **nur** wo Hover/Reveal nötig | Timer läuft nur bei Bedarf |
| `attach(this)` im Konstruktor, `hoverIn/Out` in MouseListener | Saubere Trennung Rendering ↔ Event |
| `g2.dispose()` **immer** nach `create()` | Vermeidet Grafik-Ressourcen-Leaks |
| `RenderingHints.KEY_ANTIALIASING` setzen | Saubere Kanten bei RoundRect/Oval/Curves |
| `spread` für subtile Richtungs-Variation (0.3–0.7) | Natürlicherer "Lichtwinkel" |

### Häufige Fallstricke
1. **Schatten wird nicht angezeigt** → `size <= 0` oder `opacity <= 0` oder `g2` nicht `Graphics2D`.
2. **Bleeding an Kurven** → `paint(g2, x,y,w,h)` mit `shape=AUTO` statt `paint(g2, shape)` verwendet.
3. **Animation läuft nicht** → `animated=false` oder `attach(component)` vergessen.
4. **Hover flackert** → `repaint()` in `mouseEntered/Exited` **nicht** selbst aufrufen, `shadow.hoverIn/Out()` triggert intern `repaint()` auf dem attached Component.

---

## Migration & Integration in andere Projekte

### 1. Dateien kopieren
Kopiere folgende 6 Dateien in dein Projekt (Package `com.deinprojekt.shadow` oder beliebig):
```
FShadow.java
ShadowStyle.java
ShadowShape.java
ShadowDirection.java
FShadowBeanInfo.java   (optional, für IDE-Support)
FShadowDemo.java       (optional, als Referenz)
```

### 2. Package-Anpassung
Ändere `package com.dan.fshadow;` → `package com.deinprojekt.shadow;` in allen 6 Dateien.

### 3. Keine weiteren Abhängigkeiten
- Nur `java.awt.*`, `java.awt.geom.*`, `java.awt.image.*`, `javax.swing.Timer`
- Funktioniert mit **Java 8+** (getestet bis Java 21+)
- Kein Maven/Gradle-Plugin nötig

### 4. Build-System (Maven/Gradle) — optional
```xml
<!-- Maven: einfach als Source-Set hinzufügen, keine Dependency -->
```
```gradle
// Gradle: sourceSets.main.java.srcDirs += 'pfad/zu/shadow'
```

### 5. In eigener Komponente nutzen
```java
// Import anpassen
import com.deinprojekt.shadow.FShadow;
import com.deinprojekt.shadow.ShadowStyle;
import com.deinprojekt.shadow.ShadowShape;
import com.deinprojekt.shadow.ShadowDirection;

public class MeineKomponente extends JComponent {
    private final FShadow shadow = new FShadow(ShadowStyle.SOFT, 10, 0.4f);
    // ...
}
```

### 5.1. BeanInfo anpassen (optional)
In `FShadowBeanInfo`:
- `BeanDescriptor.setDisplayName("MeinShadow")`
- Icons an eigenes Branding anpassen (Code im `getIcon()` malen)

---

## API-Quick-Reference (Kurzform)

```java
// Erstellung
FShadow shadow = new FShadow();
FShadow shadow = new FShadow(ShadowStyle.SOFT, 12, 0.45f);

// Basis-Config
shadow.setStyle(ShadowStyle.SOFT | HARD | GLOW | INNER);
shadow.setShape(ShadowShape.RECT | ROUNDED | OVAL | AUTO);
shadow.setDirection(ShadowDirection.N | NE | E | SE | S | SW | W | NW | CENTER);
shadow.setShadowColor(Color c);
shadow.setSize(int px);
shadow.setOpacity(float 0..1);
shadow.setArc(int px);
shadow.setSpread(float 0..1);

// Animation
shadow.setAnimated(true);
shadow.setAnimationSpeed(0.18f);
shadow.setPulseStrength(0.25f);
shadow.setPulseSizeFactor(0.35f);
shadow.setOvershootFactor(0.12);
shadow.attach(JComponent target);
shadow.hoverIn(); shadow.hoverOut();
shadow.entryReveal(); shadow.exitReveal(Runnable onDone);
AnimState state = shadow.getAnimState();

// Paint
shadow.paint(Graphics2D g2, Shape shape);
shadow.paint(Graphics2D g2, int x, int y, int w, int h);

// Getter (alle Properties haben Getter)
shadow.getStyle(); shadow.getSize(); shadow.getOpacity(); ...
```

---

## Lizenz & Credits

- **Autor:** Dan (ReagenzglasBar-Stil)
- **Lizenz:** Frei für private & kommerzielle Projekte (MIT-ähnlich, siehe Projekt-Root)
- **Abhängigkeiten:** Keine (nur JDK)
- **Getestet:** Java 8 – 21+, Windows/macOS/Linux, HiDPI

---

## Changelog (Auszug)

| Version | Änderungen |
|---------|------------|
| 1.0 | Initiale Version: SOFT/HARD/GLOW/INNER, 4 Shapes, 8 Directions, Cache, Animation, BeanInfo |
| 1.1 | `spread`-Property, `rotate()` auf Direction, `entryReveal`/`exitReveal`, Overshoot-Factor |

---

> **Tipp:** Die Demo (`FShadowDemo.main()`) zeigt alle 4 Haupt-Anwendungsfälle in einem Fenster. Zum schnellen Ausprobieren einfach starten und mit der Maus über die Komponenten fahren.