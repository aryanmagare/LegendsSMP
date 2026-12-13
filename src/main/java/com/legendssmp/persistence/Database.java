package com.legendssmp.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * SQLite access on a single thread. Work runs in the order it was submitted, so a load requested
 * after a save always sees that save. Each piece of work is one transaction.
 */
public final class Database implements AutoCloseable {

    private static final int SCHEMA = 1;
    private static final int BACKUPS_KEPT = 5;

    /** A unit of database work. */
    public interface Work<T> {
        T run(Connection connection) throws SQLException;
    }

    private final Connection connection;
    private final Logger logger;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "LegendsSMP-database");
        thread.setDaemon(true);
        return thread;
    });

    private Database(Connection connection, Logger logger) {
        this.connection = connection;
        this.logger = logger;
    }

    public static Database open(Path file, Logger logger) throws SQLException, IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        if (Files.exists(file)) {
            backUp(file);
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException missing) {
            throw new SQLException("The SQLite driver shipped with Paper was not found", missing);
        }
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try {
            migrate(connection);
        } catch (SQLException failed) {
            connection.close();
            throw failed;
        }
        return new Database(connection, logger);
    }

    private static void backUp(Path file) throws IOException {
        Path folder = file.toAbsolutePath().resolveSibling("backups");
        Files.createDirectories(folder);
        Files.copy(file, folder.resolve("legends-" + System.currentTimeMillis() + ".db"));
        try (Stream<Path> files = Files.list(folder)) {
            List<Path> newestFirst = files.sorted((a, b) -> b.getFileName().compareTo(a.getFileName())).toList();
            for (Path old : newestFirst.stream().skip(BACKUPS_KEPT).toList()) {
                Files.delete(old);
            }
        }
    }

    private static void migrate(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            int version;
            try (ResultSet result = statement.executeQuery("PRAGMA user_version")) {
                version = result.next() ? result.getInt(1) : 0;
            }
            if (version > SCHEMA) {
                throw new SQLException("Database schema " + version + " is newer than this plugin supports ("
                        + SCHEMA + "). Update the plugin; the data has not been touched.");
            }
            if (version == 0) {
                statement.execute("CREATE TABLE IF NOT EXISTS profiles (uuid TEXT PRIMARY KEY, name TEXT NOT NULL,"
                        + " level INTEGER NOT NULL, xp INTEGER NOT NULL, energy REAL NOT NULL,"
                        + " coins INTEGER NOT NULL, essence TEXT, slots TEXT)");
                statement.execute("CREATE TABLE IF NOT EXISTS guilds (id TEXT PRIMARY KEY, name TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS guild_members (uuid TEXT PRIMARY KEY,"
                        + " guild_id TEXT NOT NULL, role TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS bounties (target TEXT NOT NULL, placer TEXT NOT NULL,"
                        + " amount INTEGER NOT NULL, expires INTEGER NOT NULL, PRIMARY KEY (target, placer))");
                statement.execute("CREATE TABLE IF NOT EXISTS mailbox (uuid TEXT PRIMARY KEY, coins INTEGER NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS dungeon_progress (uuid TEXT NOT NULL,"
                        + " dungeon TEXT NOT NULL, completions INTEGER NOT NULL, best_millis INTEGER NOT NULL,"
                        + " PRIMARY KEY (uuid, dungeon))");
                statement.execute("PRAGMA user_version = " + SCHEMA);
            }
        }
    }

    public <T> CompletableFuture<T> submit(Work<T> work) {
        CompletableFuture<T> future = CompletableFuture.supplyAsync(() -> {
            try {
                connection.setAutoCommit(false);
                try {
                    T result = work.run(connection);
                    connection.commit();
                    return result;
                } catch (SQLException | RuntimeException failed) {
                    connection.rollback();
                    throw failed;
                } finally {
                    connection.setAutoCommit(true);
                }
            } catch (SQLException failed) {
                throw new CompletionException(failed);
            }
        }, worker);
        future.whenComplete((result, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Database operation failed", failure);
            }
        });
        return future;
    }

    /** Finishes queued work and closes. Blocks, so only call it while the server is stopping. */
    @Override
    public void close() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.severe("Database work did not finish in 30 seconds; recent changes may be lost.");
            }
            connection.close();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            logger.severe("Interrupted while saving; recent changes may be lost.");
        } catch (SQLException failed) {
            logger.log(Level.SEVERE, "Could not close the database", failed);
        }
    }
}
