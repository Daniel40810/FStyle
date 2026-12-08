# FTheme — zentrale Stil-Registry (`com.dan.fstyle`)

**Eine Stelle** für Farben, Typografie, Animations- und Geometrie-Defaults der gesamten
`com.dan`-Komponentenbibliothek. Komponenten/Styler lesen ihre Defaults hier; ein
`ThemeListener` erlaubt Live-Umschalten zur Laufzeit.

## Architektur

```
FTheme (Singleton)
  ├─ Farbpalette (14 Farben + glassFillAlpha)
  ├─ FTypography  (Familie + Fallback-Kette, Größe/Stil je FFontRole, Font-Cache)
  ├─ FAnimationConfig (Easing-Geschwindigkeiten, Timer-Takt)
  ├─ FGeometryConfig  (Padding, Eckenradius, Strichbreiten)
  └─ ThemeListener-Liste (CopyOnWriteArrayList)

FThemePreset (Enum: komplette Paletten)
FFontRole    (Enum: semantische Schrift-Rollen)
FColors      (Utility: withAlpha, blend, lighten, hex …)
FComponentStyler (wendet Theme extern auf Komponenten an; Weak-Listener-Binding)
```

---

## FTheme (Singleton)

```java
FTheme t = FTheme.getInstance();                 // synchronisiert
t.applyPreset(FThemePreset.MIDNIGHT_BLUE);       // ganze Palette + Schrift (eine Notify)
t.setPrimary(new Color(0x00, 0xC8, 0xB0));       // einzelne Farbe überschreiben
Font f = t.getFont(FFontRole.TITLE);             // Schrift per Rolle
t.reset();                                       // alles auf LABORATORY_DARK zurück
```

**Farb-Properties (je Getter + Setter, Setter benachrichtigt Listener):**

| Property | Bedeutung |
|---|---|
| `background` | App-Hintergrund |
| `surface` | Karten/Panels |
| `primary` | Primärfarbe (Türkis im Standard) |
| `accent` | Akzent (Weinrot im Standard) |
| `text` / `textMuted` | Text / gedämpfter Text |
| `selectionBackground` / `selectionForeground` | Auswahl |
| `glassRim` / `glassBody` / `glassHighlight` | Glas-Optik |
| `shadow` | Schatten |
| `ripple` | Ripple-Effekt |
| `glow` | Hover-Glow |

Zusätzlich:
- `float glassFillAlpha` (0..255, Default 70) — Max-Deckkraft der Glas-Füllfläche
- `boolean darkMode` (Default true)
- `FThemePreset getCurrentPreset()`

**Delegierte Configs:**
```java
FTypography      getTypography()      / setTypography(...)
FAnimationConfig getAnimationConfig() / setAnimationConfig(...)
FGeometryConfig  getGeometryConfig()  / setGeometryConfig(...)
Font getFont(FFontRole role);          // Kurzweg
void setFontFamily(String family);     // Kurzweg mit Notify
```

**Listener:**
```java
public interface ThemeListener { void themeChanged(FTheme theme); }
void addThemeListener(ThemeListener l);     // addIfAbsent
void removeThemeListener(ThemeListener l);
void refresh();   // manuelles Notify — nötig nach In-place-Änderung geholter Configs!
```

> **Wichtig:** Wer `getAnimationConfig()` holt und Felder direkt ändert, muss danach
> `theme.refresh()` aufrufen, damit gebundene Komponenten aktualisiert werden.

---

## FThemePreset (Enum) — komplette Paletten

| Konstante | Anzeigename | Charakter |
|---|---|---|
| `LABORATORY_DARK` | Labor Dark (Standard) | Türkis 0x00B5AD + Weinrot 0x8B0024 auf 0x12141E |
| `MIDNIGHT_BLUE` | Mitternachtsblau | Blau 0x1E7AFF + Orange 0xFF6B00 |
| `NEON_CYBERPUNK` | Neon-Cyberpunk | Magenta 0xFF2BD6 + Cyan 0x16F2E6 |

Jedes Preset trägt die volle Palette (background, surface, primary, accent, text, textMuted,
selection*, glass*, shadow, ripple, glow) + `fontFamily` ("Segoe UI").
API: `String getDisplayName()`, `toString()` = displayName (Combo-tauglich).

## FFontRole (Enum) — semantische Schrift-Rollen

`CAPTION` (11, plain) · `BODY` (13, plain) · `LABEL` (13, plain) · `BUTTON` (13, **bold**) ·
`TITLE` (16, **bold**) · `HEADING` (20, **bold**) · `DISPLAY` (28, **bold**)

Komponenten fragen Rollen, keine Pixelgrößen: `theme.getFont(FFontRole.LABEL)`.

## FTypography

