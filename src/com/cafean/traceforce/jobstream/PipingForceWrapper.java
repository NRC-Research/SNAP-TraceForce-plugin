package com.cafean.traceforce.jobstream;

import com.cafean.jobstream.server.ExecutionWrapper;
import com.cafean.jobstream.server.WrapperModule;
import com.cafean.jobstream.server.rpc.StreamRequester;
import java.io.File;
import java.io.IOException;

public class PipingForceWrapper extends WrapperModule {
    private int exitCode = -999;

    public PipingForceWrapper(ExecutionWrapper parent) {
        super(parent);
    }

    @Override
    public String getAppType() {
        return "PipingForce";
    }

    @Override
    public void execute() throws IOException {
        String xtvPath = getPath(getParent().getInputs(), "xtv_in");
        String yamlPath = getPath(getParent().getInputs(), "yaml_in");
        String thOutputPath = getPath(getParent().getOutputs(), "th_out");

        if (xtvPath == null || yamlPath == null || thOutputPath == null) {
            error("Missing input or output files for PipingForce step.");
            exitCode = 1;
            return;
        }

        // Launch Python process
        String[] command = {
            "python3", "-m", "trace_force",
            "-i", xtvPath,
            "-c", yamlPath,
            "-o", thOutputPath
        };

        File screenFile = getScreenFile();
        Process proc = executeApplication(command, screenFile);
        try {
            exitCode = proc.waitFor();
        } catch (InterruptedException ex) {
            error("Piping Force execution interrupted: " + ex.getMessage());
        }
    }

    @Override
    public void sendFinalNotifications(StreamRequester requester, boolean success) {
        super.sendFinalNotifications(requester, success && (exitCode == 0));
    }
}
