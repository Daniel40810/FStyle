package com.dan.fdbconnection;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Speichert/lädt {@link DatabaseProfile}-Objekte Properties-basiert.
 *
 * <p><b>Format:</b> eine einzige {@code .properties}-Datei unter
 * {@code ~/.dan-profiles/db-profiles.properties}, Schlüssel je Profil mit
 * Präfix {@code profile.<name>.<feld>} — bewusst kein JSON/XML, um ohne
 * externe Abhängigkeit auszukommen (F-DAL-Philosophie: dependency-frei).</p>
 *
 * <p><b>Passwörter</b> landen, nur wenn {@link DatabaseProfile#isSavePassword()}
 * gesetzt ist, getrennt in der Java-{@code Preferences}-API (Betriebssystem-
 * gestützter Speicher, kein Klartext in der Properties-Datei). Ohne
 * {@code savePassword} wird beim Laden stets ein leeres Passwortfeld geliefert.</p>
 */
public class ConnectionProfileManager {

    private static final String PROFILE_PREFIX = "profile.";
    private static final String KEY_NAMES = "profile.__names";

    private final File storageFile;
    private final Preferences passwordPrefs;

    public ConnectionProfileManager() {
        this(new File(System.getProperty("user.home"), ".dan-profiles" + File.separator + "db-profiles.properties"));
    }

    public ConnectionProfileManager(File storageFile) {
        this.storageFile = storageFile;
        this.passwordPrefs = Preferences.userNodeForPackage(ConnectionProfileManager.class)
                .node("fdbconnection-passwords");
    }

    /** Alle gespeicherten Profilnamen, alphabetisch. */
    public List<String> listProfiles() {
        Properties p = loadProperties();
        String names = p.getProperty(KEY_NAMES, "");
        List<String> result = new ArrayList<>(new TreeSet<>(splitCsv(names)));
        return result;
    }

    public DatabaseProfile load(String name) {
        Properties p = loadProperties();
        String prefix = PROFILE_PREFIX + name + ".";
        if (!p.containsKey(prefix + "host")) {
            return null;
        }
        int port = parseIntSafe(p.getProperty(prefix + "port"), 1521);
        boolean savePwd = Boolean.parseBoolean(p.getProperty(prefix + "savePassword", "false"));
        return new DatabaseProfile(
                name,
                p.getProperty(prefix + "host", "localhost"),
                port,
                p.getProperty(prefix + "service", ""),
                p.getProperty(prefix + "user", ""),
                p.getProperty(prefix + "driverClass", "oracle.jdbc.OracleDriver"),
                savePwd);
    }

    /** Lädt das gespeicherte Passwort für ein Profil (leer, wenn keins gespeichert ist). */
    public String loadPassword(String profileName) {
        return passwordPrefs.get(profileName, "");
    }

    /**
     * Speichert ein Profil. Bei {@code savePassword == false} wird ein zuvor
     * gespeichertes Passwort für diesen Namen entfernt.
     */
    public void save(DatabaseProfile profile, String plainPassword) {
        Properties p = loadProperties();
        String prefix = PROFILE_PREFIX + profile.getName() + ".";
        p.setProperty(prefix + "host", nullToEmpty(profile.getHost()));
        p.setProperty(prefix + "port", String.valueOf(profile.getPort()));
        p.setProperty(prefix + "service", nullToEmpty(profile.getService()));
        p.setProperty(prefix + "user", nullToEmpty(profile.getUser()));
        p.setProperty(prefix + "driverClass", nullToEmpty(profile.getDriverClass()));
        p.setProperty(prefix + "savePassword", String.valueOf(profile.isSavePassword()));

        TreeSet<String> names = new TreeSet<>(splitCsv(p.getProperty(KEY_NAMES, "")));
        names.add(profile.getName());
        p.setProperty(KEY_NAMES, join(names));

        storeProperties(p);

        if (profile.isSavePassword() && plainPassword != null && !plainPassword.isEmpty()) {
            passwordPrefs.put(profile.getName(), plainPassword);
        } else {
            passwordPrefs.remove(profile.getName());
        }
    }

    public void delete(String name) {
        Properties p = loadProperties();
        String prefix = PROFILE_PREFIX + name + ".";
        p.remove(prefix + "host");
        p.remove(prefix + "port");
        p.remove(prefix + "service");
        p.remove(prefix + "user");
        p.remove(prefix + "driverClass");
        p.remove(prefix + "savePassword");

        TreeSet<String> names = new TreeSet<>(splitCsv(p.getProperty(KEY_NAMES, "")));
        names.remove(name);
        p.setProperty(KEY_NAMES, join(names));

        storeProperties(p);
        passwordPrefs.remove(name);
    }

    // ------------------------------------------------------------------
    // Interna
    // ------------------------------------------------------------------

    private Properties loadProperties() {
        Properties p = new Properties();
        if (storageFile.exists()) {
            try (InputStream in = new FileInputStream(storageFile)) {
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Profile konnten nicht geladen werden: " + storageFile, e);
            }
        }
        return p;
    }

    private void storeProperties(Properties p) {
        File dir = storageFile.getParentFile();
        if (dir != null && !dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Profil-Verzeichnis konnte nicht angelegt werden: " + dir);
        }
        try (OutputStream out = new FileOutputStream(storageFile)) {
            p.store(out, "com.dan.fdbconnection Verbindungsprofile");
        } catch (IOException e) {
            throw new IllegalStateException("Profile konnten nicht gespeichert werden: " + storageFile, e);
        }
    }

    private static List<String> splitCsv(String csv) {
        List<String> result = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return result;
        }
        for (String s : csv.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) {
                result.add(t);
            }
        }
        return result;
    }

    private static String join(Iterable<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(v);
        }
        return sb.toString();
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /** Löscht alle Passwörter aus der Preferences-API (z. B. für einen "Alles vergessen"-Button). */
    void clearAllPasswords() throws BackingStoreException {
        passwordPrefs.clear();
    }
}
