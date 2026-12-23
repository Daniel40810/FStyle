<div align="center">

<img src="docs/images/banner.png" alt="FStyle – Custom-Swing-Komponenten im Laboratory-Dark-Look" width="100%">

<br>

![Java](https://img.shields.io/badge/Java-21-00B5AD?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Swing-1B2530?style=for-the-badge)
![NetBeans](https://img.shields.io/badge/NetBeans-Ant--Projekt-8B0024?style=for-the-badge&logo=apachenetbeanside&logoColor=white)
![Oracle](https://img.shields.io/badge/Oracle-21c%20DAL-1B2530?style=for-the-badge&logo=oracle&logoColor=white)

**FStyle** ist eine Bibliothek aus über 130 selbst gezeichneten Java-Swing-Komponenten im
„ReagenzglasBar“- bzw. **Laboratory-Dark**-Stil: dunkle Glaskörper, Türkis→Weinrot-Verläufe,
Glanzstreifen, Ripple- und Glow-Effekte. Alles ist mit `Graphics2D` gemalt und kommt ohne Bild-Assets aus.
Jede Komponente ist eine JavaBean mit `BeanInfo` und gemaltem Paletten-Icon und lässt sich so
direkt aus der **NetBeans-Palette** ins Formular ziehen.

[Galerie](#-galerie) ·
[Schnellstart](#-schnellstart) ·
[Architektur](#-architektur) ·
[Theming](#-theming) ·
[Komponenten](#-alle-komponenten) ·
[Doku](#-weiterführende-dokumentation)

</div>

---

## ✨ Highlights

<table>
<tr>
<td width="33%" valign="top">

### 🧪 Einheitlicher Look
Alle Komponenten teilen Farben, Schrift, Animationstakt und Geometrie über die zentrale
Registry **`FTheme`**. Ein Preset-Wechsel färbt zur Laufzeit die ganze Oberfläche um.

</td>
<td width="33%" valign="top">

### 📊 Datenvisualisierung
Von klassischen Balken-, Linien- und Tortendiagrammen bis zu Prisma-Charts, Partikel-Instrumenten,
Gezeitenpegeln, Schleimpilz-Netzwerken und Phong-beleuchteten 3D-Streudiagrammen.

</td>
<td width="33%" valign="top">

### 🧩 Palette-fertig
Jede Komponente hat eine `BeanInfo` mit gemalten 16×16- und 32×32-Icons und sauberen
`PropertyDescriptor`s. Einfach als JAR in die NetBeans-Palette laden.

</td>
</tr>
<tr>
<td valign="top">

### 🎞️ Animation
Ripple, Swoosh, Fade-In, Hover-Glow, Easing mit Overshoot, dazu Physik-Spielereien wie
Metaballs, Gerstner-Wellen und Pendel. Takt und Geschwindigkeiten stehen zentral in `FAnimationConfig`.

</td>
<td valign="top">

### 🗺️ Geo & 3D
Globus, Seekarten, Bathymetrie und Hafenbecken werden mit dem eingebauten Software-Rasterizer
**RayPhong** gerendert (Phong-Shading, Shadow Maps, Normal Maps). OpenGL ist nicht nötig.

</td>
<td valign="top">

### 🗄️ Datenbank-Anbindung
**FDAL** ist eine schlanke JDBC-Schicht für Oracle 21c mit Connection-Pool, Transaktionen,
Repositories, Spatial, Raster, Volltextsuche und Farbpaletten-Verwaltung.

</td>
</tr>
</table>

---

## 🖼️ Galerie

> Alle Bilder sind echte Renderings der Komponenten aus diesem Repository, aufgenommen mit
> Standard-Einstellungen bzw. den mitgelieferten Demos.

### Basis-Controls

<p align="center">
  <img src="docs/images/controls.png" alt="Buttons, Toggles, Checkboxen, Slider, Textfeld, Fortschrittsanzeigen, Nixie-Zähler und Kompass" width="90%">
</p>

<p align="center"><sub>
<code>FButton</code> · <code>FToggleButton</code> · <code>FCheckBox</code> · <code>FRadioButton</code> ·
<code>FRangeSlider</code> · <code>FSlider</code> · <code>FTextfield</code> · <code>FProgressBar</code> ·
<code>FProgressRing</code> (Ring / Donut / Segmente) · <code>FNixieCounter</code> · <code>FKompass</code>
</sub></p>

### Klassische Diagramme

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/gallery/barchart.png" alt="FBarChart" width="100%"><br><b>FBarChart</b><br><sub>Glas-Säulen mit Wertebeschriftung</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/linechart.png" alt="FLineChart" width="100%"><br><b>FLineChart</b><br><sub>Geglättete Kurven mit Flächenfüllung</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/piechart.png" alt="FPieChart" width="100%"><br><b>FPieChart</b><br><sub>Donut mit Prozent-Labels</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FRadarChart.png" alt="FRadarChart" width="100%"><br><b>FRadarChart</b><br><sub>Radar mit klickbarer Legende</sub></td>
<td align="center"><img src="docs/images/gallery/FPrismChart.png" alt="FPrismChart" width="100%"><br><b>FPrismChart</b><br><sub>Datenkategorien als Lichtspektrum</sub></td>
<td align="center"><img src="docs/images/gallery/FParticleGaugeDemo.png" alt="FParticleGauge" width="100%"><br><b>FParticleGauge</b><br><sub>Rundinstrument aus Partikelstrom</sub></td>
</tr>
</table>

<p align="center">
  <img src="docs/images/gantt.png" alt="FGanttChart" width="95%"><br>
  <b>FGanttChart</b> – Aufgaben mit Status, Fortschritt, Abhängigkeiten und Meilensteinen
</p>

### Wissenschaft & Labor

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/gallery/FSpectrometer.png" alt="FSpectrometer" width="100%"><br><b>FSpectrometer</b><br><sub>Prisma, Spektralband und Emissionslinien</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FChromatograph.png" alt="FChromatograph" width="100%"><br><b>FChromatograph</b><br><sub>Gel-Elektrophorese als Diagramm</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FCentrifuge.png" alt="FCentrifuge" width="100%"><br><b>FCentrifuge</b><br><sub>Laborzentrifuge mit Unwucht-Erkennung</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FDataMicroscope.png" alt="FDataMicroscope" width="100%"><br><b>FDataMicroscope</b><br><sub>Petrischale mit Phong-beleuchteten Zellen</sub></td>
<td align="center"><img src="docs/images/gallery/FSlimeMold.png" alt="FSlimeMold" width="100%"><br><b>FSlimeMold</b><br><sub>Physarum-Kultur als lebendes Netzwerk</sub></td>
<td align="center"><img src="docs/images/gallery/FConstellationTree.png" alt="FConstellationTree" width="100%"><br><b>FConstellationTree</b><br><sub>Baum & Graph als Sternenkarte</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FPhongScatter3D.png" alt="FPhongScatter3D" width="100%"><br><b>FPhongScatter3D</b><br><sub>3D-Streudiagramm mit Shadow Maps</sub></td>
<td align="center"><img src="docs/images/gallery/FPlanetaryData.png" alt="FPlanetaryData" width="100%"><br><b>FPlanetaryData</b><br><sub>KPIs auf Kepler-Bahnen</sub></td>
<td align="center"><img src="docs/images/gallery/FDataTerrain.png" alt="FDataTerrain" width="100%"><br><b>FDataTerrain</b><br><sub>Werte als schattierte Höhenkarte</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FDataAquarium.png" alt="FDataAquarium" width="100%"><br><b>FDataAquarium</b><br><sub>Schwebende Datenkörper im Glaskasten</sub></td>
<td align="center"><img src="docs/images/gallery/FIconComponent.png" alt="FIconComponent" width="100%"><br><b>FIconComponent</b><br><sub>Animiertes, klickbares Glas-Icon</sub></td>
<td align="center"><img src="docs/images/gallery/FMoleculeMenu.png" alt="FMoleculeMenu" width="100%"><br><b>FMoleculeMenu</b><br><sub>Radialmenü mit elastischen Bindungen</sub></td>
</tr>
</table>

### Geo & Maritim

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/gallery/FGlobeChart.png" alt="FGlobeChart" width="100%"><br><b>FGlobeChart</b><br><sub>Beleuchteter 3D-Globus</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FTidalGauge.png" alt="FTidalGauge" width="100%"><br><b>FTidalGauge</b><br><sub>Gezeitenpegel mit Tidenkurve</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FSonarScope.png" alt="FSonarScope" width="100%"><br><b>FSonarScope</b><br><sub>Echolot mit 3D-Meeresboden</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FHarborBasin.png" alt="FHarborBasin" width="100%"><br><b>FHarborBasin</b><br><sub>Hafenbecken als Kapazitäts-Dashboard</sub></td>
<td align="center"><img src="docs/images/gallery/FSeaChart3D.png" alt="FSeaChart3D" width="100%"><br><b>FSeaChart3D</b><br><sub>3D-Seekarte mit Tiefenschichtung</sub></td>
<td align="center"><img src="docs/images/gallery/FIcebergChart.png" alt="FIcebergChart" width="100%"><br><b>FIcebergChart</b><br><sub>Sichtbarer vs. verborgener Anteil</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FBuoyField.png" alt="FBuoyField" width="100%"><br><b>FBuoyField</b><br><sub>Gerstner-Wellen mit Bojen</sub></td>
<td align="center"><img src="docs/images/gallery/FBeaconCoast.png" alt="FBeaconCoast" width="100%"><br><b>FBeaconCoast</b><br><sub>Leuchtfeuer-Küste als Status-Anzeige</sub></td>
<td align="center"><img src="docs/images/gallery/FGeoFilterPanel.png" alt="FGeoFilterPanel" width="100%"><br><b>FGeoFilterPanel</b><br><sub>Spatial-Filter für Oracle-Layer</sub></td>
</tr>
</table>

### Ambient & Physik

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/gallery/FAurora.png" alt="FAurora" width="100%"><br><b>FAurora</b><br><sub>Animiertes Nordlicht</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FPlasmaGlobe.png" alt="FPlasmaGlobe" width="100%"><br><b>FPlasmaGlobe</b><br><sub>Interaktive Plasmakugel</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FLavaLamp.png" alt="FLavaLamp" width="100%"><br><b>FLavaLamp</b><br><sub>Lavalampe mit Metaball-Physik</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FNewtonCradle.png" alt="FNewtonCradle" width="100%"><br><b>FNewtonCradle</b><br><sub>Kugelstoßpendel zum Anfassen</sub></td>
<td align="center"><img src="docs/images/gallery/FPendulumWave.png" alt="FPendulumWave" width="100%"><br><b>FPendulumWave</b><br><sub>Pendelwelle aus Glaskugeln</sub></td>
<td align="center"><img src="docs/images/gallery/FShatterPanelDemo.png" alt="FShatterPanel" width="100%"><br><b>FShatterPanel</b><br><sub>Seitenwechsel in Glasscherben</sub></td>
</tr>
</table>

### Formulare & Panels

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/gallery/FDatePicker.png" alt="FDatePicker" width="100%"><br><b>FDatePicker</b><br><sub>Kalender mit Verlaufshintergrund</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FTimePicker.png" alt="FTimePicker" width="100%"><br><b>FTimePicker</b><br><sub>Analoge 24-h-Zeitwahl</sub></td>
<td align="center" width="33%"><img src="docs/images/gallery/FColorChooser.png" alt="FColorChooser" width="100%"><br><b>FColorChooser</b><br><sub>Farbraster mit Auswahl</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/gallery/FDatabaseConnectionPanel.png" alt="FDatabaseConnectionPanel" width="100%"><br><b>FDatabaseConnectionPanel</b><br><sub>Oracle-Login mit JDBC-URL-Vorschau</sub></td>
<td align="center"><img src="docs/images/gallery/FDetailPanelDemo.png" alt="FDetailPanel" width="100%"><br><b>FDetailPanel</b><br><sub>Detailansicht mit „Floating Cards“</sub></td>
<td align="center"><img src="docs/images/gallery/FProductPanel.png" alt="FProductPanel" width="100%"><br><b>FProductPanel</b><br><sub>Preis- und Feature-Karte</sub></td>
</tr>
<tr>
<td align="center" colspan="3"><img src="docs/images/gallery/FDataStreamDemo.png" alt="FDataStream" width="60%"><br><b>FDataStream</b><br><sub>Kapsel-Tabelle als verspielte Alternative zu <code>JTable</code></sub></td>
</tr>
<tr>
<td align="center" colspan="3"><img src="docs/images/gallery/FFileChooser.png" alt="FFileChooser" width="70%"><br><b>FFileChooser</b><br><sub>Dateidialog mit Orten, Brotkrumen-Pfad, sortierbarer Liste und Vorschau – siehe <a href="ffilechooser.md"><code>ffilechooser.md</code></a></sub></td>
</tr>
</table>

### RayPhong – der eingebaute Software-Renderer

Unter `com.dan.rayphong` liegt ein reiner CPU-Rasterizer mit Phong-Shading, Shadow- und
Cascaded-Shadow-Maps, Normal Maps, Mipmapping, Fresnel-Wasser, Partikeln und Wetter. Er rendert die
3D-Komponenten der Bibliothek und bringt über 30 Demos mit (Landschaften, Wetter, Rendering-Stufen) (`rayphong/demo/*Demo`).

<table>
<tr>
<td width="25%"><img src="docs/images/gallery/ray_Island.png" alt="Schwebende Inseln" width="100%"></td>
<td width="25%"><img src="docs/images/gallery/ray_Volcano.png" alt="Vulkankrater" width="100%"></td>
<td width="25%"><img src="docs/images/gallery/ray_Coral.png" alt="Korallenriff" width="100%"></td>
<td width="25%"><img src="docs/images/gallery/ray_Jungle.png" alt="Nebeldschungel" width="100%"></td>
</tr>
<tr>
<td><img src="docs/images/gallery/ray_Canyon.png" alt="Wüstencanyon" width="100%"></td>
<td><img src="docs/images/gallery/ray_Crystal.png" alt="Kristallhöhle" width="100%"></td>
<td><img src="docs/images/gallery/ray_Forest.png" alt="Wald im Wind" width="100%"></td>
<td><img src="docs/images/gallery/ray_Fjord.png" alt="Klippenküste" width="100%"></td>
</tr>
</table>

### Icons

<p align="center">
  <img src="docs/images/icons.png" alt="FIconType – gemalte Glyphs" width="90%"><br>
  <sub><code>com.dan.ficons.FIconType</code>: programmatisch gemalte Glyphs, ganz ohne PNG-Dateien (Auszug)</sub>
</p>

---

## 🚀 Schnellstart

### Voraussetzungen

| | |
|---|---|
| **JDK** | 21 (das Projekt ist auf `JDK_21` / `javac.source=21` konfiguriert) |
| **IDE / Build** | Apache NetBeans (Ant-Projekt) oder Apache Ant auf der Kommandozeile |
| **Bibliotheken** | liegen in `lib/`: `RayPhongCore.jar` (3D-Renderer), `ojdbc11.jar` (Oracle-JDBC, nur für FDAL) |

### Bauen

**NetBeans:** Projekt öffnen → *Clean and Build*. Das Ergebnis liegt in `dist/FStyle.jar`.

**Kommandozeile:**

```bash
ant clean jar
```

### In die NetBeans-Palette aufnehmen

1. *Tools → Palette → Swing/AWT Components → Add from JAR…*
2. `dist/FStyle.jar` wählen
3. Gewünschte F-Komponenten markieren und einer Kategorie zuordnen. Die gemalten Icons erscheinen automatisch.

### Erstes Fenster im Code

<table>
<tr>
<td width="58%" valign="top">

```java
import com.dan.fbutton.*;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.fparticlegauge.*;
import com.dan.fstyle.*;
import javax.swing.*;
import java.awt.BorderLayout;

public class HalloFStyle {
  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
      FTheme.getInstance()
            .applyPreset(FThemePreset.LABORATORY_DARK);

      var model = new DefaultFParticleGaugeModel(0, 250, 96);
      model.setUnit("bar");
      model.addZone(FGaugeZone.normal(0, 170));
      model.addZone(FGaugeZone.warning(170, 215));
      model.addZone(FGaugeZone.alarm(215, 250));

      var gauge = new FParticleGauge(model);
      FParticleGaugeStyler.reactor().apply(gauge);
      gauge.setShape(FGaugeShape.ARC_270);

      var boost = new FButton("Druck erhöhen");
      boost.setVariant(FButtonVariant.SUCCESS);
      boost.addActionListener(e ->
          model.setValue(model.getValue() + 10));

      var frame = new FFrame("Hallo FStyle");
      frame.setLogoType(FIconType.DATABASE);
      JPanel c = frame.getComponentPane();
      c.setLayout(new BorderLayout(0, 12));
      c.add(gauge, BorderLayout.CENTER);
      c.add(boost, BorderLayout.SOUTH);
      frame.setSize(520, 600);
      frame.setVisible(true);
    });
  }
}
```

</td>
<td width="42%" align="center" valign="top">

**Ergebnis**

<img src="docs/images/quickstart.png" alt="Ergebnis des Schnellstart-Beispiels" width="100%">

</td>
</tr>
</table>

> 💡 Viele Komponenten-Pakete enthalten eine lauffähige `*Demo`-Klasse mit `main()`,
> zum Beispiel `com.dan.fparticlegauge.FParticleGaugeDemo` oder `com.dan.fdetailpanel.FDetailPanelDemo`.
> Ein Rechtsklick auf die Datei und dann *Run File* genügt.

---

## 🏗️ Architektur

### Aufbau einer Komponente

Die meisten datengetriebenen Komponenten folgen demselben Muster. Model, Darstellung und
Stil-Presets bleiben getrennt:

```
com.dan.fradarchart
├── FRadarChart.java              ← die JComponent (malt, animiert, verarbeitet Maus/Tastatur)
├── FRadarChartModel.java         ← Interface für die Daten
├── DefaultFRadarChartModel.java  ← Standard-Implementierung
├── FRadarSeries / FRadarDimension← Daten-Klassen und Enums
├── FRadarChartStyler.java        ← fertige Stil-Presets, die man per apply(...) setzt
└── FRadarChartBeanInfo.java      ← NetBeans-Palette: gemalte Icons + PropertyDescriptors
```

Interaktive Komponenten haben zusätzlich ein `…Listener`-Interface (meist mit `Adapter`),
einige außerdem ein `…Popup` für Kontextmenüs und eine `…SmokeTest`-Klasse.

### Paket-Landkarte

```
src/com/dan/
├── fstyle/        FTheme, FThemePreset, FTypography, FAnimationConfig, FColors …  → zentrales Theming
├── ficons/        FIcon, FIconType, FIconComponent                                → gemalte Icons
├── fdal/          FDatabaseManager, FRepository, spatial/, raster/, text/, color/  → Oracle-Datenzugriff
├── fframe/        FFrame (rahmenloses Fenster), fDialog/, foptionpane/            → Fenster & Dialoge
├── fbutton/ … ftree/ … fwizard/                                                   → 130+ Komponenten-Pakete
├── rayphong/      Rasterizer, PhongShader, ShadowMap, Biome-Generatoren, demo/    → Software-3D-Renderer
├── f3dmesh/       Delaunay- und Fan-Mesh-Generatoren
└── ground/ forest/ river/ road/   prozedurale Bodendecke, Bäume, Flüsse, Straßen  → eigenständige Szenen-Bausteine
```

---

## 🎨 Theming

<p align="center">
  <img src="docs/images/palette.png" alt="Die drei Theme-Presets" width="95%">
</p>

`FTheme` ist ein Singleton und hält **14 Farben**, Typografie (`FFontRole`), Animations- und
Geometrie-Defaults. Komponenten und Styler lesen ihre Werte von dort. Über einen `ThemeListener`
schaltet man das Theme live um:

```java
FTheme t = FTheme.getInstance();
t.applyPreset(FThemePreset.MIDNIGHT_BLUE);      // ganze Palette + Schrift, eine Benachrichtigung
t.setPrimary(new Color(0x00, 0xC8, 0xB0));      // einzelne Farbe überschreiben
Font title = t.getFont(FFontRole.TITLE);        // Schrift über ihre Rolle holen
t.reset();                                      // zurück auf LABORATORY_DARK
```

Alle Properties, `FColors`-Hilfen und `FComponentStyler` sind in [`ftheme.md`](ftheme.md) beschrieben.

---

## 📚 Alle Komponenten

<details>
<summary><b>Buttons & Eingabe</b></summary>

`FButton` · `FToggleButton` · `FChargeButton` · `FMagneticButton` · `FOrbitButton` ·
`FCheckBox` · `FRadioButton` / `FButtonGroup` · `FToggleGroup` · `FSegmentedControl` ·
`FSlider` · `FRangeSlider` · `FSpinner` · `FTextfield` · `FPasswordfield` · `FTextArea` ·
`FInkField` · `FOrbitField` · `FHelixInput` · `FChipInput` · `FCodeEditor` · `FPointInputPanel`

</details>

<details>
<summary><b>Auswahl & Picker</b></summary>

`FComboBox` · `FModelComboBox` · `FModelPartComboBox` · `FOrbitSelect` · `FCarouselDial` ·
`FCascadeTube` · `FChromatographSelect` · `FSpectrumPicker` · `FDatePicker` · `FDateRangepicker` ·
`FTimePicker` · `FColorChooser` · `FColorPaletteEditor` · `FFileChooser` · `FListBox` · `FDragHandleList`

</details>

<details>
<summary><b>Fenster, Navigation & Container</b></summary>

`FFrame` · `FDialog` · `FOptionPane` · `FMenu` · `FOrbitMenu` · `FMoleculeMenu` · `FRibbon` ·
`FTabPane` · `FLiquidTabs` · `FLiquidTabBar` · `FBreadcrumb` · `FSidePanel` · `FAccordion` ·
`FCollapsiblePanel` · `FSplitPane` · `FScrollPane` · `FScrollBar` · `FWizard` · `FCard` ·
`FCardCarousel` · `FDetailPanel` · `FShatterPanel` · `FFrostPanel` · `FProductPanel`

</details>

<details>
<summary><b>Tabellen, Bäume & Planung</b></summary>

`FTable` · `FTreeTable` · `FTree` · `FMobileTree` · `FDataStream` · `FPropertyGrid` ·
`FKanbanBoard` · `FTimelineViewer` · `FGanttChart` · `FGanttPlus`

</details>

<details>
<summary><b>Feedback & Anzeige</b></summary>

`FLabel` · `FBadge` · `FBadgeAvatar` · `FToast` · `FTooltip` · `FLoadingSpinner` ·
`FProgressBar` · `FProgressRing` · `FNixieCounter` · `FIconComponent`

</details>

<details>
<summary><b>Diagramme & Datenvisualisierung</b></summary>

`FBarChart` · `FLineChart` · `FCurveLineChart` · `FPieChart` · `FRadarChart` · `FPrismChart` ·
`FIcebergChart` · `FGravityBubbleChart` · `FFlowFunnel` · `FForgeChart` · `FAnimatedHeatmapScale` ·
`FParticleGauge` · `FOrbitDashboard` · `FPlanetaryData` · `FPhongScatter3D` · `FDataTerrain` ·
`FDataCrystal` · `FDataHelix` · `FDataChessboard` · `FDataAquarium` · `FDataMicroscope` ·
`FConstellationTree` · `FNetworkGraph` · `FSlimeMold` · `FBubbleChamber`

</details>

<details>
<summary><b>Labor & Wissenschaft</b></summary>

`FSpectrometer` · `FChromatograph` · `FCentrifuge` · `FReactionChamber` · `FTubeRack`

</details>

<details>
<summary><b>Geo, Karten & Maritim</b></summary>

`FGeoChart` · `FGlobeChart` · `FGeoFilterPanel` · `FGeoAttributeEditor` · `FMapLegend` ·
`FMapTileSelector` · `FLayerStyler` · `FLegendStyler` · `FKompass` · `FNetworkFlow` ·
`FSeaChart3D` · `FSeaLaneMap` · `FTidalGauge` · `FHarborBasin` · `FBuoyField` · `FBeaconCoast` ·
`FLighthouseMonitor` · `FDepthSounder` · `FSonarScope` · `FRegattaChart` · `FShoal`

</details>

<details>
<summary><b>Ambient & Physik</b></summary>

`FAurora` · `FLavaLamp` · `FPlasmaGlobe` · `FNewtonCradle` · `FPendulumWave` · `FBubbleForm` · `FGravityForm`

</details>

<details>
<summary><b>3D & Datenbank</b></summary>

`F3DEditor` · `FThreeDViewer` · `FDatabaseConnectionPanel`

</details>

---

## 📖 Weiterführende Dokumentation

| Dokument | Inhalt |
|---|---|
| [`ftheme.md`](ftheme.md) | Zentrale Stil-Registry `FTheme`: Farben, Typografie, Animation, Geometrie, Live-Umschaltung |
| [`ficon.md`](ficon.md) | Icon-System `com.dan.ficons`: eigene Glyphs, `FIconComponent`, Palette-Icons |
| [`ffilechooser.md`](ffilechooser.md) | Dateidialog `FFileChooser`: Kette, Merken, eigene Vorschauen, Styler, Tasten |
| [`Shadow.md`](Shadow.md) | `FShadow`: Schatten-Renderer mit Cache (Soft, Hard, Glow, Inner) |
| [`fdal.md`](fdal.md) | Datenzugriffsschicht FDAL: `FSql`, Pool, Transaktionen, Repositories |
| [`fdal.color.md`](fdal.color.md) | Farbpaletten-Verwaltung (ColorAdmin) in der Datenbank |
| [`src/com/dan/ground/README.md`](src/com/dan/ground/README.md) | Prozedurale Bodendecke: Gras, Blumen, Steine |
| [`src/com/dan/forest/README.md`](src/com/dan/forest/README.md) | Prozedurale Bäume mit Wind und Jahreszeiten |
| [`src/com/dan/river/README.md`](src/com/dan/river/README.md) | Flüsse mit Strömung, Wellen und Schaum |
| [`src/com/dan/road/README.md`](src/com/dan/road/README.md) | Pfade, Feldwege, Straßen und Autobahnen mit Verkehr |

---

## 🗂️ Projektstruktur

```
FStyle/
├── src/com/dan/        Quellcode (Komponenten, Theme, Icons, DAL, RayPhong …)
├── lib/                RayPhongCore.jar, ojdbc11.jar (+ Oracle-Spatial-JARs)
├── nbproject/          NetBeans-Projektdateien
├── docs/images/        Bilder dieser README
├── *.md                Fachdokumentation einzelner Subsysteme
├── *.png               Normal-Map- und Bevel-Texturen
└── build.xml           Ant-Build (von NetBeans erzeugt)
```

<div align="center">
<br>
<sub>Gemalt mit <code>Graphics2D</code>, ohne Bild-Assets ⚗️</sub>
</div>
