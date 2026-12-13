package com.legendssmp.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.legendssmp.essence.Essence;
import com.legendssmp.persistence.Database;
import com.legendssmp.persistence.ProfileRepository;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileServiceTest {

    private static final Logger LOG = Logger.getLogger("test");
    private final UUID id = UUID.randomUUID();

    @TempDir
    Path folder;

    @Test
    void progressSurvivesARestart() throws Exception {
        try (Database database = Database.open(folder.resolve("a.db"), LOG)) {
            ProfileService service = new ProfileService(new ProfileRepository(database), Runnable::run);
            service.preload(id, "Alex");
            service.join(id, "Alex");
            PlayerProfile profile = service.get(id).orElseThrow();
            profile.addXp(150);
            profile.deposit(40);
            profile.chooseEssence(Essence.DRAGON);
            profile.assign(1, "claw-rend");
            service.quit(id);
        }
        try (Database database = Database.open(folder.resolve("a.db"), LOG)) {
            ProfileService service = new ProfileService(new ProfileRepository(database), Runnable::run);
            service.preload(id, "Alex");
            service.join(id, "Alex");
            PlayerProfile profile = service.get(id).orElseThrow();
            assertEquals(2, profile.level());
            assertEquals(50, profile.xp());
            assertEquals(40, profile.coins());
            assertEquals(Essence.DRAGON, profile.essence().orElseThrow());
            assertEquals("claw-rend", profile.slot(1).orElseThrow());
        }
    }

    @Test
    void aRejoinNeverGoesBackToOlderData() throws Exception {
        try (Database database = Database.open(folder.resolve("b.db"), LOG)) {
            ProfileService service = new ProfileService(new ProfileRepository(database), Runnable::run);
            service.preload(id, "Alex");
            service.join(id, "Alex");
            // The new login reads the database before the old session has quit and saved.
            service.preload(id, "Alex");
            service.get(id).orElseThrow().deposit(500);
            service.quit(id);
            service.join(id, "Alex");
            assertEquals(500, service.get(id).orElseThrow().coins());
        }
    }

    @Test
    void quittingUnloadsTheProfile() throws Exception {
        try (Database database = Database.open(folder.resolve("c.db"), LOG)) {
            ProfileService service = new ProfileService(new ProfileRepository(database), Runnable::run);
            service.preload(id, "Alex");
            service.join(id, "Alex");
            service.quit(id);
            assertTrue(service.get(id).isEmpty());
        }
    }
}
