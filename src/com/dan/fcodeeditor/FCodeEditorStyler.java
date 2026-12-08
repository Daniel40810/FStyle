package com.dan.fcodeeditor;

import java.awt.Color;
import java.awt.Font;

/**
 * Styler-Preset für {@link FCodeEditor}: setzt Token-Farben, Hintergrund,
 * Gutter- und Zeilen-Highlight-Farben sowie die Editor-Schrift in einem Zug.
 */
public final class FCodeEditorStyler {

    public Color background = new Color(0x12, 0x14, 0x1E);
    public Color plainText = new Color(0xEA, 0xFB, 0xFF);
    public Color keywordColor = new Color(0x00, 0xD8, 0xCE);
    public Color stringColor = new Color(0xFF, 0x8C, 0x5A);
    public Color numberColor = new Color(0xB0, 0x8C, 0xFF);
    public Color commentColor = new Color(0x6E, 0x82, 0x8C);
    public Color operatorColor = new Color(0xE0, 0xE8, 0xEC);
    public Color punctuationColor = new Color(0xA0, 0xB0, 0xB8);
    public Color keyColor = new Color(0x8B, 0xD8, 0xFF);
    public Color customColor = new Color(0x8B, 0x00, 0x24).brighter();

    public Color gutterBackground = new Color(0x0C, 0x0E, 0x16);
    public Color gutterText = new Color(0x5A, 0x6A, 0x74);
    public Color currentLineHighlight = new Color(0x00, 0xB5, 0xAD, 30);
    public Color caretColor = new Color(0x00, 0xB5, 0xAD);
    public Color selectionColor = new Color(0x00, 0xB5, 0xAD, 90);
    public Color glassRim = new Color(140, 200, 255, 150);

    public Font font = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    public boolean showLineNumbers = true;

    public FCodeEditorStyler() { }

    public void apply(FCodeEditor editor) {
        editor.setBackgroundColor(background);
        editor.setPlainTextColor(plainText);
        editor.setKeywordColor(keywordColor);
        editor.setStringColor(stringColor);
        editor.setNumberColor(numberColor);
        editor.setCommentColor(commentColor);
        editor.setOperatorColor(operatorColor);
        editor.setPunctuationColor(punctuationColor);
        editor.setKeyColor(keyColor);
        editor.setCustomColor(customColor);
        editor.setGutterBackground(gutterBackground);
        editor.setGutterTextColor(gutterText);
        editor.setCurrentLineHighlight(currentLineHighlight);
        editor.setCaretColor(caretColor);
        editor.setSelectionColor(selectionColor);
        editor.setGlassRim(glassRim);
        editor.setEditorFont(font);
        editor.setShowLineNumbers(showLineNumbers);
    }

    /** Kompaktes Preset ohne Gutter, kleinere Schrift — für eingebettete Vorschauen. */
    public static FCodeEditorStyler compact() {
        FCodeEditorStyler s = new FCodeEditorStyler();
        s.font = new Font(Font.MONOSPACED, Font.PLAIN, 11);
        s.showLineNumbers = false;
        return s;
    }

    /** Hoher Kontrast (helleres Plain-Text/Keyword) für Beamer-/Screenshot-Nutzung. */
    public static FCodeEditorStyler highContrast() {
        FCodeEditorStyler s = new FCodeEditorStyler();
        s.background = new Color(0x08, 0x09, 0x0F);
        s.plainText = Color.WHITE;
        s.keywordColor = new Color(0x00, 0xFF, 0xEE);
        s.stringColor = new Color(0xFF, 0xB0, 0x70);
        return s;
    }
}
