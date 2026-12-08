package com.dan.ftogglegroup;

/** Eine einzelne Option innerhalb einer {@link FToggleGroup}. */
public interface FToggleOption {

    String getLabel();

    class DefaultFToggleOption implements FToggleOption {
        private final String label;

        public DefaultFToggleOption(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() {
            return label;
        }
    }
}
