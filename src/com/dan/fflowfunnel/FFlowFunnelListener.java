package com.dan.fflowfunnel;

import java.awt.Color;
import java.util.EventListener;

// ============================================================================
//  FFlowFunnelListener
// ============================================================================
/**
 * Benachrichtigungen vom {@link FFlowFunnel}.
 */
public interface FFlowFunnelListener extends EventListener {
    /** Eine Kammer wurde angeklickt. */
    void stageClicked(FFunnelStage stage, int index);
    /** Hover-Zustand geändert. */
    void stageHovered(FFunnelStage stage, int index);
}
