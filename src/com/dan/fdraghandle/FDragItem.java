package com.dan.fdraghandle;

/**
 * Ein Element in einer {@link FDragListModel}. Bewusst schlank gehalten
 * (kein generisches T), damit die Komponente ohne Typparameter
 * NetBeans-/BeanInfo-freundlich bleibt.
 */
public interface FDragItem {

    String getLabel();

    /** Optionales Kennzeichen (z. B. Layer-Sichtbarkeit) — darf {@code null} liefern. */
    Boolean getFlag();

    class DefaultFDragItem implements FDragItem {
        private final String label;
        private final Boolean flag;

        public DefaultFDragItem(String label) {
            this(label, null);
        }

        public DefaultFDragItem(String label, Boolean flag) {
            this.label = label;
            this.flag = flag;
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public Boolean getFlag() {
            return flag;
        }
    }
}
