package com.dan.ftidalgauge;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Standard-Implementierung von {@link FTidalGaugeModel} mit echter harmonischer
 * Gezeitenvorhersage.
 *
 * <p>Der Wasserstand ergibt sich als</p>
 *
 * <pre>
 *   h(t) = Z0 + SUM_i  f_i(N) * H_i * cos( V_i(t) + u_i(N) - G_i )
 * </pre>
 *
 * <p>mit dem Gleichgewichtsargument {@code V} aus den Doodson-Zahlen der
 * Partialtide, dem Knotenfaktor {@code f} und dem Knotenwinkel {@code u} nach
 * Schureman. {@code H} und {@code G} sind die ortsspezifischen harmonischen
 * Konstanten der Pegelstation.</p>
 *
 * <p>Hoch- und Niedrigwasser werden nicht geraten, sondern aus der Kurve gesucht:
 * grobes Raster (1&nbsp;min), Vorzeichenwechsel der numerischen Ableitung, danach
 * parabolische Verfeinerung des Scheitels &mdash; Zeitgenauigkeit besser als
 * eine Sekunde.</p>
 *
 * <pre>{@code
 * DefaultFTidalGaugeModel m = DefaultFTidalGaugeModel.cuxhaven();
 * double now = m.getLevelAt(System.currentTimeMillis());
 * }</pre>
 *
 * @author com.dan
 */
public class DefaultFTidalGaugeModel implements FTidalGaugeModel {

    /** Feuert bei jeder Datenaenderung. */
    public static final String PROP_DATA = "tidalData";

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private String stationName = "Pegelstation";
    private double datumMeters = 5.00;
    private final List<FTidalHarmonic> harmonics = new ArrayList<FTidalHarmonic>();
    private final List<FStormThreshold> thresholds = new ArrayList<FStormThreshold>();

    private double historicHighMeters = 10.10;
    private String historicHighLabel = "HHThw";
    private long forecastStartMillis = System.currentTimeMillis();

    // ---- Cache fuer die Extremwertsuche ----
    private long cacheFrom = 0L;
    private long cacheTo = -1L;
    private List<FTideEvent> cacheEvents = Collections.emptyList();

    /** Leeres Model &mdash; JavaBean-tauglicher no-arg Konstruktor. */
    public DefaultFTidalGaugeModel() { }

    /**
     * Model mit Stationsname und mittlerem Wasser.
     *
     * @param stationName Anzeigename
     * @param datumMeters mittleres Wasser Z0 in Metern ueber Pegelnull
     */
    public DefaultFTidalGaugeModel(String stationName, double datumMeters) {
        this.stationName = stationName;
        this.datumMeters = datumMeters;
    }

    // ====================================================== Werksmethoden

    /**
     * Pegel Cuxhaven Steubenhoeft (Elbmuendung, Deutsche Bucht).
     *
     * <p>Harmonische Konstanten in der Groessenordnung der amtlichen Werte:
     * ausgepraegte M2 mit starkem Flachwasseranteil (M4/M6), typisch fuer den
     * Elbtrichter &mdash; die Kurve steigt schneller als sie faellt.</p>
     */
    public static DefaultFTidalGaugeModel cuxhaven() {
        DefaultFTidalGaugeModel m = new DefaultFTidalGaugeModel("Cuxhaven Steubenhoeft", 5.02);
        m.addHarmonic(FTidalConstituent.M2,  1.446,  12.4);
        m.addHarmonic(FTidalConstituent.S2,  0.352,  62.1);
        m.addHarmonic(FTidalConstituent.N2,  0.259, 349.6);
        m.addHarmonic(FTidalConstituent.K2,  0.098,  58.7);
        m.addHarmonic(FTidalConstituent.K1,  0.077, 118.3);
        m.addHarmonic(FTidalConstituent.O1,  0.096, 342.5);
        m.addHarmonic(FTidalConstituent.P1,  0.026, 112.0);
        m.addHarmonic(FTidalConstituent.Q1,  0.021, 296.4);
        m.addHarmonic(FTidalConstituent.M4,  0.222, 216.8);
        m.addHarmonic(FTidalConstituent.MS4, 0.104, 285.3);
        m.addHarmonic(FTidalConstituent.M6,  0.086,  77.2);
        m.addHarmonic(FTidalConstituent.MF,  0.041, 210.0);
        m.addHarmonic(FTidalConstituent.MM,  0.023, 130.0);
        m.addHarmonic(FTidalConstituent.SSA, 0.089,  50.0);
        m.setStormThresholds(FStormThreshold.germanNorthSeaDefaults(6.50));
        m.setHistoricHigh(10.10, "HHThw 03.01.1976");
        return m;
    }

