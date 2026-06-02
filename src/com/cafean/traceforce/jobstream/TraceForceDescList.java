package com.cafean.traceforce.jobstream;

import com.cafean.jobstream.client.util.JSStepDescription;
import com.cafean.jobstream.client.util.JSStepDescriptionList;
import java.util.ArrayList;
import java.util.List;

public class TraceForceDescList extends JSStepDescriptionList {
    @Override
    public List<JSStepDescription> getStepDescriptions() {
        ArrayList<JSStepDescription> list = new ArrayList<>();
        list.add(new JSStepDescription(
            "PipingForce",
            "com.cafean.traceforce.jobstream.PipingForceStep",
            PipingForceStep.CAT_PIPING_FORCE,
            "Estimates fluid-induced dynamic forces on piping segments using TRACE XTV output."
        ));
        return list;
    }

    @Override
    public String[] getAllowedPlugins() {
        return new String[] { "TRACE" };
    }
}
