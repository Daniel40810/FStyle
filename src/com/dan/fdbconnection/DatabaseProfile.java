package com.dan.fdbconnection;

/**
 * Unveränderliches DTO für ein gespeichertes Verbindungsprofil.
 *
 * <p>Wird von {@link ConnectionProfileManager} in einer {@code .properties}-Datei
 * abgelegt. Das Passwort ist hier absichtlich <b>nicht</b> enthalten — es liegt,
 * falls {@code savePassword == true}, separat in der Java-{@code Preferences}-API
 * (siehe {@link ConnectionProfileManager}).</p>
 */
public final class DatabaseProfile {

    private final String name;
    private final String host;
    private final int port;
    private final String service;
    private final String user;
    private final String driverClass;
    private final boolean savePassword;

    public DatabaseProfile(String name, String host, int port, String service,
                            String user, String driverClass, boolean savePassword) {
        this.name = name;
        this.host = host;
        this.port = port;
        this.service = service;
        this.user = user;
        this.driverClass = driverClass;
        this.savePassword = savePassword;
    }

    public String getName() {
        return name;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getService() {
        return service;
    }

    public String getUser() {
        return user;
    }

    public String getDriverClass() {
        return driverClass;
    }

    public boolean isSavePassword() {
        return savePassword;
    }

    /** Überträgt dieses Profil (ohne Passwort) auf ein Model. */
    public void applyTo(DatabaseConnectionModel model) {
        model.setHost(host);
        model.setPort(port);
        model.setService(service);
        model.setUser(user);
        model.setDriverClass(driverClass);
        model.setSavePassword(savePassword);
        model.setProfileName(name);
        model.setPassword("");
        model.setState(FConnectionState.IDLE);
        model.setLastError(null);
    }

    /** Erzeugt ein Profil aus dem aktuellen Zustand eines Models. */
    public static DatabaseProfile fromModel(String name, DatabaseConnectionModel model) {
        return new DatabaseProfile(name, model.getHost(), model.getPort(), model.getService(),
                model.getUser(), model.getDriverClass(), model.isSavePassword());
    }
}
