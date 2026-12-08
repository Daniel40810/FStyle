package com.dan.fcodeeditor;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.Scrollable;
import javax.swing.Timer;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Syntax-Highlighting-Editor im F-Style (Laboratory Dark) für Query-Builder-
 * und Config-Editor-Einsatz. Basiert intern auf {@code JTextPane} (Caret,
 * Auswahl, Undo/Redo, Scrolling kommen dadurch "geschenkt"), ergänzt um:
 * Zeilennummern-Gutter, sanft nachlaufende aktuelle-Zeile-Hervorhebung,
 * Status-Fußleiste (Sprache/Zeile/Spalte/Zeichenzahl) und einen regelbasierten
 * Tokenizer je {@link FCodeLanguage}.
 * <p>
 * Rendert Text/Sprache ausschließlich aus dem gebundenen {@link FCodeEditorModel} —
 * Model austauschbar, Komponente bindet sich automatisch um.
 */
public class FCodeEditor extends JComponent {

    private FCodeEditorModel model;

    private final JTextPane textPane = new JTextPane();
    private final NoWrapPanel textHost = new NoWrapPanel(textPane);
    private final JScrollPane scrollPane = new JScrollPane(textHost);
    private final FGutter gutter = new FGutter();
    private final JLabel statusLabel = new JLabel(" ");

    private final Map<FTokenType, AttributeSet> attrCache = new HashMap<>();
    private final Set<String> customKeywords = new HashSet<>();
    private FTokenType customKeywordType = FTokenType.CUSTOM;

    private Color background = new Color(0x12, 0x14, 0x1E);
    private Color plainTextColor = new Color(0xEA, 0xFB, 0xFF);
    private Color keywordColor = new Color(0x00, 0xD8, 0xCE);
    private Color stringColor = new Color(0xFF, 0x8C, 0x5A);
    private Color numberColor = new Color(0xB0, 0x8C, 0xFF);
    private Color commentColor = new Color(0x6E, 0x82, 0x8C);
    private Color operatorColor = new Color(0xE0, 0xE8, 0xEC);
    private Color punctuationColor = new Color(0xA0, 0xB0, 0xB8);
    private Color keyColor = new Color(0x8B, 0xD8, 0xFF);
    private Color customColor = new Color(0xC7, 0x2A, 0x4E);
    private Color gutterBackground = new Color(0x0C, 0x0E, 0x16);
    private Color gutterTextColor = new Color(0x5A, 0x6A, 0x74);
    private Color currentLineHighlight = new Color(0x00, 0xB5, 0xAD, 30);
    private Color caretColor = new Color(0x00, 0xB5, 0xAD);
    private Color selectionColor = new Color(0x00, 0xB5, 0xAD, 90);
    private Color glassRim = new Color(140, 200, 255, 150);

    private boolean showLineNumbers = true;
    private boolean animated = true;

    // Sanft nachlaufende aktuelle-Zeile-Markierung
    private Timer timer;
    private float currentLineY = 0f;
    private float targetLineY = 0f;
    private int currentLineHeight = 16;

    private boolean syncingFromModel = false;
    private boolean syncingFromDocument = false;

