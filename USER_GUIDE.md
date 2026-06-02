# SNAP TRACE Dynamic Piping Force Plugin User Guide

This guide describes how to configure, run, and view results for the **SNAP TRACE Dynamic Piping Force Plugin** (version 1.0.5) in your SNAP models and Job Streams.

---

## 1. Overview & Physics Formulation

The plugin calculates transient fluid-induced forces on piping segments using the **Watkins Pressure-Shear Formulation** applied to the results of a **TRACE** transient calculation. It computes the net force on each segment by summing phasic wall shear, gravity, and inlet/outlet boundary momentum/pressure terms:

$$\vec{F}_{\text{net}}(t) = \sum_{k \in \text{cells}} \vec{F}_{\text{shear}, k}(t) + \sum_{k \in \text{cells}} \vec{F}_{\text{gravity}, k}(t) + \vec{F}_{\text{inlet}}(t) + \vec{F}_{\text{outlet}}(t)$$

---

## 2. Prerequisites

To compute wall shear forces, the plugin requires phasic wall friction variables (`wfl` and `wfv`) from the TRACE simulation.
* **Namelist Configuration**: The TRACE model options must be configured with **Graph Level = Full (2)**.
* **Auto-Validation**: When you export a Job Stream containing a **Piping Force** step connected to a TRACE model, the plugin will automatically check the upstream TRACE model and update its namelist options to `graphLevel = 2` if not already set.

---

## 3. Step-by-Step Integration

### Step 1: Generate the Piping Segments Configuration (YAML)
Before running the post-processor, you must define the piping layout segments. The plugin includes a built-in generator to extract this geometry directly from your model:

1. Open your existing **TRACE model** in the SNAP Model Editor.
2. In the main menu, go to **Tools** -> **Generate Piping Force Segments...**
3. A file dialog will prompt you to save the configuration file. Choose a directory and name it (e.g. `segments.yaml`).
4. The plugin will query the components, resolve boundary junctions, scan drawn view angles, and write the structured YAML file containing your piping segment definitions.

### Step 2: Configure the Job Stream
To run the calculation post-processor automatically after TRACE finishes:

1. Create or open a **Job Stream** in the SNAP Model Editor.
2. Open the Job Stream component palette. You will find **Piping Force** (with a force icon 📈) under the available application steps.
3. Drag the **Piping Force** step into the Job Stream canvas.
4. Drag a connection arrow from your **TRACE** job step to the **Piping Force** job step.
   * This automatically routes the TRACE binary output (`run.xtv`) into the `xtv_in` input slot of the Piping Force step.
5. Select the **Piping Force** step on the canvas and view its properties:
   * Select the `yaml_in` input slot in the property sheet.
   * Browse and select the `segments.yaml` file you generated in Step 1.

```
+---------------+           +-------------------+
|  TRACE Step   | ======>   | Piping Force Step |
| (outputs XTV) |  (XTV)    | (outputs forces)  |
+---------------+           +-------------------+
                                      ^
                                      | (yaml_in)
                              [segments.yaml]
```

### Step 3: Export and Run the Job
1. Save the Job Stream.
2. Right-click the Job Stream and choose **Export / Submit**.
3. Run the Job Stream on your Calculation Server (either your Local machine or a remote SLURM platform like `RESGC_SMALL-SLURM`).
4. The Calculation Server will execute the TRACE simulation first. Once TRACE completes successfully, the Piping Force step will execute automatically.

---

## 4. Viewing Results

Once the execution completes, you can review the outputs using the **Job Status Viewer**:

* **`forces.th`**: The calculated time-history output file containing transient forces ($X, Y, Z$ force vectors and magnitude) for each segment. You can double-click this file in the Job Status Viewer to open and plot it in **AptPlot**.
* **`trace_force.screen`**: The console execution log containing the stdout/stderr output from the Python calculation engine. Check this file if the step fails or reports warnings.
