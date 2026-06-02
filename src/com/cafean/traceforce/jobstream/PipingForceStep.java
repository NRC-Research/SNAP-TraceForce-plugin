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
        setApplicationName("pipingForce");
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

    @Override
    public boolean isOkayForExport(boolean writeMessages) {
        return isOkayForExport(writeMessages, false);
    }

    @Override
    public boolean isOkayForExport(boolean writeMessages, boolean isSubmitting) {
        if (getApplicationName() == null || getApplicationName().trim().isEmpty() || getApplicationName().equals("<No Default>") || getApplicationName().equalsIgnoreCase("PipingForce")) {
            setApplicationName("pipingForce");
        }
        boolean okay = super.isOkayForExport(writeMessages, isSubmitting);
        
        java.util.List<com.cafean.jobstream.client.components.JSModel> connectedModels = findConnectedModels();
        for (com.cafean.jobstream.client.components.JSModel sourceModel : connectedModels) {
            try {
                com.cafean.client.analysis.AbstractModel model = sourceModel.getModel();
                if (model != null) {
                    Object modelOptions = model.getModelOptions();
                    if (modelOptions != null) {
                        java.lang.reflect.Method getNamelistMethod = modelOptions.getClass().getMethod("getNamelist");
                        Object namelist = getNamelistMethod.invoke(modelOptions);
                        if (namelist != null) {
                            java.lang.reflect.Method getGraphlevelActive = namelist.getClass().getMethod("getGraphlevelActive");
                            java.lang.reflect.Method getGraphlevel = namelist.getClass().getMethod("getGraphlevel");
                            
                            boolean active = (Boolean) getGraphlevelActive.invoke(namelist);
                            int level = (Integer) getGraphlevel.invoke(namelist);
                            
                            if (!active || level != 2) {
                                java.lang.reflect.Method setGraphlevelActive = namelist.getClass().getMethod("setGraphlevelActive", boolean.class);
                                java.lang.reflect.Method setGraphlevel = namelist.getClass().getMethod("setGraphlevel", int.class);
                                
                                setGraphlevelActive.invoke(namelist, true);
                                setGraphlevel.invoke(namelist, 2);
                                
                                model.setModifiedTime(System.currentTimeMillis());
                                
                                if (writeMessages) {
                                    addMessage("Piping Force calculation requires TRACE graphLevel = 'full'. Graph level has been set to Full for " + model.getName() + ".", 1); // 1 = INFO
                                }
                            }
                        }
                    }
                }
            } catch (NoSuchMethodException e) {
                // Ignore, model/namelist doesn't support getGraphlevel (e.g. not a TRACE model)
            } catch (Throwable t) {
                System.err.println("Error enforcing TRACE graph level: " + t.getMessage());
                t.printStackTrace();
            }
        }
        
        return okay;
    }

    private java.util.List<com.cafean.jobstream.client.components.JSModel> findConnectedModels() {
        java.util.List<com.cafean.jobstream.client.components.JSModel> list = new java.util.ArrayList<>();
        java.util.HashSet<com.cafean.jobstream.client.components.JSElement> visited = new java.util.HashSet<>();
        findConnectedModels(this, list, visited);
        return list;
    }

    private void findConnectedModels(com.cafean.jobstream.client.components.JSElement element,
                                    java.util.List<com.cafean.jobstream.client.components.JSModel> list,
                                    java.util.HashSet<com.cafean.jobstream.client.components.JSElement> visited) {
        if (element == null || !visited.add(element)) {
            return;
        }
        com.cafean.jobstream.client.components.StreamConnection[] cons = element.getInputCons();
        if (cons != null) {
            for (com.cafean.jobstream.client.components.StreamConnection con : cons) {
                com.cafean.jobstream.client.components.JSElement from = con.getFromComponent();
                if (from instanceof com.cafean.jobstream.client.components.JSModel) {
                    list.add((com.cafean.jobstream.client.components.JSModel) from);
                } else if (from != null) {
                    findConnectedModels(from, list, visited);
                }
            }
        }
    }

    @Override
    public boolean readBlock(com.apt.xdr.PibFile pibFile, int[] blockparm) {
        boolean success = super.readBlock(pibFile, blockparm);
        if (success) {
            if (getApplicationName() == null || getApplicationName().trim().isEmpty() || getApplicationName().equals("<No Default>") || getApplicationName().equalsIgnoreCase("PipingForce")) {
                setApplicationName("pipingForce");
            }
        }
        return success;
    }

    @Override
    public boolean readBlock(java.io.DataInputStream in, int version) {
        boolean success = super.readBlock(in, version);
        if (success) {
            if (getApplicationName() == null || getApplicationName().trim().isEmpty() || getApplicationName().equals("<No Default>") || getApplicationName().equalsIgnoreCase("PipingForce")) {
                setApplicationName("pipingForce");
            }
        }
        return success;
    }
}
