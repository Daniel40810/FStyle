package com.dan.fmolecule;

/**
 * Preset-Styler fuer {@link FMoleculeMenu} (Model/Enum/Styler-Trennung: die
 * Komponente bleibt unangetastet, das Preset wird von aussen angewendet).
 *
 * <p>Alle Felder sind public und direkt anpassbar:</p>
 * <pre>
 * FMoleculeMenuStyler st = FMoleculeMenuStyler.showcase();
 * st.radius = 160;
 * FMoleculeMenu menu = st.build(model);
 * </pre>
 *
 * @author com.dan
 */
public class FMoleculeMenuStyler {

    public FShellLayout layout = FShellLayout.RING;
    public int radius = 120;
    public int atomSize = 30;
    public int nucleusSize = 58;
    public double startAngleDeg = -90.0;
    public double rotationSpeed = 0.0016;
    public double wobbleAmplitude = 3.2;
    public double springStiffness = 0.17;
    public double springDamping = 0.80;
    public int staggerFrames = 3;
    public double neighborRepel = 0.11;
    public boolean glow = true;
    public boolean sparks = true;
    public boolean bubbles = true;
    public boolean labels = true;
    public boolean badges = true;
    public boolean animated = true;
    public boolean idleAnimated = true;
    public boolean drag = true;
    public boolean open = true;

    /** Wendet das Preset auf eine bestehende Komponente an. */
    public void apply(FMoleculeMenu menu) {
        if (menu == null) {
            return;
        }
        menu.setShellLayout(layout);
        menu.setRadius(radius);
        menu.setAtomSize(atomSize);
        menu.setNucleusSize(nucleusSize);
        menu.setStartAngleDeg(startAngleDeg);
        menu.setRotationSpeed(rotationSpeed);
        menu.setWobbleAmplitude(wobbleAmplitude);
        menu.setSpringStiffness(springStiffness);
        menu.setSpringDamping(springDamping);
        menu.setStaggerFrames(staggerFrames);
        menu.setNeighborRepel(neighborRepel);
        menu.setGlowEnabled(glow);
        menu.setSparksEnabled(sparks);
        menu.setBubblesEnabled(bubbles);
        menu.setLabelsVisible(labels);
        menu.setBadgesVisible(badges);
        menu.setAnimated(animated);
        menu.setIdleAnimated(idleAnimated);
        menu.setDragEnabled(drag);
        menu.setOpen(open);
    }

    /** Erzeugt eine Komponente mit Modell und wendet das Preset in einem Zug an. */
    public FMoleculeMenu build(FMoleculeModel model) {
        FMoleculeMenu menu = new FMoleculeMenu(model);
        apply(menu);
        return menu;
    }

    /** Der Standard-Look: Labor Dark, ruhige Eigenrotation, alles an. */
    public static FMoleculeMenuStyler laboratoryDark() {
        return new FMoleculeMenuStyler();
    }

    /** Kompakt fuer Toolbars/Panels: kleiner Radius, kein Eigenleben, schnelles Einrasten. */
    public static FMoleculeMenuStyler compactToolbar() {
        FMoleculeMenuStyler s = new FMoleculeMenuStyler();
        s.layout = FShellLayout.ARC;
        s.radius = 82;
        s.atomSize = 24;
        s.nucleusSize = 42;
        s.startAngleDeg = 180.0;
        s.rotationSpeed = 0.0;
        s.wobbleAmplitude = 0.0;
        s.springStiffness = 0.24;
        s.springDamping = 0.72;
        s.staggerFrames = 2;
        s.sparks = false;
        s.idleAnimated = false;
        s.drag = false;
        s.open = false;
        return s;
    }

    /** Maximal verspielt fuer Demos: grosser Radius, weiche Federn, viel Ueberschwingen. */
    public static FMoleculeMenuStyler showcase() {
        FMoleculeMenuStyler s = new FMoleculeMenuStyler();
        s.radius = 155;
        s.atomSize = 38;
        s.nucleusSize = 72;
        s.rotationSpeed = 0.0028;
        s.wobbleAmplitude = 5.5;
        s.springStiffness = 0.13;
        s.springDamping = 0.90;
        s.staggerFrames = 5;
        s.neighborRepel = 0.16;
        return s;
    }
}
