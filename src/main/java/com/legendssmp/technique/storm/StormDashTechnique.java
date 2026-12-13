package com.legendssmp.technique.storm;

import com.legendssmp.technique.CastContext;
import com.legendssmp.technique.Technique;

/** Starts a Storm Dash session. */
public final class StormDashTechnique implements Technique {

    @Override
    public boolean cast(CastContext context) {
        context.run(new StormDashSession(context, StormDashConfig.from(context.spec())));
        return true;
    }
}
