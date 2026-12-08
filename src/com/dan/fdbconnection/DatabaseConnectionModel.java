package com.dan.fdbconnection;

import java.beans.PropertyChangeListener;

/**
 * Model-Vertrag für {@link FDatabaseConnectionPanel}.
 *
 * <p>Hält Host/Port/Service (getrennt), die daraus abgeleitete JDBC-URL,
 * Zugangsdaten, Treiberklasse und den aktuellen {@link FConnectionState}.
 * Änderungen propagieren per {@link PropertyChangeListener}, damit das Panel
 * bei Datenänderung neu zeichnet, ohne selbst Feld-Kenntnis zu brauchen.</p>
 */
public interface DatabaseConnectionModel {

    String PROP_HOST = "host";
    String PROP_PORT = "port";
    String PROP_SERVICE = "service";
    String PROP_USER = "user";
    String PROP_PASSWORD = "password";
    String PROP_DRIVER_CLASS = "driverClass";
    String PROP_SAVE_PASSWORD = "savePassword";
    String PROP_PROFILE_NAME = "profileName";
    String PROP_STATE = "state";
    String PROP_LAST_ERROR = "lastError";

    String getHost();
    void setHost(String host);

    int getPort();
    void setPort(int port);

    String getService();
    void setService(String service);

    String getUser();
    void setUser(String user);

    String getPassword();
    void setPassword(String password);

    String getDriverClass();
    void setDriverClass(String driverClass);

    boolean isSavePassword();
    void setSavePassword(boolean savePassword);

    /** Name des aktiven Profils, oder {@code null} bei einer noch nicht gespeicherten Verbindung. */
    String getProfileName();
    void setProfileName(String profileName);

    /** Baut die JDBC-Thin-URL aus Host/Port/Service: {@code jdbc:oracle:thin:@//host:port/service}. */
    String buildUrl();

    FConnectionState getState();
    void setState(FConnectionState state);

    /** Klartext der letzten Fehlermeldung (SQLException-Message), oder {@code null}. */
    String getLastError();
    void setLastError(String lastError);

    void addPropertyChangeListener(PropertyChangeListener l);
    void removePropertyChangeListener(PropertyChangeListener l);
}
