package com.dan.fcodeeditor;

import java.beans.PropertyChangeListener;

/**
 * Datenmodell für {@link FCodeEditor}: Quelltext + Sprache. Die Komponente
 * synchronisiert ihr internes {@code JTextPane}-Dokument bidirektional mit
 * diesem Model — {@code setModel(...)} ist der primäre Daten-API-Vertrag.
 */
public interface FCodeEditorModel {

    String getText();
    void setText(String text);

    FCodeLanguage getLanguage();
    void setLanguage(FCodeLanguage language);

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
