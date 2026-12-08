package com.dan.fdbconnection;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Mutable Default-Implementierung von {@link DatabaseConnectionModel}.
 */
public class DefaultDatabaseConnectionModel implements DatabaseConnectionModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private String host = "localhost";
    private int port = 1521;
    private String service = "PDBORCL";
    private String user = "";
    private String password = "";
    private String driverClass = "oracle.jdbc.OracleDriver";
    private boolean savePassword = false;
    private String profileName;
    private FConnectionState state = FConnectionState.IDLE;
    private String lastError;

    public DefaultDatabaseConnectionModel() {
    }

    public DefaultDatabaseConnectionModel(String host, int port, String service, String user) {
        this.host = host;
        this.port = port;
        this.service = service;
        this.user = user;
    }

    @Override
    public String getHost() {
        return host;
    }

    @Override
    public void setHost(String host) {
        String old = this.host;
        this.host = host;
        pcs.firePropertyChange(PROP_HOST, old, host);
    }

    @Override
    public int getPort() {
        return port;
    }

    @Override
    public void setPort(int port) {
        int old = this.port;
        this.port = port;
        pcs.firePropertyChange(PROP_PORT, old, port);
    }

    @Override
    public String getService() {
        return service;
    }

    @Override
    public void setService(String service) {
        String old = this.service;
        this.service = service;
        pcs.firePropertyChange(PROP_SERVICE, old, service);
    }

    @Override
    public String getUser() {
        return user;
    }

    @Override
    public void setUser(String user) {
        String old = this.user;
        this.user = user;
        pcs.firePropertyChange(PROP_USER, old, user);
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public void setPassword(String password) {
        String old = this.password;
        this.password = password;
        pcs.firePropertyChange(PROP_PASSWORD, old, password);
    }

    @Override
    public String getDriverClass() {
        return driverClass;
    }

    @Override
    public void setDriverClass(String driverClass) {
        String old = this.driverClass;
        this.driverClass = driverClass;
        pcs.firePropertyChange(PROP_DRIVER_CLASS, old, driverClass);
    }

    @Override
    public boolean isSavePassword() {
        return savePassword;
    }

    @Override
    public void setSavePassword(boolean savePassword) {
        boolean old = this.savePassword;
        this.savePassword = savePassword;
        pcs.firePropertyChange(PROP_SAVE_PASSWORD, old, savePassword);
    }

    @Override
    public String getProfileName() {
        return profileName;
    }

    @Override
    public void setProfileName(String profileName) {
        String old = this.profileName;
        this.profileName = profileName;
        pcs.firePropertyChange(PROP_PROFILE_NAME, old, profileName);
    }

    @Override
    public String buildUrl() {
        String h = (host == null || host.trim().isEmpty()) ? "localhost" : host.trim();
        String s = (service == null) ? "" : service.trim();
        return "jdbc:oracle:thin:@//" + h + ":" + port + "/" + s;
    }

    @Override
    public FConnectionState getState() {
        return state;
    }

    @Override
    public void setState(FConnectionState state) {
        FConnectionState old = this.state;
        this.state = state;
        pcs.firePropertyChange(PROP_STATE, old, state);
    }

    @Override
    public String getLastError() {
        return lastError;
    }

    @Override
    public void setLastError(String lastError) {
        String old = this.lastError;
        this.lastError = lastError;
        pcs.firePropertyChange(PROP_LAST_ERROR, old, lastError);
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