    /**
     * Pegel Wilhelmshaven Alter Vorhafen (Jadebusen) &mdash; groesserer Tidenhub
     * als Cuxhaven, geringerer Flachwasseranteil.
     */
    public static DefaultFTidalGaugeModel wilhelmshaven() {
        DefaultFTidalGaugeModel m = new DefaultFTidalGaugeModel("Wilhelmshaven A. Vorhafen", 5.05);
        m.addHarmonic(FTidalConstituent.M2,  1.612,   2.0);
        m.addHarmonic(FTidalConstituent.S2,  0.401,  52.0);
        m.addHarmonic(FTidalConstituent.N2,  0.291, 338.0);
        m.addHarmonic(FTidalConstituent.K2,  0.110,  48.0);
        m.addHarmonic(FTidalConstituent.K1,  0.085, 110.0);
        m.addHarmonic(FTidalConstituent.O1,  0.101, 335.0);
        m.addHarmonic(FTidalConstituent.P1,  0.028, 105.0);
        m.addHarmonic(FTidalConstituent.Q1,  0.022, 290.0);
        m.addHarmonic(FTidalConstituent.M4,  0.121, 190.0);
        m.addHarmonic(FTidalConstituent.MS4, 0.058, 255.0);
        m.addHarmonic(FTidalConstituent.MF,  0.038, 205.0);
        m.addHarmonic(FTidalConstituent.SSA, 0.082,  45.0);
        m.setStormThresholds(FStormThreshold.germanNorthSeaDefaults(6.85));
        m.setHistoricHigh(10.06, "HHThw 16.02.1962");
        return m;
    }

    // ====================================================== Harmonische Terme

    /** Fuegt einen harmonischen Term hinzu. */
    public void addHarmonic(FTidalConstituent c, double amplitudeMeters, double phaseLagDeg) {
        addHarmonic(new FTidalHarmonic(c, amplitudeMeters, phaseLagDeg));
    }

    /** Fuegt einen harmonischen Term hinzu. */
    public void addHarmonic(FTidalHarmonic h) {
        if (h == null) return;
        harmonics.add(h);
        invalidate();
    }

    /** Ersetzt alle harmonischen Terme. */
    public void setHarmonics(List<FTidalHarmonic> list) {
        harmonics.clear();
        if (list != null) harmonics.addAll(list);
        invalidate();
    }

    /** Entfernt alle harmonischen Terme. */
    public void clearHarmonics() {
        harmonics.clear();
        invalidate();
    }

    @Override
    public List<FTidalHarmonic> getHarmonics() {
        return Collections.unmodifiableList(harmonics);
    }

    // ====================================================== Kerngleichung

    @Override
    public double getLevelAt(long epochMillis) {
        FTideAstronomy a = FTideAstronomy.at(epochMillis);
        double sum = datumMeters;
        for (int i = 0; i < harmonics.size(); i++) {
            sum += harmonics.get(i).contribution(a);
        }
        return sum;
    }

    /**
     * Wasserstand nur aus einer einzelnen Partialtide &mdash; nuetzlich, um im Demo
     * die Zerlegung der Kurve sichtbar zu machen.
     */
    public double getPartialLevelAt(long epochMillis, FTidalConstituent c) {
        FTideAstronomy a = FTideAstronomy.at(epochMillis);
        for (int i = 0; i < harmonics.size(); i++) {
            FTidalHarmonic h = harmonics.get(i);
            if (h.getConstituent() == c) return h.contribution(a);
        }
        return 0.0;
    }

    /** Summe aller Amplituden &mdash; theoretisch groesstmoegliche Auslenkung. */
    public double getMaxPossibleRange() {
        double sum = 0.0;
        for (int i = 0; i < harmonics.size(); i++) {
            sum += Math.abs(harmonics.get(i).getAmplitude());
        }
        return sum;
    }

    // ====================================================== Extremwertsuche

