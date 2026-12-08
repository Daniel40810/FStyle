package com.dan.f3deditor;

/**
 * Formatiert Exception-Ketten fuer FOptionPane-Fehlermeldungen. Oracle-Fehler
 * (ORA-xxxxx) stecken oft in der SQLException-Ursache einer
 * GeometryDAOException, nicht in deren eigener getMessage() - diese Klasse
 * haengt die Ursachenkette lesbar an, statt nur die aeusserste Meldung zu zeigen.
 */
final class ErrorMessages {

    private static final int MAX_CHAIN_DEPTH = 4;

    private ErrorMessages() {
    }

    static String format(Throwable t) {
        if (t == null) {
            return "Unbekannter Fehler";
        }
        StringBuilder sb = new StringBuilder();
        Throwable current = t;
        int depth = 0;
        Throwable last = null;
        while (current != null && depth < MAX_CHAIN_DEPTH) {
            String msg = current.getMessage();
            if (msg == null || msg.trim().isEmpty()) {
                msg = current.getClass().getSimpleName();
            }
            if (depth > 0) {
                sb.append("\nUrsache: ");
            }
            sb.append(msg);
            last = current;
            current = current.getCause();
            depth++;
        }
        if (current != null && current != last) {
            sb.append("\n...");
        }
        return sb.toString();
    }
}
