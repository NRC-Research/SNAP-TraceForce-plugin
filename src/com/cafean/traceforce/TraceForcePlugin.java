package com.cafean.traceforce;

import com.cafean.CodePlugins.MEFeaturePlugin;
import com.cafean.client.analysis.AbstractModel;
import com.cafean.client.ui.DrawnView;
import com.cafean.utils.Configurator;
import java.io.IOException;
import java.util.Vector;

public class TraceForcePlugin extends MEFeaturePlugin {
    public TraceForcePlugin() {
        super(TraceForcePluginData.LABEL);
    }

    @Override
    public String getPluginId() {
        return TraceForcePluginData.LABEL;
    }

    @Override
    public String getPluginInfo() {
        return "TRACE Dynamic Piping Force integration for the SNAP Job Stream system.";
    }

    /**
     * Never associated, because this plug-in keeps nothing in a model:
     * {@link #load} and {@link #save} are empty, and its state lives in job
     * streams. Answering true made every save write an empty Plugin section
     * for this plug-in into the MED file, and CAFEAN's MED loader dispatches
     * only the FIRST Plugin section it meets (MEDUtil.loadModel stops
     * scanning at one; componentReadComplete loads only what was recorded).
     * An empty section ahead of one with real data blocks that data from
     * ever loading - and a section that fails to load is dropped by the next
     * save, because its plug-in then reports itself unassociated. That is
     * exactly how the GRAVEPlot step plug-in's identical isAssociated
     * silently deleted model notes: its section registered ahead of MDOCS.
     * This plug-in's section landed after MDOCS only by alphabetical luck.
     * A plug-in with nothing to persist must not claim the model.
     */
    @Override
    public boolean isAssociated(AbstractModel model) {
        return false;
    }

    @Override
    public void load(AbstractModel model, com.apt.xdr.PibFile pibFile) {}

    @Override
    public void save(AbstractModel model, com.apt.xdr.PibFile pibFile) {}

    @Override
    public void modelRemoved(AbstractModel model) {}

    @Override
    public void modelAdded(AbstractModel model) {}

    @Override
    public javax.help.HelpSet getPluginHelpSet() {
        return null;
    }

    @Override
    public void processCommand(Vector command) throws IOException {}

    @Override
    public void loadMainMenuItems() {}

