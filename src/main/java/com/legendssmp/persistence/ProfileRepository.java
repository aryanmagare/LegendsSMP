package com.legendssmp.persistence;

import com.legendssmp.profile.ProfileRow;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Profile storage. */
public final class ProfileRepository {

    private final Database database;

    public ProfileRepository(Database database) {
        this.database = database;
    }

    public CompletableFuture<Optional<ProfileRow>> load(UUID id) {
        return database.submit(connection -> {
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT name, level, xp, energy, coins, essence, slots FROM profiles WHERE uuid = ?")) {
                query.setString(1, id.toString());
                try (ResultSet row = query.executeQuery()) {
                    if (!row.next()) {
                        return Optional.<ProfileRow>empty();
                    }
                    return Optional.of(new ProfileRow(id, row.getString(1), row.getInt(2), row.getLong(3),
                            row.getDouble(4), row.getLong(5), row.getString(6), row.getString(7)));
                }
            }
        });
    }

    public CompletableFuture<Void> save(ProfileRow profile) {
        return database.submit(connection -> {
            write(connection, profile);
            return null;
        });
    }

    /** Writes a profile inside a caller's transaction. */
    public static void write(Connection connection, ProfileRow profile) throws SQLException {
        try (PreparedStatement upsert = connection.prepareStatement(
                "INSERT OR REPLACE INTO profiles (uuid, name, level, xp, energy, coins, essence, slots)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            upsert.setString(1, profile.id().toString());
            upsert.setString(2, profile.name());
            upsert.setInt(3, profile.level());
            upsert.setLong(4, profile.xp());
            upsert.setDouble(5, profile.energy());
            upsert.setLong(6, profile.coins());
            upsert.setString(7, profile.essence());
            upsert.setString(8, profile.slots());
            upsert.executeUpdate();
        }
    }
}
