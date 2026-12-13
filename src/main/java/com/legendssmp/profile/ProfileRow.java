package com.legendssmp.profile;

import java.util.UUID;

/** The stored form of a profile. */
public record ProfileRow(UUID id, String name, int level, long xp, double energy, long coins,
        String essence, String slots) {
}
