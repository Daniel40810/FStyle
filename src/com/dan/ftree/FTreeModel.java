package com.dan.ftree;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;

/**
 * FTreeModel — Datenmodell f&uuml;r {@link FTree}.
 *
 * <p>Eigenst&auml;ndige Modell-Klasse (vom Nutzer gew&uuml;nscht). Erbt von
 * {@link DefaultTreeModel} und bleibt damit voll kompatibel zu jedem
 * Standard-{@code JTree}, bringt aber bequeme Aufbau-Helfer mit.</p>
 *
 * <p>Der Name lautet bewusst <b>FTreeModel</b> (nicht {@code TreeModel}),
 * damit es nicht mit dem Interface {@code javax.swing.tree.TreeModel}
 * kollidiert und sich nahtlos in die {@code F*}-Namenskonvention der
 * Bibliothek einf&uuml;gt.</p>
 *
 * <p>Der parameterlose Konstruktor baut einen kleinen Beispiel-Baum
 * (LLM-Agent-Thema) auf — praktisch f&uuml;r die NetBeans-Palette-Vorschau
 * und Demos. Keine externen Abh&auml;ngigkeiten, nur Java SE Swing.</p>
 *
 * @author com.dan
 */
public class FTreeModel extends DefaultTreeModel {

    /** Erstellt das Modell mit einem Beispiel-Baum. */
    public FTreeModel() {
        super(buildSampleRoot());
    }

    /** Erstellt das Modell mit eigener Wurzel. */
    public FTreeModel(TreeNode root) {
        super(root);
    }

    /** Erstellt das Modell mit eigener Wurzel und Children-Strategie. */
    public FTreeModel(TreeNode root, boolean asksAllowsChildren) {
        super(root, asksAllowsChildren);
    }

    // ============================================================== Aufbau-Helfer

    /**
     * Erzeugt einen Knoten samt optionaler Kinder in einem Aufruf.
     * <pre>
     * node("Tools", node("Web-Suche"), node("Datei lesen"));
     * </pre>
     */
    public static DefaultMutableTreeNode node(String text,
                                              DefaultMutableTreeNode... children) {
        DefaultMutableTreeNode n = new DefaultMutableTreeNode(text);
        if (children != null) {
            for (DefaultMutableTreeNode c : children) {
                if (c != null) {
                    n.add(c);
                }
            }
        }
        return n;
    }

    /**
     * H&auml;ngt ein neues Textkind an und meldet die &Auml;nderung am Modell.
     * @return der neu erzeugte Kindknoten
     */
    public DefaultMutableTreeNode addChild(DefaultMutableTreeNode parent, String text) {
        DefaultMutableTreeNode child = new DefaultMutableTreeNode(text);
        insertNodeInto(child, parent, parent.getChildCount());
        return child;
    }

    /** Setzt eine komplett neue Wurzel und benachrichtigt H&ouml;rer. */
    public void setRootNode(TreeNode root) {
        setRoot(root);
    }

    /** Gibt die Wurzel typsicher zur&uuml;ck (oder {@code null}). */
    public DefaultMutableTreeNode getRootNode() {
        Object r = getRoot();
        return (r instanceof DefaultMutableTreeNode)
                ? (DefaultMutableTreeNode) r : null;
    }

    // ============================================================== Beispiel-Baum

    private static DefaultMutableTreeNode buildSampleRoot() {
        return node("Agent",
                node("Unterhaltungen",
                        node("Heute"),
                        node("Diese Woche"),
                        node("Archiv")),
                node("Werkzeuge",
                        node("Web-Suche"),
                        node("Code ausf\u00FChren"),
                        node("Datei lesen")),
                node("Ged\u00E4chtnis",
                        node("Notizen"),
                        node("Pr\u00E4ferenzen")),
                node("Einstellungen"));
    }
}
