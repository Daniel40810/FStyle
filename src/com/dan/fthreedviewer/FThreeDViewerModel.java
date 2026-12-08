package com.dan.fthreedviewer;

import java.awt.Color;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Datenmodell für {@link FThreeDViewer}: welche Geometrie, welches Material. */
public interface FThreeDViewerModel {

    FMeshSource getMeshSource();

    void setMeshSource(FMeshSource source);

    /** Pfad zur .obj-Datei — nur relevant wenn {@code getMeshSource() == FMeshSource.OBJ}. */
    String getObjPath();

    void setObjPath(String path);

    Color getBaseColor();

    void setBaseColor(Color color);

    FMaterialPreset getMaterialPreset();

    void setMaterialPreset(FMaterialPreset preset);

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);

    class DefaultFThreeDViewerModel implements FThreeDViewerModel {

        private FMeshSource meshSource = FMeshSource.SPHERE;
        private String objPath;
        private Color baseColor = new Color(0x00, 0xB5, 0xAD);
        private FMaterialPreset materialPreset = FMaterialPreset.STANDARD;
        private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

        public DefaultFThreeDViewerModel() {
        }

        @Override
        public FMeshSource getMeshSource() {
            return meshSource;
        }

        @Override
        public void setMeshSource(FMeshSource source) {
            this.meshSource = source == null ? FMeshSource.SPHERE : source;
            pcs.firePropertyChange("changed", null, this.meshSource);
        }

        @Override
        public String getObjPath() {
            return objPath;
        }

        @Override
        public void setObjPath(String path) {
            this.objPath = path;
            pcs.firePropertyChange("changed", null, path);
        }

        @Override
        public Color getBaseColor() {
            return baseColor;
        }

        @Override
        public void setBaseColor(Color color) {
            this.baseColor = color == null ? Color.GRAY : color;
            pcs.firePropertyChange("changed", null, this.baseColor);
        }

        @Override
        public FMaterialPreset getMaterialPreset() {
            return materialPreset;
        }

        @Override
        public void setMaterialPreset(FMaterialPreset preset) {
            this.materialPreset = preset == null ? FMaterialPreset.STANDARD : preset;
            pcs.firePropertyChange("changed", null, this.materialPreset);
        }

        @Override
        public void addPropertyChangeListener(PropertyChangeListener l) {
            pcs.addPropertyChangeListener(l);
        }

        @Override
        public void removePropertyChangeListener(PropertyChangeListener l) {
            pcs.removePropertyChangeListener(l);
        }
    }
}
