# Session Handover: SNAP TRACE Dynamic Force Plugin

This file provides full context for the next AI session. It outlines the project state, codebase, and next steps for developing the **SNAP Piping Force Plugin**.

---

## 1. Project Overview & Objective
We are developing a **SNAP Job Stream Plugin** that allows nuclear analysts to run dynamic piping force post-processing directly from the SNAP graphical environment.
- **Physics Solver**: Done. The Python package `trace_force` computes fluid-induced dynamic forces using the **Watkins Pressure-Shear Formulation** over 1D TRACE components and cells.
- **Workflow Goal**: 
  1. Define force segments graphically or via a macro.
  2. Run a TRACE model.
  3. Run the **Piping Force** job step in the Job Stream to post-process the `.xtv` file and output `.th` plot files automatically.

---

## 2. Current Codebase Status
The plugin project directory has been initialized at: `/Users/cgg-mac/SNAP-TraceForce-plugin/`

### File Inventory:
- **`build.xml`**: Apache Ant build script. Points to the SNAP installation `/Users/cgg-mac/run-snap500`.
- **`META-INF/MANIFEST.MF`**: Defines plugin entries for SNAP's classloader.
- **`src/com/cafean/traceforce/`**:
  - `TraceForcePluginData.java` & `TraceForcePlugin.java`: Registration and life-cycle classes.
  - `jobstream/TraceForceDescList.java`: Lists the new `PipingForce` job-stream step.
  - `jobstream/PipingForceStep.java`: Job stream step UI, inputs (XTV, YAML), and outputs (TH, screen).
  - `jobstream/PipingForceWrapper.java`: Server-side wrapper executing:
    `python3 -m trace_force -i run.xtv -c segments.yaml -o forces.th`
  - `jobstream/FileTypes.xml`: Defines output plot and input config formats.
- **`python/trace_force/`**: Fully copied Python package containing the solver and CLI entry points.

---

## 3. Environment Context
- **Active Workspace**: `/Users/cgg-mac/SNAP-TraceForce-plugin` (to be set in the next session)
- **SNAP Installation Path**: `/Users/cgg-mac/run-snap500`
- **Headless SNAP JVM**: Active on port `64443` (for model queries / Py4J commands).

---

## 4. Next Steps / Action Items for the New Session
1. **Compile the Java Plugin**:
   - Run `ant` in `/Users/cgg-mac/SNAP-TraceForce-plugin` to build `trace-force.jar`.
   - Copy `trace-force.jar` to `/Users/cgg-mac/run-snap500/plugins/`.
2. **Launch SNAP & Verify**:
   - Verify that the `Piping Force` step appears in the Job Stream palette.
   - Connect it to a TRACE step's output.
3. **Develop the Auto-Geometry Script**:
   - Create a Python script/macro `generate_segments.py` using the Py4J API to:
     - Read selected pipe components in the active SNAP editor.
     - Calculate unit vectors $[e_x, e_y, e_z]$ and cell/junction mappings.
     - Automatically write `segments.yaml`.
4. **End-to-End Test**:
   - Run a validation case in the SNAP Job Stream and verify that the `.th` file is correctly produced and plotted.
