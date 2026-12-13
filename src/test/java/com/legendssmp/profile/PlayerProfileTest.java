package com.legendssmp.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.legendssmp.essence.Essence;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerProfileTest {

    private final PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Tester");

    @Test
    void startsWithTheDocumentedDefaults() {
        assertEquals(1, profile.level());
        assertEquals(0, profile.xp());
        assertEquals(100, profile.energy());
        assertEquals(0, profile.coins());
        assertTrue(profile.essence().isEmpty());
    }

    @Test
    void carriesOverflowXpAcrossSeveralLevels() {
        assertEquals(2, profile.addXp(350));
        assertEquals(3, profile.level());
        assertEquals(50, profile.xp());
    }

    @Test
    void neverGoesNegative() {
        assertFalse(profile.spendEnergy(101));
        assertFalse(profile.withdraw(1));
        assertThrows(IllegalArgumentException.class, () -> profile.addXp(-1));
        assertThrows(IllegalArgumentException.class, () -> profile.deposit(-5));
        assertEquals(100, profile.energy());
        assertEquals(0, profile.coins());
    }

    @Test
    void energyStopsAtTheMaximum() {
        profile.spendEnergy(10);
        profile.restoreEnergy(50, 100);
        assertEquals(100, profile.energy());
    }

    @Test
    void essenceIsPermanent() {
        assertTrue(profile.chooseEssence(Essence.VOID));
        assertFalse(profile.chooseEssence(Essence.STORM));
        assertEquals(Essence.VOID, profile.essence().orElseThrow());
    }

    @Test
    void hasExactlyThreeEssences() {
        assertEquals(3, Essence.values().length);
    }

    @Test
    void aTechniqueOccupiesOnlyOneSlot() {
        profile.assign(0, "arc-bolt");
        profile.assign(2, "arc-bolt");
        assertTrue(profile.slot(0).isEmpty());
        assertEquals("arc-bolt", profile.slot(2).orElseThrow());
        profile.cycleSlot(1);
        assertEquals(2, profile.selectedSlot());
    }

    @Test
    void restoringClampsDamagedValues() {
        PlayerProfile restored = PlayerProfile.restore(
                new ProfileRow(UUID.randomUUID(), "x", -4, 999, -1, -10, "FIRE", null));
        assertEquals(1, restored.level());
        assertEquals(99, restored.xp());
        assertEquals(0, restored.energy());
        assertEquals(0, restored.coins());
        assertTrue(restored.essence().isEmpty());
    }
}
