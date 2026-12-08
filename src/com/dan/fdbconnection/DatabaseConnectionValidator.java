package com.dan.fdbconnection;

import javax.swing.SwingWorker;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Testet eine Oracle-Verbindung asynchron (kein EDT-Freeze) mit Timeout.
 *
 * <p>Nutzt intern {@link SwingWorker} für die Swing-Integration (Ergebnis-Callback
 * läuft auf dem EDT) und kapselt den eigentlichen {@code DriverManager.getConnection}-Aufruf
 * zusätzlich in einem {@link CompletableFuture}, damit ein hängender Treiber nach
 * {@code timeoutMs} sauber als Fehler gemeldet wird (JDBC selbst kennt keinen
 * verlässlichen Connect-Timeout ohne {@code DriverManager.setLoginTimeout}, das
 * zusätzlich gesetzt wird).</p>
 */
public class DatabaseConnectionValidator {

    /** Default-Timeout für einen Verbindungstest, in Millisekunden. */
    public static final long DEFAULT_TIMEOUT_MS = 5000L;

    /** Ergebnis eines Verbindungstests. */
    public static final class Result {
        public final boolean success;
        public final String message;

        private Result(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        static Result ok() {
            return new Result(true, "Verbindung erfolgreich hergestellt.");
        }

        static Result error(String message) {
            return new Result(false, message);
        }
    }

    /** Callback für das Testergebnis, wird auf dem EDT aufgerufen. */
    public interface Callback {
        void onResult(Result result);
    }

    private long timeoutMs = DEFAULT_TIMEOUT_MS;
    private SwingWorker<Result, Void> currentWorker;

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = Math.max(500L, timeoutMs);
    }

    /** Bricht einen ggf. laufenden Test ab (best effort — JDBC-Connects sind nicht immer unterbrechbar). */
    public void cancelRunning() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }

    /**
     * Startet den Verbindungstest im Hintergrund und ruft {@code callback} auf dem EDT auf.
     */
    public void testConnection(String url, String user, String password, String driverClass, Callback callback) {
        cancelRunning();

        currentWorker = new SwingWorker<Result, Void>() {
            @Override
            protected Result doInBackground() {
                return attemptConnect(url, user, password, driverClass, timeoutMs);
            }

            @Override
            protected void done() {
                Result r;
                try {
                    r = get();
                } catch (java.util.concurrent.CancellationException ce) {
                    return; // abgebrochen -> kein Callback (neuer Test läuft bereits)
                } catch (InterruptedException | ExecutionException e) {
                    r = Result.error(rootMessage(e));
                }
                callback.onResult(r);
            }
        };
        currentWorker.execute();
    }

    private static Result attemptConnect(String url, String user, String password,
                                          String driverClass, long timeoutMs) {
        if (driverClass != null && !driverClass.trim().isEmpty()) {
            try {
                Class.forName(driverClass.trim());
            } catch (ClassNotFoundException e) {
                return Result.error("Treiberklasse nicht gefunden: " + driverClass);
            }
        }

        int timeoutSec = (int) Math.max(1, timeoutMs / 1000L);
        DriverManager.setLoginTimeout(timeoutSec);

        CompletableFuture<Result> future = CompletableFuture.supplyAsync(() -> {
            try (Connection c = DriverManager.getConnection(url, user, password)) {
                return c.isValid(timeoutSec) ? Result.ok()
                        : Result.error("Verbindung nicht gültig (isValid() lieferte false).");
            } catch (SQLException e) {
                return Result.error(sqlMessage(e));
            }
        });

        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException te) {
            future.cancel(true);
            return Result.error("Zeitüberschreitung nach " + timeoutMs + " ms — keine Antwort vom Server.");
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            return Result.error(rootMessage(e));
        }
    }

    private static String sqlMessage(SQLException e) {
        String msg = e.getMessage();
        return (msg == null || msg.trim().isEmpty())
                ? ("SQL-Fehler (ORA-Code " + e.getErrorCode() + ")")
                : msg.trim();
    }

    private static String rootMessage(Throwable t) {
        Throwable cause = t;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String msg = cause.getMessage();
        return (msg == null || msg.trim().isEmpty()) ? cause.getClass().getSimpleName() : msg.trim();
    }
}
