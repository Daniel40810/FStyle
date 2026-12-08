package com.dan.fthreedviewer;

import com.dan.rayphong.PhongMaterial;

import java.awt.Color;

/** Materialcharakter — delegiert 1:1 an die bewährten Presets aus {@code com.dan.rayphong.PhongMaterial}. */
public enum FMaterialPreset {
    STANDARD {
        @Override
        public PhongMaterial build(Color baseColor) {
            return PhongMaterial.standard(baseColor);
        }
    },
    MATTE {
        @Override
        public PhongMaterial build(Color baseColor) {
            return PhongMaterial.matte(baseColor);
        }
    },
    GLOSSY {
        @Override
        public PhongMaterial build(Color baseColor) {
            return PhongMaterial.glossy(baseColor);
        }
    };

    public abstract PhongMaterial build(Color baseColor);
}
