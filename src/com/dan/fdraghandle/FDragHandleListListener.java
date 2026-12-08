package com.dan.fdraghandle;

import java.util.EventListener;

/** Wird benachrichtigt, wenn der Nutzer eine Zeile per Drag umsortiert hat. */
public interface FDragHandleListListener extends EventListener {
    void itemsReordered(int fromIndex, int toIndex);
}
