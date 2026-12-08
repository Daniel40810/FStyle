package com.dan.ftogglegroup;

import java.util.EventListener;

/** Wird benachrichtigt, wenn sich die exklusive Auswahl der Gruppe ändert. */
public interface FToggleGroupListener extends EventListener {
    void selectionChanged(int selectedIndex);
}
