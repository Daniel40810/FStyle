package com.dan.fmodelcombo;

import com.dan.fcombobox.FComboBox;
import com.dan.rayphong.Mesh;

import javax.swing.ComboBoxModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

/**
 * FModelComboBox &mdash; eine {@link FComboBox}, deren Eintraege statt reinem Text ein per
 * RayPhong (Software-Rasterizer + Phong-Shading, siehe {@link com.dan.rayphong}) gerendertes
 * Vorschaubild eines Wavefront-OBJs zeigen (typischerweise ein Blender-Export). Der ausgewaehlte
 * Eintrag dreht sich sanft, solange das Popup geoeffnet ist ("lebendes" Produktfoto statt
 * statischem Icon) &mdash; Glaskoerper, Rand, Pfeil und Popup bleiben unveraendert im
 * ReagenzglasBar-Stil von {@link com.dan.fcombobox.FComboBoxUI}.
 *
 * <p><b>Rendering-Threading:</b> Wie {@code RayPhongViewport} (siehe dortige Doku) laeuft die
 * eigentliche Rasterisierung NIE auf dem EDT. Ein einzelner Daemon-Hintergrundthread wartet auf
 * "dirty"-Signale (wait/notify, "neuester Zustand gewinnt") und liefert fertige Frames per
 * {@code SwingUtilities.invokeLater} zurueck. Ein separater 16ms-{@link Timer} (Standard-
 * Animationsmuster dieser Bibliothek) treibt ausschliesslich die leichte Winkel-Fortschreibung.
 * Das erstmalige Laden+Rendern eines neu hinzugefuegten Eintrags laeuft ueber einen
 * {@link SwingWorker} (Model/Enum/Styler-Konvention: async Beladung &rarr; SwingWorker).</p>
 *
 * @author com.dan
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class FModelComboBox extends FComboBox {

    /** Kantenlaenge des angezeigten Vorschaubilds in Pixeln. */
    public int thumbnailSize = 26;
    /** Schaltet die Spin-Animation des ausgewaehlten Eintrags bei geoeffnetem Popup ein/aus. */
    public boolean spinEnabled = true;
    /** Drehgeschwindigkeit in Grad pro 16ms-Tick (0.2 = sehr langsam, 2.0 = zuegig). */
    public float spinSpeedDegPerTick = 0.6f;
    /** Basisfarbe (Diffuse) fuer das Phong-Material beim Rendern der Vorschau. */
    public Color modelColor = new Color(0x9C, 0xCF, 0xCB);

    private static final int RENDER_OVERSAMPLE = 3; // hoehere Aufloesung rendern, fuers Icon runterskalieren

    private final Timer angleTimer;
    private final Thread spinRenderThread;

    private volatile boolean running = true;
    private boolean popupOpen = false;
    private float spinAngleRad = 0f;

    // Vom EDT gesetzt, vom Render-Thread abgeholt — "neuester Zustand gewinnt". Guarded by this.
    private boolean dirty = false;
    private FModelEntry pendingEntry;
    private float pendingAngle;

    public FModelComboBox() {
        super();
        setModel(new DefaultFModelComboModel());
        setRenderer(new FModelCellRenderer(this));

        addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                popupOpen = true;
                ensureSpinRunning();
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                popupOpen = false;
                ensureSpinRunning();
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
                popupOpen = false;
                ensureSpinRunning();
            }
        });

        addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Neu ausgewaehltes Modell startet die Drehung wieder bei 0°.
                spinAngleRad = 0f;
                ensureSpinRunning();
            }
        });

        angleTimer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tickSpin();
            }
        });
        angleTimer.setRepeats(true);

        spinRenderThread = new Thread(this::spinRenderLoop, "FModelComboBox-Spin");
        spinRenderThread.setDaemon(true);
        spinRenderThread.start();
    }

    // -------------------------------------------------------------- Bequemlichkeit

    /**
     * Erzeugt einen neuen {@link FModelEntry} fuer die angegebene OBJ-Datei, fuegt ihn dem
     * aktuellen Model hinzu (sofern es ein {@link FModelComboModel} ist) und laedt das initiale
     * Vorschaubild asynchron ueber einen {@link SwingWorker} nach.
     */
    public FModelEntry addModel(String name, String objPath) {
        FModelEntry entry = new FModelEntry(name, objPath);
        ComboBoxModel m = getModel();
        if (m instanceof FModelComboModel) {
            ((FModelComboModel) m).addEntry(entry);
        }
        loadInitialThumbnailAsync(entry);
        return entry;
    }

    /** Aktuell ausgewaehlter Eintrag, oder {@code null} wenn die Box leer/kein FModelEntry ist. */
    public FModelEntry getSelectedEntry() {
        Object sel = getSelectedItem();
        return sel instanceof FModelEntry ? (FModelEntry) sel : null;
    }

    private void loadInitialThumbnailAsync(final FModelEntry entry) {
        final int size = Math.max(8, thumbnailSize) * RENDER_OVERSAMPLE;
        final Color color = modelColor;
        SwingWorker<BufferedImage, Void> worker = new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() throws Exception {
                Mesh mesh = FModelThumbnailRenderer.loadMesh(entry.getObjPath());
                return FModelThumbnailRenderer.render(mesh, size, 0f, color);
            }

            @Override
            protected void done() {
                try {
                    entry.setThumbnail(get());
                    fireEntryChanged(entry);
                    repaint();
                } catch (Exception ex) {
                    // OBJ fehlt/kaputt — Eintrag bleibt ohne Vorschau, Textlabel wird trotzdem angezeigt.
                }
            }
        };
        worker.execute();
    }

    private void fireEntryChanged(FModelEntry entry) {
        ComboBoxModel m = getModel();
        if (m instanceof DefaultFModelComboModel) {
            ((DefaultFModelComboModel) m).fireEntryChanged(entry);
        }
    }

    // ------------------------------------------------------------------- Spin-Animation

    private void ensureSpinRunning() {
        if (spinEnabled && popupOpen && getSelectedEntry() != null) {
            if (!angleTimer.isRunning()) {
                angleTimer.start();
            }
        } else {
            angleTimer.stop();
        }
    }

    private void tickSpin() {
        if (!spinEnabled || !popupOpen) {
            angleTimer.stop();
            return;
        }
        FModelEntry sel = getSelectedEntry();
        if (sel == null || sel.getObjPath() == null) {
            return;
        }
        spinAngleRad += Math.toRadians(spinSpeedDegPerTick);
        requestSpinFrame(sel, spinAngleRad);
    }

    private void requestSpinFrame(FModelEntry entry, float angle) {
        synchronized (this) {
            pendingEntry = entry;
            pendingAngle = angle;
            dirty = true;
            notifyAll();
        }
    }

    private void spinRenderLoop() {
        while (running) {
            FModelEntry entry;
            float angle;
            synchronized (this) {
                while (!dirty && running) {
                    try {
                        wait();
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (!running) {
                    return;
                }
                dirty = false;
                entry = pendingEntry;
                angle = pendingAngle;
            }
            if (entry == null || entry.getObjPath() == null) {
                continue;
            }
            final FModelEntry fEntry = entry;
            final float fAngle = angle;
            try {
                Mesh mesh = FModelThumbnailRenderer.loadMesh(entry.getObjPath());
                final BufferedImage img = FModelThumbnailRenderer.render(
                        mesh, Math.max(8, thumbnailSize) * RENDER_OVERSAMPLE, angle, modelColor);
                SwingUtilities.invokeLater(() -> {
                    fEntry.setThumbnail(img);
                    fEntry.setRotationY(fAngle);
                    repaint();
                });
            } catch (Exception ignored) {
                // Datei zwischenzeitlich nicht lesbar — naechster Tick versucht es erneut.
            }
        }
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        running = false;
        synchronized (this) {
            notifyAll();
        }
        angleTimer.stop();
    }

    // ----------------------------------------------------------------- Bean-Properties

    public int getThumbnailSize() {
        return thumbnailSize;
    }

    public void setThumbnailSize(int size) {
        this.thumbnailSize = Math.max(12, size);
        revalidate();
        repaint();
    }

    public boolean isSpinEnabled() {
        return spinEnabled;
    }

    public void setSpinEnabled(boolean spinEnabled) {
        this.spinEnabled = spinEnabled;
        ensureSpinRunning();
    }

    public float getSpinSpeedDegPerTick() {
        return spinSpeedDegPerTick;
    }

    public void setSpinSpeedDegPerTick(float v) {
        this.spinSpeedDegPerTick = Math.max(0.05f, v);
    }

    public Color getModelColor() {
        return modelColor;
    }

    public void setModelColor(Color c) {
        this.modelColor = c;
    }
}
