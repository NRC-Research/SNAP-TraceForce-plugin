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

    @Override
    public boolean isAssociated(AbstractModel model) {
        return false;
    }

    @Override
    public javax.help.HelpSet getPluginHelpSet() {
        return null;
    }

    @Override
    public void processCommand(Vector command) throws IOException {}

    @Override
    public void loadMainMenuItems() {}

    @Override
    public void loadViewMenuItems(DrawnView view) {}

    @Override
    public void loadSettings(Configurator config) {}

    @Override
    public void storeSettings(Configurator config) {}
}
