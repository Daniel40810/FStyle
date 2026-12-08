package com.dan.fshoal;

/**
 * Verhaltens-Presets f&uuml;r die Boids-Simulation. Als Enum, damit NetBeans im
 * Property-Sheet automatisch ein Dropdown anbietet.
 *
 * @author com.dan
 */
public enum FShoalBehavior {

    /** Ruhig, weit auseinander, langsam &mdash; gut zum Ablesen einzelner Fische. */
    CALM("ruhig") {
        @Override
        public void applyTo(FBoidRules r) {
            r.setSeparationRadius(1.4f);
            r.setNeighbourRadius(4.5f);
            r.setSeparationWeight(1.6f);
            r.setAlignmentWeight(0.7f);
            r.setCohesionWeight(0.55f);
            r.setWanderWeight(0.22f);
            r.setMinSpeed(0.9f);
            r.setMaxSpeed(2.8f);
            r.setMaxForce(4.0f);
        }
    },

    /** Standard: dichter, gerichteter Verband. */
    SCHOOLING("Schwarm") {
        @Override
        public void applyTo(FBoidRules r) {
            r.setSeparationRadius(1.1f);
            r.setNeighbourRadius(4.2f);
            r.setSeparationWeight(1.85f);
            r.setAlignmentWeight(0.85f);
            r.setCohesionWeight(0.75f);
            r.setWanderWeight(0.35f);
            r.setMinSpeed(1.6f);
            r.setMaxSpeed(5.2f);
            r.setMaxForce(6.5f);
        }
    },

    /** Nervös: schnell, hohe Richtungswechselrate. */
    AGITATED("nervös") {
        @Override
        public void applyTo(FBoidRules r) {
            r.setSeparationRadius(1.0f);
            r.setNeighbourRadius(3.4f);
            r.setSeparationWeight(2.4f);
            r.setAlignmentWeight(1.0f);
            r.setCohesionWeight(0.9f);
            r.setWanderWeight(0.9f);
            r.setMinSpeed(2.6f);
            r.setMaxSpeed(8.0f);
            r.setMaxForce(11.0f);
        }
    },

    /** Zerstreut: kaum Koh&auml;sion &mdash; zeigt, wie der Schwarm ohne Verband aussieht. */
    SCATTERED("zerstreut") {
        @Override
        public void applyTo(FBoidRules r) {
            r.setSeparationRadius(1.6f);
            r.setNeighbourRadius(3.0f);
            r.setSeparationWeight(2.2f);
            r.setAlignmentWeight(0.15f);
            r.setCohesionWeight(0.08f);
            r.setWanderWeight(1.3f);
            r.setMinSpeed(1.2f);
            r.setMaxSpeed(4.0f);
            r.setMaxForce(6.0f);
        }
    };

    public final String displayName;

    FShoalBehavior(String displayName) {
        this.displayName = displayName;
    }

    /** Schreibt das Preset in {@code r}; Kategorie-/Qualit&auml;ts-Parameter bleiben unangetastet. */
    public abstract void applyTo(FBoidRules r);

    /** Frischer Regelsatz mit diesem Preset. */
    public FBoidRules toRules() {
        FBoidRules r = new FBoidRules();
        applyTo(r);
        return r;
    }
}