    @Override
    public List<FTideEvent> findEvents(long fromMillis, long toMillis) {
        if (toMillis <= fromMillis || harmonics.isEmpty()) return Collections.emptyList();
        if (fromMillis == cacheFrom && toMillis == cacheTo) return cacheEvents;

        final long step = 60000L;                       // 1 Minute
        long span = toMillis - fromMillis;
        long n = span / step;
        if (n > 200000L) {                              // Schutz bei sehr grossen Fenstern
            return Collections.emptyList();
        }

        List<FTideEvent> out = new ArrayList<FTideEvent>();
        double prev = getLevelAt(fromMillis);
        double cur = getLevelAt(fromMillis + step);

        for (long t = fromMillis + step; t + step <= toMillis; t += step) {
            double next = getLevelAt(t + step);
            boolean isMax = cur > prev && cur >= next;
            boolean isMin = cur < prev && cur <= next;
            if (isMax || isMin) {
                // Parabolische Verfeinerung: Scheitel der Parabel durch (prev, cur, next)
                double denom = prev - 2.0 * cur + next;
                double delta = denom == 0.0 ? 0.0 : 0.5 * (prev - next) / denom;
                if (delta < -1.0) delta = -1.0;
                if (delta > 1.0) delta = 1.0;
                long peakTime = t + Math.round(delta * step);
                double peakLevel = getLevelAt(peakTime);
                out.add(new FTideEvent(peakTime, peakLevel,
                        isMax ? FTideEventType.HIGH_WATER : FTideEventType.LOW_WATER,
                        peakTime > forecastStartMillis));
            }
            prev = cur;
            cur = next;
        }

        cacheFrom = fromMillis;
        cacheTo = toMillis;
        cacheEvents = Collections.unmodifiableList(out);
        return cacheEvents;
    }

    /** Naechstes Ereignis nach {@code fromMillis} ({@code null}, wenn keins gefunden). */
    public FTideEvent findNextEvent(long fromMillis) {
        List<FTideEvent> list = findEvents(fromMillis, fromMillis + 26L * 3600000L);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Ermittelt den kleinsten und groessten Wasserstand im Zeitfenster
     * (Abtastung im Minutenraster).
     *
     * @return zweielementiges Feld {@code {min, max}}
     */
    public double[] getLevelRange(long fromMillis, long toMillis) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        long step = Math.max(60000L, (toMillis - fromMillis) / 2000L);
        for (long t = fromMillis; t <= toMillis; t += step) {
            double v = getLevelAt(t);
            if (v < min) min = v;
            if (v > max) max = v;
        }
        if (min > max) { min = datumMeters - 2.0; max = datumMeters + 2.0; }
        return new double[] { min, max };
    }

    // ====================================================== Properties

    @Override
    public String getStationName() { return stationName; }

    public void setStationName(String s) {
        String old = stationName;
        stationName = s;
        pcs.firePropertyChange("stationName", old, s);
    }

    @Override
    public double getDatumMeters() { return datumMeters; }

    public void setDatumMeters(double m) {
        double old = datumMeters;
        datumMeters = m;
        invalidate();
        pcs.firePropertyChange("datumMeters", old, m);
    }

    @Override
    public List<FStormThreshold> getStormThresholds() {
        return Collections.unmodifiableList(thresholds);
    }

    /** Ersetzt alle Sturmflut-Schwellen (werden aufsteigend sortiert). */
    public void setStormThresholds(FStormThreshold... list) {
        thresholds.clear();
        if (list != null) thresholds.addAll(Arrays.asList(list));
        Collections.sort(thresholds);
        pcs.firePropertyChange(PROP_DATA, null, thresholds);
    }

    /** Fuegt eine einzelne Sturmflut-Schwelle hinzu. */
    public void addStormThreshold(FStormThreshold t) {
        if (t == null) return;
        thresholds.add(t);
        Collections.sort(thresholds);
        pcs.firePropertyChange(PROP_DATA, null, t);
    }

    @Override
    public double getHistoricHighMeters() { return historicHighMeters; }

    @Override
    public String getHistoricHighLabel() { return historicHighLabel; }

    /** Setzt die historische Hoechstmarke samt Beschriftung. */
    public void setHistoricHigh(double meters, String label) {
        historicHighMeters = meters;
        historicHighLabel = label == null ? "" : label;
        pcs.firePropertyChange(PROP_DATA, null, label);
    }

    @Override
    public long getForecastStartMillis() { return forecastStartMillis; }

    public void setForecastStartMillis(long t) {
        long old = forecastStartMillis;
        forecastStartMillis = t;
        invalidate();
        pcs.firePropertyChange("forecastStartMillis", old, t);
    }

    // ====================================================== Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        if (l != null) pcs.removePropertyChangeListener(l);
    }

    private void invalidate() {
        cacheFrom = 0L;
        cacheTo = -1L;
        cacheEvents = Collections.emptyList();
        pcs.firePropertyChange(PROP_DATA, null, harmonics);
    }

    @Override
    public String toString() {
        return "DefaultFTidalGaugeModel[" + stationName + ", " + harmonics.size() + " Partialtiden]";
    }
}
