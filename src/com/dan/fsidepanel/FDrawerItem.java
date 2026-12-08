package com.dan.fsidepanel;

/** Ein Navigationseintrag im {@link FSidePanel}. */
public interface FDrawerItem {

    String getLabel();

    /** Optionaler Zähler-Badge — darf {@code null} liefern. */
    Integer getBadgeCount();

    class DefaultFDrawerItem implements FDrawerItem {
        private final String label;
        private final Integer badgeCount;

        public DefaultFDrawerItem(String label) {
            this(label, null);
        }

        public DefaultFDrawerItem(String label, Integer badgeCount) {
            this.label = label;
            this.badgeCount = badgeCount;
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public Integer getBadgeCount() {
            return badgeCount;
        }
    }
}
