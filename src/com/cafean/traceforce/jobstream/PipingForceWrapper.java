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
        String xtvPath = null;
        com.cafean.jobstream.server.components.InputFileHandle[] xtvInputs = findInputs("xtv_in");
        if (xtvInputs != null && xtvInputs.length > 0) {
            xtvPath = new File(getParent().getWorkingDir(), xtvInputs[0].getName()).getAbsolutePath();
        }

        String yamlPath = null;
        com.cafean.jobstream.server.components.InputFileHandle[] yamlInputs = findInputs("yaml_in");
        if (yamlInputs != null && yamlInputs.length > 0) {
            yamlPath = new File(getParent().getWorkingDir(), yamlInputs[0].getName()).getAbsolutePath();
        }

        String thOutputPath = null;
        com.cafean.jobstream.server.components.OutputFileHandle[] thOutputs = findOutputs("th_out");
        if (thOutputs != null && thOutputs.length > 0) {
            thOutputPath = new File(getParent().getWorkingDir(), thOutputs[0].getName()).getAbsolutePath();
        }

        if (xtvPath == null || yamlPath == null || thOutputPath == null) {
            error("Missing input or output files for PipingForce step.");
            exitCode = 1;
            return;
        }

        // Launch Python process using ProcessBuilder to configure PYTHONPATH
        java.util.List<String> command = new java.util.ArrayList<>();
        String pythonCmd = System.getProperty("os.name").toLowerCase().contains("win") ? "python" : "python3";
        command.add(pythonCmd);
        command.add("-m");
        command.add("trace_force");
        command.add("-i");
        command.add(xtvPath);
        command.add("-c");
        command.add(yamlPath);
        command.add("-o");
        command.add(thOutputPath);

        // Append user-defined application arguments from the Configuration Tool
        com.cafean.jobstream.common.components.ApplicationDefinition appDef = getParent().getApplication();
        if (appDef != null && appDef.getArguments() != null) {
            for (Object argObj : appDef.getArguments()) {
                command.add(String.valueOf(argObj));
            }
        }

        File screenFile = getDefaultScreenFile();
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(getParent().getWorkingDir());
        pb.environment().put("PYTHONPATH", getPythonDir().getAbsolutePath());
        pb.redirectErrorStream(true);
        pb.redirectOutput(screenFile);
        try {
            Process proc = pb.start();
            exitCode = proc.waitFor();
        } catch (InterruptedException ex) {
            error("Piping Force execution interrupted: " + ex.getMessage());
        }
    }

    private static File getPythonDir() {
        try {
            java.security.CodeSource codeSource = PipingForceWrapper.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                File jarFile = new File(codeSource.getLocation().toURI());
                File snapHome = jarFile.getParentFile().getParentFile();
                File pythonDir = new File(snapHome, "python");
                if (pythonDir.exists() && pythonDir.isDirectory()) {
                    return pythonDir;
                }
            }
        } catch (Exception e) {
            // fallback
        }
        String home = System.getProperty("CAFEAN_HOME");
        if (home != null) {
            try {
                if (home.startsWith("file:")) {
                    return new File(new java.net.URI(home)).toPath().resolve("python").toFile();
                } else {
                    return new File(home, "python");
                }
            } catch (Exception e) {
                // fallback
            }
        }
        String envHome = System.getenv("CAFEAN_HOME");
        if (envHome != null && !envHome.trim().isEmpty()) {
            return new File(envHome, "python");
        }
        return new File("python");
    }

    @Override
    public void sendFinalNotifications(StreamRequester requester, boolean success) {
        super.sendFinalNotifications(requester, success && (exitCode == 0));
    }
}
