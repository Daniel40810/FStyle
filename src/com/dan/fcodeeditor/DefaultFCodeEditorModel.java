package com.dan.fcodeeditor;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Mutable Standard-Implementierung von {@link FCodeEditorModel}. */
public class DefaultFCodeEditorModel implements FCodeEditorModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private String text = "";
    private FCodeLanguage language = FCodeLanguage.SQL;

    public DefaultFCodeEditorModel() { }

    public DefaultFCodeEditorModel(String text, FCodeLanguage language) {
        this.text = text != null ? text : "";
        this.language = language != null ? language : FCodeLanguage.SQL;
    }

    @Override
    public String getText() {
        return text;
    }

    @Override
    public void setText(String text) {
        String newText = text != null ? text : "";
        if (newText.equals(this.text)) return;
        String old = this.text;
        this.text = newText;
        pcs.firePropertyChange("text", old, newText);
    }

    @Override
    public FCodeLanguage getLanguage() {
        return language;
    }

    @Override
    public void setLanguage(FCodeLanguage language) {
        FCodeLanguage newLang = language != null ? language : FCodeLanguage.PLAIN_TEXT;
        if (newLang == this.language) return;
        FCodeLanguage old = this.language;
        this.language = newLang;
        pcs.firePropertyChange("language", old, newLang);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
