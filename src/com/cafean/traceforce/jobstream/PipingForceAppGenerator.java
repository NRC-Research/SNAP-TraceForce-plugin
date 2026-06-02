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
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                application.setLocation("Local", "${SNAPINSTALL}\\bin\\pipingforce.bat");
            }
            addApplication(application);
        } else {
            boolean modified = setBuiltinLocations(application, "PipingForce");
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                String loc = application.findLocation("Local");
                String winPath = "${SNAPINSTALL}\\bin\\pipingforce.bat";
                if (loc == null || !loc.equals(winPath)) {
                    application.setLocation("Local", winPath);
                    modified = true;
                }
            }
            if (modified) {
                debug("Updating existing application definition for pipingForce.");
                setModified(application);
            }
        }
    }
}
