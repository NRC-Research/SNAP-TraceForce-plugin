package com.cafean.traceforce.jobstream;

import com.cafean.jobstream.client.components.JSStep;
import java.beans.*;
import java.io.File;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.net.ServerSocket;

public class PipingForceStepBeanInfo extends SimpleBeanInfo {

    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            PropertyDescriptor yamlPathDesc = new PropertyDescriptor("yamlPath", PipingForceStep.class);
            yamlPathDesc.setDisplayName("Segments YAML Path");
            yamlPathDesc.setShortDescription("The path to the YAML configuration file defining piping segments.");
            yamlPathDesc.setPropertyEditorClass(YamlPathEditor.class);
            
            return new PropertyDescriptor[] { yamlPathDesc };
        } catch (IntrospectionException e) {
            e.printStackTrace();
            return new PropertyDescriptor[0];
        }
    }

    @Override
    public BeanInfo[] getAdditionalBeanInfo() {
        try {
            return new BeanInfo[] {
                Introspector.getBeanInfo(JSStep.class)
            };
        } catch (IntrospectionException e) {
            return super.getAdditionalBeanInfo();
        }
    }

    @Override
    public Image getIcon(int iconKind) {
        if (iconKind == BeanInfo.ICON_COLOR_16x16) {
            return loadImage("/com/cafean/traceforce/images/force16.png");
        }
        return null;
    }

    public static class YamlPathEditor extends PropertyEditorSupport {
        @Override
        public boolean supportsCustomEditor() {
            return true;
        }

        @Override
        public Component getCustomEditor() {
            return new YamlPathEditorPanel(this);
        }

        @Override
        public String getAsText() {
            return (String) getValue();
        }

        @Override
        public void setAsText(String text) throws IllegalArgumentException {
            setValue(text);
        }
    }

    private static class YamlPathEditorPanel extends JPanel {
        private YamlPathEditor editor;
        private JTextField pathField;

        public YamlPathEditorPanel(YamlPathEditor editor) {
            this.editor = editor;
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(0, 0, 5, 5);

            pathField = new JTextField(editor.getAsText(), 25);
            add(pathField, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.0;
            gbc.fill = GridBagConstraints.NONE;
            JButton browseButton = new JButton("Browse...");
            add(browseButton, gbc);

            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.gridwidth = 2;
            gbc.weightx = 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(5, 0, 0, 0);

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            JButton editButton = new JButton("Edit YAML...");
            JButton generateButton = new JButton("Generate from Model...");
            buttonPanel.add(generateButton);
            buttonPanel.add(editButton);
            add(buttonPanel, gbc);

            browseButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    JFileChooser fileChooser = new JFileChooser();
                    fileChooser.setDialogTitle("Select Segments YAML File");
                    String currentPath = pathField.getText();
                    if (currentPath != null && !currentPath.isEmpty()) {
                        File currentFile = new File(currentPath);
                        if (currentFile.exists()) {
                            fileChooser.setSelectedFile(currentFile);
                        }
                    }
                    fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("YAML files (*.yaml, *.yml)", "yaml", "yml"));
                    int userSelection = fileChooser.showOpenDialog(YamlPathEditorPanel.this);
                    if (userSelection == JFileChooser.APPROVE_OPTION) {
                        File selectedFile = fileChooser.getSelectedFile();
                        pathField.setText(selectedFile.getAbsolutePath());
                        editor.setValue(selectedFile.getAbsolutePath());
                    }
                }
            });

            editButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    String currentPath = pathField.getText();
                    if (currentPath == null || currentPath.isEmpty()) {
                        JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                            "Please specify a path first.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    File file = new File(currentPath);
                    if (!file.exists()) {
                        // Ask if they want to create it
                        int response = JOptionPane.showConfirmDialog(YamlPathEditorPanel.this,
                            "File does not exist. Do you want to create a template file now?",
                            "Create File?", JOptionPane.YES_NO_OPTION);
                        if (response == JOptionPane.YES_OPTION) {
                            try {
                                java.nio.file.Files.writeString(file.toPath(), 
                                    "settings:\n  ambient_pressure_pa: 101325.0\n  units: METRIC\n  output_format: TH\nsegments:\n  # Add segments here\n");
                                pathField.setText(file.getAbsolutePath());
                                editor.setValue(file.getAbsolutePath());
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                                    "Failed to create file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        } else {
                            return;
                        }
                    }
                    Window parentWindow = SwingUtilities.getWindowAncestor(YamlPathEditorPanel.this);
                    YamlEditorDialog dialog = new YamlEditorDialog(parentWindow, file);
                    dialog.setVisible(true);
                }
            });

            generateButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    final com.cafean.client.analysis.AbstractModel activeModel = com.cafean.client.ui.MainFrame.getCurrentModel();
                    if (activeModel == null) {
                        JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                            "No active model found in the editor. Please open a TRACE model first.", 
                            "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    String currentPath = pathField.getText();
                    if (currentPath == null || currentPath.isEmpty()) {
                        currentPath = "segments.yaml";
                    }
                    final File fileToSave = new File(currentPath);

                    // Run segment auto-generator in background
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            py4j.GatewayServer gatewayServer = null;
                            try {
                                ServerSocket socket = new ServerSocket(0);
                                int port = socket.getLocalPort();
                                socket.close();

                                gatewayServer = new py4j.GatewayServer(null, port);
                                gatewayServer.start();

                                 File pythonDir = getPythonDir();
                                 File scriptFile = new File(pythonDir, "trace_force/generate_segments.py");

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

                                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
                                StringBuilder outputLog = new StringBuilder();
                                String line;
                                while ((line = reader.readLine()) != null) {
                                    outputLog.append(line).append("\n");
                                }

                                int exitCode = process.waitFor();
                                if (exitCode == 0) {
                                    SwingUtilities.invokeLater(new Runnable() {
                                        @Override
                                        public void run() {
                                            pathField.setText(fileToSave.getAbsolutePath());
                                            editor.setValue(fileToSave.getAbsolutePath());
                                            JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                                                "Successfully generated segments YAML file at:\n" + fileToSave.getAbsolutePath(),
                                                "Success", JOptionPane.INFORMATION_MESSAGE);
                                        }
                                    });
                                } else {
                                    final String errMsg = outputLog.toString();
                                    SwingUtilities.invokeLater(new Runnable() {
                                        @Override
                                        public void run() {
                                            JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                                                "Failed to generate segments YAML file.\n\nOutput:\n" + errMsg,
                                                "Error", JOptionPane.ERROR_MESSAGE);
                                        }
                                    });
                                }
                            } catch (Exception ex) {
                                final String exMsg = ex.getMessage();
                                SwingUtilities.invokeLater(new Runnable() {
                                    @Override
                                    public void run() {
                                        JOptionPane.showMessageDialog(YamlPathEditorPanel.this,
                                            "Error running segment generator: " + exMsg,
                                            "Error", JOptionPane.ERROR_MESSAGE);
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
                }
            });

            // Update value on field edit
            pathField.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    editor.setValue(pathField.getText());
                }
            });
            pathField.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    editor.setValue(pathField.getText());
                }
            });
        }
    }

    private static File getPythonDir() {
        try {
            java.security.CodeSource codeSource = PipingForceStepBeanInfo.class.getProtectionDomain().getCodeSource();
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
}
