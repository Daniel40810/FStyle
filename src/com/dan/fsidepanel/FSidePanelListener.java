package com.dan.fsidepanel;

import java.util.EventListener;

/** Wird bei Item-Auswahl und Öffnen/Schließen des Panels benachrichtigt. */
public interface FSidePanelListener extends EventListener {
    void itemSelected(int index);

    void openStateChanged(boolean open);
}
