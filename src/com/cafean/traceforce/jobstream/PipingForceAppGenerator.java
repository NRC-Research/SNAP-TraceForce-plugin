package com.cafean.traceforce.jobstream;

import com.cafean.jobstream.common.components.ApplicationDefinition;
import com.cafean.jobstream.common.util.ApplicationGenerator;

/**
 * Standard APP generator implementation for the PipingForce application.
 */
public class PipingForceAppGenerator extends ApplicationGenerator {
    public PipingForceAppGenerator() {
        super();
    }

    @Override
    public String getName() {
        return "pipingForce";
    }

    @Override
    public void generate() {
        ApplicationDefinition application = findApplication("pipingForce");
        if (application == null) {
            debug("Creating a new application definition for pipingForce.");
            application = createApplication("pipingForce", "PipingForce");
            application.setDescription("Estimates fluid-induced dynamic forces on piping segments using TRACE XTV output.");
            setBuiltinLocations(application, "PipingForce");
            addApplication(application);
        } else {
            if (setBuiltinLocations(application, "PipingForce")) {
                debug("Updating existing application definition for pipingForce.");
            }
        }
    }
}
