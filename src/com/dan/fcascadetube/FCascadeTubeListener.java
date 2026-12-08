package com.dan.fcascadetube;

import java.util.List;

/**
 * Ereignisse der {@link FCascadeTube}.
 *
 * <p>Für Teil-Implementierungen steht {@link Adapter} bereit.</p>
 *
 * @author com.dan
 */
public interface FCascadeTubeListener {

    /** Die Kaskade wurde geöffnet. */
    void cascadeOpened(FCascadeTube source);

    /** Die Kaskade wurde geschlossen (auch bei Abbruch). */
    void cascadeClosed(FCascadeTube source);

    /**
     * Eine Ebene tiefer: {@code node} wurde geöffnet und sein Röhrchen füllt sich.
     *
     * @param depth Tiefe des neuen Röhrchens (0 = erstes)
     */
    void levelEntered(FCascadeTube source, FCascadeNode node, int depth);

    /**
     * Eine Ebene zurück.
     *
     * @param depth Tiefe, auf die zurückgesprungen wurde
     */
    void levelLeft(FCascadeTube source, int depth);

    /**
     * Die endgültige Auswahl steht fest.
     *
     * @param node der gewählte Knoten oder {@code null}
     * @param path vollständiger Pfad ohne die Wurzel; nie {@code null}
     */
    void selectionChanged(FCascadeTube source, FCascadeNode node, List<FCascadeNode> path);

    /**
     * Eine Schicht wird gerade überflogen.
     *
     * @param node überflogener Knoten oder {@code null}, wenn der Hover endet
     */
    void nodeHovered(FCascadeTube source, FCascadeNode node);

    /** Leere Standard-Implementierung zum selektiven Überschreiben. */
    class Adapter implements FCascadeTubeListener {
        @Override public void cascadeOpened(FCascadeTube source) { }
        @Override public void cascadeClosed(FCascadeTube source) { }
        @Override public void levelEntered(FCascadeTube source, FCascadeNode node, int depth) { }
        @Override public void levelLeft(FCascadeTube source, int depth) { }
        @Override public void selectionChanged(FCascadeTube source, FCascadeNode node,
                                               List<FCascadeNode> path) { }
        @Override public void nodeHovered(FCascadeTube source, FCascadeNode node) { }
    }
}