    private final PropertyChangeListener modelListener = new PropertyChangeListener() {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            if (syncingFromDocument) return;
            if ("text".equals(evt.getPropertyName())) {
                pushModelTextToDocument();
            } else if ("language".equals(evt.getPropertyName())) {
                reapplyHighlighting();
                statusLabel.repaint();
            }
        }
    };

    public FCodeEditor() {
        this(new DefaultFCodeEditorModel("", FCodeLanguage.SQL));
    }

    public FCodeEditor(FCodeEditorModel model) {
        setLayout(new BorderLayout());
        setOpaque(true);
        buildUi();
        rebuildAttributeSets();
        setModel(model);
        installTimer();
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    }

    // ------------------------------------------------------------------
    // Aufbau
    // ------------------------------------------------------------------

    private void buildUi() {
        textPane.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        textPane.setOpaque(true);
        textPane.setCaretColor(caretColor);
        textPane.setSelectionColor(selectionColor);
        textPane.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

        scrollPane.setRowHeaderView(gutter);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setOpaque(false);

        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));

        add(scrollPane, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        textPane.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onDocumentChanged(); }
            @Override public void removeUpdate(DocumentEvent e) { onDocumentChanged(); }
            @Override public void changedUpdate(DocumentEvent e) { /* Attribut-Änderungen ignorieren */ }
        });

        textPane.addCaretListener(new CaretListener() {
            @Override
            public void caretUpdate(CaretEvent e) {
                updateStatusAndCurrentLine();
            }
        });
    }

    private boolean highlightScheduled = false;

    private void onDocumentChanged() {
        syncDocumentTextToModel();
        gutter.revalidate();
        gutter.repaint();
        updateStatusAndCurrentLine();
        // Attribut-Änderungen dürfen nicht innerhalb der laufenden Dokument-Notification
        // erfolgen (AbstractDocument verweigert das Write-Lock) -> auf den nächsten EDT-Tick
        // verschieben. Mehrfach-Tastendrücke koaleszieren zu einem Highlight-Durchlauf.
        if (!highlightScheduled) {
            highlightScheduled = true;
            javax.swing.SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    highlightScheduled = false;
                    reapplyHighlighting();
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FCodeEditorModel getModel() {
        return model;
    }

    public void setModel(FCodeEditorModel newModel) {
        if (newModel == null) throw new IllegalArgumentException("model darf nicht null sein");
        if (this.model == newModel) return;
        if (this.model != null) this.model.removePropertyChangeListener(modelListener);
        this.model = newModel;
        this.model.addPropertyChangeListener(modelListener);
        pushModelTextToDocument();
        reapplyHighlighting();
        updateStatusAndCurrentLine();
    }

    private void pushModelTextToDocument() {
        String modelText = model.getText();
        if (modelText.equals(currentDocumentText())) return;
        syncingFromModel = true;
        try {
            textPane.setText(modelText);
        } finally {
            syncingFromModel = false;
        }
    }

    private void syncDocumentTextToModel() {
        if (syncingFromModel) return;
        syncingFromDocument = true;
        try {
            model.setText(currentDocumentText());
        } finally {
            syncingFromDocument = false;
        }
    }

    private String currentDocumentText() {
        StyledDocument doc = textPane.getStyledDocument();
        try {
            return doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            return "";
        }
    }

    // ------------------------------------------------------------------
    // Bean-Properties: Text & Sprache (Komfort-Delegation)
    // ------------------------------------------------------------------

    public String getText() { return model.getText(); }
    public void setText(String text) { model.setText(text); }

    public FCodeLanguage getLanguage() { return model.getLanguage(); }
    public void setLanguage(FCodeLanguage language) { model.setLanguage(language); }

    public void setCustomKeywords(Set<String> keywords, FTokenType asType) {
        customKeywords.clear();
        if (keywords != null) {
            for (String k : keywords) customKeywords.add(k.toUpperCase());
        }
        customKeywordType = asType != null ? asType : FTokenType.CUSTOM;
        reapplyHighlighting();
    }

    public boolean isEditable() { return textPane.isEditable(); }
    public void setEditable(boolean editable) { textPane.setEditable(editable); }

    // ------------------------------------------------------------------
    // Bean-Properties: Farben/Font/Gutter
    // ------------------------------------------------------------------

    public Color getBackgroundColor() { return background; }
    public void setBackgroundColor(Color c) {
        this.background = c;
        textPane.setBackground(c);
        setOpaque(true);
        repaint();
    }

    public Color getPlainTextColor() { return plainTextColor; }
    public void setPlainTextColor(Color c) { this.plainTextColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getKeywordColor() { return keywordColor; }
    public void setKeywordColor(Color c) { this.keywordColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getStringColor() { return stringColor; }
    public void setStringColor(Color c) { this.stringColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getNumberColor() { return numberColor; }
    public void setNumberColor(Color c) { this.numberColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getCommentColor() { return commentColor; }
    public void setCommentColor(Color c) { this.commentColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getOperatorColor() { return operatorColor; }
    public void setOperatorColor(Color c) { this.operatorColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getPunctuationColor() { return punctuationColor; }
    public void setPunctuationColor(Color c) { this.punctuationColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getKeyColor() { return keyColor; }
    public void setKeyColor(Color c) { this.keyColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getCustomColor() { return customColor; }
    public void setCustomColor(Color c) { this.customColor = c; rebuildAttributeSets(); reapplyHighlighting(); }

    public Color getGutterBackground() { return gutterBackground; }
    public void setGutterBackground(Color c) { this.gutterBackground = c; gutter.repaint(); }

    public Color getGutterTextColor() { return gutterTextColor; }
    public void setGutterTextColor(Color c) { this.gutterTextColor = c; gutter.repaint(); }

    public Color getCurrentLineHighlight() { return currentLineHighlight; }
    public void setCurrentLineHighlight(Color c) { this.currentLineHighlight = c; repaint(); }

    public Color getCaretColor() { return caretColor; }
    public void setCaretColor(Color c) { this.caretColor = c; textPane.setCaretColor(c); }

    public Color getSelectionColor() { return selectionColor; }
    public void setSelectionColor(Color c) { this.selectionColor = c; textPane.setSelectionColor(c); }

    public Color getGlassRim() { return glassRim; }
    public void setGlassRim(Color c) { this.glassRim = c; repaint(); }

    public Font getEditorFont() { return textPane.getFont(); }
    public void setEditorFont(Font font) {
        textPane.setFont(font);
        gutter.revalidate();
        gutter.repaint();
        revalidate();
    }

    public boolean isShowLineNumbers() { return showLineNumbers; }
    public void setShowLineNumbers(boolean v) {
        this.showLineNumbers = v;
        scrollPane.setRowHeaderView(v ? gutter : null);
        revalidate();
    }

    public boolean isAnimated() { return animated; }
    public void setAnimated(boolean v) {
        this.animated = v;
        if (!v && timer != null) timer.stop();
    }

    // ------------------------------------------------------------------
    // Highlighting
    // ------------------------------------------------------------------

    private void rebuildAttributeSets() {
        attrCache.clear();
        attrCache.put(FTokenType.PLAIN, attr(plainTextColor, false));
        attrCache.put(FTokenType.KEYWORD, attr(keywordColor, true));
        attrCache.put(FTokenType.STRING, attr(stringColor, false));
        attrCache.put(FTokenType.NUMBER, attr(numberColor, false));
        attrCache.put(FTokenType.COMMENT, attrItalic(commentColor));
        attrCache.put(FTokenType.OPERATOR, attr(operatorColor, false));
        attrCache.put(FTokenType.PUNCTUATION, attr(punctuationColor, false));
        attrCache.put(FTokenType.KEY, attr(keyColor, true));
        attrCache.put(FTokenType.CUSTOM, attr(customColor, true));
    }

    private static AttributeSet attr(Color c, boolean bold) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setForeground(a, c);
        StyleConstants.setBold(a, bold);
        return a;
    }

    private static AttributeSet attrItalic(Color c) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setForeground(a, c);
        StyleConstants.setItalic(a, true);
        return a;
    }

    private void reapplyHighlighting() {
        StyledDocument doc = textPane.getStyledDocument();
        String text = currentDocumentText();
        if (text.isEmpty()) return;

        doc.setCharacterAttributes(0, text.length(), attrCache.get(FTokenType.PLAIN), true);

        List<FToken> tokens = model.getLanguage().getTokenizer().tokenize(text);
        for (FToken t : tokens) {
            AttributeSet a = attrCache.get(t.getType());
            if (a != null) {
                doc.setCharacterAttributes(t.getStart(), t.getLength(), a, true);
            }
        }
        if (!customKeywords.isEmpty()) {
            applyCustomKeywordHighlight(doc, text);
        }
    }

    private void applyCustomKeywordHighlight(StyledDocument doc, String text) {
        AttributeSet a = attrCache.get(customKeywordType);
        if (a == null) return;
        int len = text.length();
        int i = 0;
        while (i < len) {
            char c = text.charAt(i);
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                int j = i + 1;
                while (j < len && (Character.isLetterOrDigit(text.charAt(j)) || text.charAt(j) == '_')) j++;
                String word = text.substring(start, j);
                if (customKeywords.contains(word.toUpperCase())) {
                    doc.setCharacterAttributes(start, j - start, a, true);
                }
                i = j;
            } else {
                i++;
            }
        }
    }

    // ------------------------------------------------------------------
    // Status-Fußleiste + aktuelle-Zeile-Animation
    // ------------------------------------------------------------------

    private void updateStatusAndCurrentLine() {
        int caretPos = textPane.getCaretPosition();
        Element root = textPane.getDocument().getDefaultRootElement();
        int lineIdx = root.getElementIndex(caretPos);
        Element line = root.getElement(lineIdx);
        int col = caretPos - line.getStartOffset() + 1;
        int charCount = textPane.getDocument().getLength();

        statusLabel.setText(model.getLanguage().getLabel() + "   ·   Zeile " + (lineIdx + 1)
                + ", Spalte " + col + "   ·   " + charCount + " Zeichen");

        try {
            Rectangle2D r = textPane.modelToView2D(caretPos);
            if (r != null) {
                targetLineY = (float) r.getY();
                currentLineHeight = r.getHeight() > 0 ? (int) r.getHeight() : currentLineHeight;
            }
        } catch (BadLocationException ignored) {
            // Caret-Position temporär ungültig (z. B. während Textaustausch) -> Ziel unverändert lassen.
        }
        ensureRunning();
    }

    private void installTimer() {
        timer = new Timer(16, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                float diff = targetLineY - currentLineY;
                if (Math.abs(diff) > 0.5f) {
                    currentLineY += diff * 0.28f;
                    textHost.repaint();
                } else {
                    currentLineY = targetLineY;
                    textHost.repaint();
                    timer.stop();
                }
            }
        });
    }

    private void ensureRunning() {
        if (animated && timer != null && !timer.isRunning()) {
            timer.start();
        } else if (!animated) {
            currentLineY = targetLineY;
            textHost.repaint();
        }
    }

    // ------------------------------------------------------------------
    // Äußerer Glas-Rahmen
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(background);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
            g2.setStroke(new BasicStroke(1.4f));
            g2.setColor(glassRim);
            g2.draw(new RoundRectangle2D.Float(0.7f, 0.7f, getWidth() - 1.4f, getHeight() - 1.4f, 10, 10));
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    // ------------------------------------------------------------------
    // Zeilennummern-Gutter
    // ------------------------------------------------------------------

    private final class FGutter extends JComponent {
        FGutter() {
            setOpaque(true);
        }

        @Override
        public Dimension getPreferredSize() {
            Element root = textPane.getDocument().getDefaultRootElement();
            int lines = Math.max(1, root.getElementCount());
            FontMetrics fm = getFontMetrics(textPane.getFont());
            int digits = Integer.toString(lines).length();
            int w = fm.charWidth('0') * Math.max(2, digits) + 18;
            return new Dimension(w, textPane.getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(gutterBackground);
                g2.fillRect(0, 0, getWidth(), getHeight());

                Element root = textPane.getDocument().getDefaultRootElement();
                int lineCount = root.getElementCount();
                FontMetrics fm = textPane.getFontMetrics(textPane.getFont());
                Rectangle clip = g2.getClipBounds();

                g2.setFont(textPane.getFont());
                for (int i = 0; i < lineCount; i++) {
                    Element line = root.getElement(i);
                    try {
                        Rectangle2D r = textPane.modelToView2D(line.getStartOffset());
                        if (r == null) continue;
                        int ry = (int) r.getY();
                        int rh = (int) r.getHeight();
                        if (clip != null && (ry + rh < clip.y || ry > clip.y + clip.height)) continue;
                        String num = Integer.toString(i + 1);
                        int strW = fm.stringWidth(num);
                        g2.setColor(gutterTextColor);
                        g2.drawString(num, getWidth() - strW - 8, ry + fm.getAscent());
                    } catch (BadLocationException ignored) {
                        // Zeile temporär außerhalb des gültigen Dokuments -> überspringen.
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }

    // ------------------------------------------------------------------
    // Wrapper-Panel: verhindert Zeilenumbruch (horizontales Scrollen statt Wrap)
    // ------------------------------------------------------------------

    private final class NoWrapPanel extends JPanel implements Scrollable {
        NoWrapPanel(JTextPane pane) {
            super(new BorderLayout());
            setOpaque(false);
            add(pane, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                if (currentLineHighlight != null && currentLineHighlight.getAlpha() > 0) {
                    g2.setColor(currentLineHighlight);
                    g2.fillRect(0, Math.round(currentLineY), getWidth(), currentLineHeight);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return false; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
