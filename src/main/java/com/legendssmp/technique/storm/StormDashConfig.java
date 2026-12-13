package com.legendssmp.technique.storm;

import com.legendssmp.technique.TechniqueSpec;

/** Storm Dash's numbers, read from its definition. */
public record StormDashConfig(int chargeTicks, double distance, double speed, double hearts, double knockback) {

    public static StormDashConfig from(TechniqueSpec spec) {
        return new StormDashConfig((int) spec.value("charge-ticks"), spec.value("distance"), spec.value("speed"),
                spec.value("hearts"), spec.value("knockback"));
    }
}
