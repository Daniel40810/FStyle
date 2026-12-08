package com.dan.fdal.text;

import com.dan.fdal.FDataAccessException;

/**
 * Unchecked-Fehler aus der FDAL-Text-Erweiterung (CTXSYS-Volltextsuche).
 *
 * Erweitert {@link FDataAccessException}, damit bestehender FDAL-Fehlerbehandlungscode
 * (z. B. {@code catch (FDataAccessException e)}) auch Volltextsuche-Fehler abdeckt,
 * ohne dass Aufrufer zwei Exception-Typen unterscheiden müssen.
 */
public class FTextSearchException extends FDataAccessException {

    public FTextSearchException(String message) {
        super(message);
    }

    public FTextSearchException(String message, Throwable cause) {
        super(message, cause);
    }
}
