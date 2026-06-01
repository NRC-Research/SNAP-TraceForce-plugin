package com.cafean.traceforce.jobstream;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.nio.file.Files;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;

public class YamlEditorDialog extends JDialog {
    private File file;
    private RSyntaxTextArea textArea;
    private boolean saved = false;

    public YamlEditorDialog(Window parent, File file) {
        super(parent, "Editing: " + file.getName(), Dialog.ModalityType.APPLICATION_MODAL);
        this.file = file;
        initComponents();
        loadFile();
        setSize(800, 600);
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        textArea = new RSyntaxTextArea();
        textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_YAML);
        textArea.setCodeFoldingEnabled(true);
        textArea.setAntiAliasingEnabled(true);

        RTextScrollPane scrollPane = new RTextScrollPane(textArea);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");
        JButton openSystemButton = new JButton("Open in System Editor");

        buttonPanel.add(openSystemButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);

        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveFile();
            }
        });

        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        openSystemButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(file);
                        dispose();
                    } else {
                        JOptionPane.showMessageDialog(YamlEditorDialog.this,
                            "System editor is not supported on this platform.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(YamlEditorDialog.this,
                        "Failed to open system editor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void loadFile() {
        try {
            if (!file.exists()) {
                if (file.getParentFile() != null) {
                    Files.createDirectories(file.getParentFile().toPath());
                }
                Files.writeString(file.toPath(), 
                    "settings:\n  ambient_pressure_pa: 101325.0\n  units: METRIC\n  output_format: TH\nsegments:\n  # Add segments here\n");
            }
            String content = Files.readString(file.toPath());
            textArea.setText(content);
            textArea.setCaretPosition(0);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error reading file: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveFile() {
        try {
            Files.writeString(file.toPath(), textArea.getText());
            saved = true;
            dispose();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Error saving file: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