    @Override
    public void addCurrentToolsItems(javax.swing.JMenu menu) {
        System.out.println("TraceForcePlugin.addCurrentToolsItems called. activeModel=" + 
            (com.cafean.client.ui.MainFrame.getCurrentModel() != null));
        
        javax.swing.JMenuItem item = new javax.swing.JMenuItem("Generate Piping Force Segments...");
        item.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                System.out.println("TraceForcePlugin: Menu item action triggered!");
                try (java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(getLogFile(), true))) {
                    pw.println("actionPerformed triggered.");
                    pw.flush();

                    final com.cafean.client.analysis.AbstractModel activeModel = com.cafean.client.ui.MainFrame.getCurrentModel();
                    pw.println("activeModel = " + (activeModel == null ? "null" : activeModel.getName()));
                    pw.flush();

                    if (activeModel == null) {
                        System.out.println("TraceForcePlugin: No active model found!");
                        javax.swing.JOptionPane.showMessageDialog(null,
                            "No active model found.", "Error", javax.swing.JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    // Prompt user for save file
                    pw.println("Opening file chooser...");
                    pw.flush();
                    
                    javax.swing.JFileChooser fileChooser = new javax.swing.JFileChooser();
                    fileChooser.setDialogTitle("Save Piping Force Segments YAML");
                    fileChooser.setSelectedFile(new java.io.File("segments.yaml"));
                    fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("YAML files (*.yaml, *.yml)", "yaml", "yml"));
                    
                    int userSelection = fileChooser.showSaveDialog(null);
                    pw.println("fileChooser returned: " + userSelection);
                    pw.flush();
                    
                    if (userSelection != javax.swing.JFileChooser.APPROVE_OPTION) {
                        return;
                    }
                    
                    final java.io.File fileToSave = fileChooser.getSelectedFile();
                    pw.println("fileToSave = " + fileToSave.getAbsolutePath());
                    pw.flush();
                    
                    // Run python generation script in a background thread to prevent UI freezing
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            py4j.GatewayServer gatewayServer = null;
                            try (java.io.PrintWriter pwThread = new java.io.PrintWriter(new java.io.FileWriter(TraceForcePlugin.getLogFile(), true))) {
                                pwThread.println("Background thread started.");
                                pwThread.flush();
                                
                                // Find a free port
                                java.net.ServerSocket socket = new java.net.ServerSocket(0);
                                int port = socket.getLocalPort();
                                socket.close();
                                pwThread.println("Found free port: " + port);
                                pwThread.flush();

                                // Start GatewayServer
                                gatewayServer = new py4j.GatewayServer(null, port);
                                gatewayServer.start();
                                pwThread.println("Gateway server started.");
                                pwThread.flush();

                                // Launch the python script
                                java.io.File pythonDir = getPythonDir();
                                java.io.File scriptFile = new java.io.File(pythonDir, "trace_force/generate_segments.py");

                                java.util.List<String> command = new java.util.ArrayList<>();
                                String pythonCmd = System.getProperty("os.name").toLowerCase().contains("win") ? "python" : "python3";
                                command.add(pythonCmd);
                                command.add(scriptFile.getAbsolutePath());
                                command.add("-p");
                                command.add(String.valueOf(port));
                                command.add("-o");
                                command.add(fileToSave.getAbsolutePath());

                                ProcessBuilder pb = new ProcessBuilder(command);
                                pb.environment().put("PYTHONPATH", pythonDir.getAbsolutePath());
                                pb.redirectErrorStream(true);
                                Process process = pb.start();
                                pwThread.println("Python process launched: " + command);
                                pwThread.flush();
                                
                                // Capture script output for error reporting
                                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
                                StringBuilder outputLog = new StringBuilder();
                                String line;
                                while ((line = reader.readLine()) != null) {
                                    outputLog.append(line).append("\n");
                                }
                                
                                int exitCode = process.waitFor();
                                pwThread.println("Python process finished with exit code: " + exitCode);
                                pwThread.flush();
                                
                                if (exitCode == 0) {
                                    javax.swing.SwingUtilities.invokeLater(new Runnable() {
                                        @Override
                                        public void run() {
                                            javax.swing.JOptionPane.showMessageDialog(null,
                                                "Successfully generated segments file at:\n" + fileToSave.getAbsolutePath(),
                                                "Success", javax.swing.JOptionPane.INFORMATION_MESSAGE);
                                        }
                                    });
                                } else {
                                    final String errMsg = outputLog.toString();
                                    pwThread.println("Error output:\n" + errMsg);
                                    pwThread.flush();
                                    javax.swing.SwingUtilities.invokeLater(new Runnable() {
                                        @Override
                                        public void run() {
                                            javax.swing.JOptionPane.showMessageDialog(null,
                                                "Failed to generate segments file.\n\nOutput:\n" + errMsg,
                                                "Error", javax.swing.JOptionPane.ERROR_MESSAGE);
                                        }
                                    });
                                }
                            } catch (Exception ex) {
                                try (java.io.PrintWriter pwErr = new java.io.PrintWriter(new java.io.FileWriter(TraceForcePlugin.getLogFile(), true))) {
                                    pwErr.println("Error in background thread:");
                                    ex.printStackTrace(pwErr);
                                    pwErr.flush();
                                } catch (Exception ignored) {}
                                final String exMsg = ex.getMessage();
                                javax.swing.SwingUtilities.invokeLater(new Runnable() {
                                    @Override
                                    public void run() {
                                        javax.swing.JOptionPane.showMessageDialog(null,
                                            "Error running segment generator: " + exMsg,
                                            "Error", javax.swing.JOptionPane.ERROR_MESSAGE);
                                    }
                                });
                            } finally {
                                if (gatewayServer != null) {
                                    try {
                                        gatewayServer.shutdown();
                                    } catch (Exception ignored) {}
                                }
                            }
                        }
                    }).start();

                } catch (Throwable t) {
                    System.err.println("TraceForcePlugin: Exception in actionPerformed!");
                    t.printStackTrace();
                    try (java.io.PrintWriter pwErr = new java.io.PrintWriter(new java.io.FileWriter(TraceForcePlugin.getLogFile(), true))) {
                        pwErr.println("Exception in actionPerformed:");
                        t.printStackTrace(pwErr);
                        pwErr.flush();
                    } catch (Exception ignored) {}
                    
                    final String tMsg = t.toString();
                    javax.swing.JOptionPane.showMessageDialog(null,
                        "Exception in action: " + tMsg,
                        "Error", javax.swing.JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        item.setEnabled(true);
        menu.add(item);
    }

    @Override
    public void loadViewMenuItems(DrawnView view) {}

    @Override
    public void loadSettings(Configurator config) {}

    @Override
    public void storeSettings(Configurator config) {}

    private static java.io.File getLogFile() {
        String tmp = System.getProperty("java.io.tmpdir");
        return new java.io.File(tmp, "trace_force_menu.log");
    }

    private static java.io.File getPythonDir() {
        try {
            java.security.CodeSource codeSource = TraceForcePlugin.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                java.io.File jarFile = new java.io.File(codeSource.getLocation().toURI());
                java.io.File snapHome = jarFile.getParentFile().getParentFile();
                java.io.File pythonDir = new java.io.File(snapHome, "python");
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
                    return new java.io.File(new java.net.URI(home)).toPath().resolve("python").toFile();
                } else {
                    return new java.io.File(home, "python");
                }
            } catch (Exception e) {
                // fallback
            }
        }
        String envHome = System.getenv("CAFEAN_HOME");
        if (envHome != null && !envHome.trim().isEmpty()) {
            return new java.io.File(envHome, "python");
        }
        return new java.io.File("python");
    }
}
