package com.cafean.traceforce;

import com.cafean.CodePlugins.MEPlugin;
import com.cafean.CodePlugins.MEPluginData;

public class TraceForcePluginData extends MEPluginData {
    public static final String LABEL = "TRACE Piping Force";

    @Override
    public String getPluginClass() {
        return "com.cafean.traceforce.TraceForcePlugin";
    }

    @Override
    public String getPluginId() {
        return LABEL;
    }

    @Override
    public MEPlugin loadPlugin() {
        return new TraceForcePlugin();
    }

    @Override
    public String[] getClassPrereqs() {
        return new String[] {
            "com.cafean.jobstream.client.StreamPlugin"
        };
    }
}
