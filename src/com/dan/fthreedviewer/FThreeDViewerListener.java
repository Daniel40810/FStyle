package com.dan.fthreedviewer;

import java.util.EventListener;

/** Wird nach jedem Renderdurchlauf bzw. bei OBJ-Ladefehlern benachrichtigt. */
public interface FThreeDViewerListener extends EventListener {
    void meshLoaded(int triangleCount, long renderMillis);

    void loadError(String objPath, String message);
}
