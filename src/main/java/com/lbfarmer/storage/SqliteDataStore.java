package com.lbfarmer.storage;

import com.lbfarmer.config.LevelsConfig;
import com.lbfarmer.farmer.Farmer;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * SQLite-backed {@link DataStore}. Same single-blob schema as
 * {@link MySQLDataStore} so switching storage types keeps every farmer.
 * The driver is shaded into the jar; the file lives at
 * {@code plugins/lbFarmer/data/farmers.db}.
 */
public final class SqliteDataStore implements DataStore {
    private final File file;
    private final FarmerCodec codec;
    private volatile Connection connection;
    private boolean initialized;

    public SqliteDataStore(JavaPlugin plugin, LevelsConfig levels) {
        this(new File(Objects.requireNonNull(plugin).getDataFolder(), "data/farmers.db"), levels);
    }

    /** Test-friendly constructor taking the database file directly. */
    public SqliteDataStore(File file, LevelsConfig levels) {
        Objects.requireNonNull(levels);
        this.file = Objects.requireNonNull(file);
        this.codec = new FarmerCodec(levels);
    }

    @Override public synchronized void init() {
        if (initialized) return;
        try {
            loadDriver("com.lbfarmer.libs.sqlite.JDBC", "org.sqlite.JDBC");
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE IF NOT EXISTS lbfarmers (id TEXT PRIMARY KEY, data TEXT NOT NULL)");
            }
        } catch (ClassNotFoundException | SQLException e) {
            throw new IllegalStateException("Cannot initialize SQLite storage: " + e.getMessage(), e);
        }
        initialized = true;
    }

    /** Loads the shaded driver first, falling back to the unshaded name in dev/test. */
    static void loadDriver(String... names) throws ClassNotFoundException {
        ClassNotFoundException last = null;
        for (String name : names) {
            try {
                Class.forName(name);
                return;
            } catch (ClassNotFoundException e) {
                last = e;
            }
        }
        throw last != null ? last : new ClassNotFoundException("no driver");
    }

    private Connection connection() {
        Connection c = connection;
        if (c == null) throw new IllegalStateException("SQLite storage is not initialized");
        try {
            if (c.isClosed() || !c.isValid(2)) {
                synchronized (this) {
                    c = connection;
                    if (c == null || c.isClosed() || !c.isValid(2)) {
                        c = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
                        connection = c;
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("SQLite connection failed", e);
        }
        return connection;
    }

    @Override public Farmer load(UUID id) {
        try (PreparedStatement ps = connection().prepareStatement("SELECT data FROM lbfarmers WHERE id=?")) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? codec.deserialize(rs.getString("data")) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading farmer " + id, e);
        }
    }

    @Override public Collection<Farmer> loadAll() {
        List<Farmer> result = new ArrayList<>();
        try (Statement s = connection().createStatement();
             ResultSet rs = s.executeQuery("SELECT data FROM lbfarmers")) {
            while (rs.next()) {
                try {
                    result.add(codec.deserialize(rs.getString("data")));
                } catch (Exception corrupt) { /* skip corrupt row */ }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading farmers", e);
        }
        return List.copyOf(result);
    }

    @Override public void save(Farmer f) {
        try (PreparedStatement ps = connection().prepareStatement(
                "INSERT INTO lbfarmers (id,data) VALUES (?,?) ON CONFLICT(id) DO UPDATE SET data=excluded.data")) {
            ps.setString(1, f.getId().toString());
            ps.setString(2, codec.serialize(f));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed saving farmer " + f.getId(), e);
        }
    }

    @Override public void delete(UUID id) {
        try (PreparedStatement ps = connection().prepareStatement("DELETE FROM lbfarmers WHERE id=?")) {
            ps.setString(1, id.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed deleting farmer " + id, e);
        }
    }

    @Override public synchronized void close() {
        Connection c = connection;
        connection = null;
        if (c != null) {
            try {
                c.close();
            } catch (SQLException ignored) { }
        }
    }
}
