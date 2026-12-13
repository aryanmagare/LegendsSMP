package com.legendssmp.technique;

/** The behavior of one technique. */
public interface Technique {

    /** @return false if nothing happened (no target, no room), in which case nothing is charged */
    boolean cast(CastContext context);

    default double cost(CastContext context) {
        return context.spec().energy();
    }
}
