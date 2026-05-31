package com.cafean.traceforce.jobstream;

import com.apt.xdr.PibFile;
import com.cafean.client.analysis.Category;
import com.cafean.jobstream.client.components.JSStep;

public class PipingForceStep extends JSStep {
    public static final Category CAT_PIPING_FORCE = new Category(
        "Piping Force", 
        "/com/cafean/traceforce/images/force16.png"
    );

    private String yamlPath = "segments.yaml";

    public PipingForceStep() {}

    public PipingForceStep(PibFile pibFile, int[] blockparm) {
        super(pibFile, blockparm);
    }

    @Override
    public String getBlockType() {
        return getClass().getSimpleName();
    }

    @Override
    public Category getCategory() {
        return CAT_PIPING_FORCE;
    }

    @Override
    public String getAppType() {
        return "PipingForce";
    }

    @Override
    public void initializeNewStep() {
        // Output slots
        addOutput("Generic", "TH", "th_out", "forces.th");
        addOutput("Generic", "Ascii", "screen", "trace_force.screen");
        
        // Input slots
        addInput("TRACE", "XTV", "xtv_in", "run.xtv", true);
        addInput("Generic", "YAML", "yaml_in", "segments.yaml", true);
    }

    public String getYamlPath() {
        return yamlPath;
    }

    public void setYamlPath(String yamlPath) {
        this.yamlPath = yamlPath;
    }
}
