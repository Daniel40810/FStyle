package com.dan.fsonarscope;

/**
 * Leere Standard-Implementierung von {@link FSonarScopeListener} — nur die
 * benoetigten Methoden ueberschreiben.
 */
public abstract class FSonarScopeAdapter implements FSonarScopeListener {

    @Override
    public void contactSelected(FSonarScope source, FSonarContact contact) {
    }

    @Override
    public void contactPainted(FSonarScope source, FSonarContact contact) {
    }

    @Override
    public void sweepCompleted(FSonarScope source) {
    }
}