Familien-Fallback-Kette gegen real installierte Schriften aufgelöst
(Default: Segoe UI → Inter → Roboto → Open Sans → Noto Sans → DejaVu Sans → Liberation Sans → SansSerif).

```java
Font getFont(FFontRole role);                 // gecacht
Font getFont(FFontRole role, int extraStyle); // Stil ODER-verknüpft
String getFontFamily() / setFontFamily(String);
String[] getFallbackChain() / setFallbackChain(String[]);
String getResolvedFamily();                   // tatsächlich verfügbare Familie
float getSize(FFontRole) / setSize(FFontRole, float);
int getStyle(FFontRole) / setStyle(FFontRole, int);
float getTracking() / setTracking(float);     // Laufweite, sinnvoll -0.02..0.12
void scaleAll(float factor);                  // HiDPI/Accessibility
```

## FAnimationConfig — Easing-Parameter (public Felder!)

Easing-Idiom der Bibliothek: `progress += (target - progress) * speed`, ein 16-ms-Timer.

| Feld | Default | Bedeutung |
|---|---|---|
| `hoverEaseIn` | 0.18 | Einblenden |
| `hoverEaseOut` | 0.14 | Ausblenden |
| `rippleSpeed` | 0.14 | Ripple-Ausbreitung |
| `rippleFade` | 0.045 | Ripple-Alpha-Abbau/Frame |
| `overshoot` | 0.10 | Überschwingen (Charts), 0..0.30 |
| `settleThreshold` | 0.004 | Einrasten auf target |
| `timerIntervalMs` | 16 | ~60 fps |

Factories: `defaults()`, `fast()`, `slow()`, `reducedMotion()` (sofortige Übergänge, overshoot 0).
`copy()` = tiefe Kopie.

## FGeometryConfig — Geometrie (public Felder!)

| Feld | Default | compact() | spacious() |
|---|---|---|---|
| `padX` | 12 | 8 | 16 |
| `padY` | 7 | 4 | 10 |
| `arc` | 16 | 12 | 20 |
| `rimStrokeWidth` | 1.6f | 1.2f | 2.0f |
| `accentHeight` | 3 | 2 | 4 |
| `shadowOffset` | 4 | 3 | 5 |

Factories: `defaults()`, `compact()` (Tabellen/Toolbars), `spacious()` (Karten/Dialoge). `copy()`.

## FColors (Utility, final)

```java
static Color withAlpha(Color c, int a);        // absolutes Alpha 0..255
static Color withAlpha(Color c, float a01);    // relatives Alpha 0..1
static Color scaleAlpha(Color c, float factor);
static Color blend(Color a, Color b, float t); // linear inkl. Alpha
static Color lighten(Color c, float amt);      // Richtung Weiß, Alpha bleibt
static Color darken(Color c, float amt);       // Richtung Schwarz
static Color hex(String hex);                  // "#RRGGBB" oder "#AARRGGBB" (# optional)
static String toHex(Color c);                  // "#AARRGGBB"
```

## FComponentStyler (Utility, final)

Wendet das Theme **extern** auf Komponenten an (Styler-Prinzip, Komponenten bleiben unverändert):

```java
static void styleLabel(FLabel label);          // einmalig: aktueller Theme-Zustand
static FTheme.ThemeListener bindLabel(FLabel); // live: Weak-Listener, meldet sich selbst ab
                                               // (GC-sicher, kein Leak durch den Singleton)
static void applyText(JComponent c, FFontRole role);   // Font + Foreground aus Theme
static void applyBackground(JComponent c);              // opak + Theme-Background
static Color accentTint(float alpha01);                 // getönte Primärfarbe (Hover-Tint)
```

`styleLabel` überträgt: liquidColorTop/Bottom (primary/accent), foreground, hoverTextColor,
shadow, glassRim/Body/Highlight, ripple, bgAlpha, Font (LABEL-Rolle), Easing (aus
AnimationConfig), Geometrie (padX/padY/arc/rimStrokeWidth/accentHeight).

---

## Typische Patterns

**Theme global umschalten (z. B. im Einstellungs-Dialog):**
```java
FTheme.getInstance().applyPreset(FThemePreset.NEON_CYBERPUNK);
// alle per bindLabel/addThemeListener gebundenen Komponenten stylen sich neu
```

**Komponente live an Theme binden:**
```java
FLabel title = new FLabel("Dashboard");
FComponentStyler.bindLabel(title);   // stylt sofort + bei jedem Theme-Wechsel
```

**Config in-place ändern:**
```java
FTheme t = FTheme.getInstance();
t.getAnimationConfig().hoverEaseIn = 0.3;
t.refresh();                          // nicht vergessen!
```

**Eigene Komponente Theme-aware machen:**
```java
FTheme.getInstance().addThemeListener(theme -> {
    setBackground(theme.getSurface());
    setForeground(theme.getText());
    repaint();
});
```
