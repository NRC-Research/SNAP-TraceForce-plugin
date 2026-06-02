# Quick Start Guide: SNAP TRACE Dynamic Piping Force Plugin

Follow these steps to install and immediately start using the plugin.

---

## 1. Install the Plugin

1. Download **`trace-force-plugin-v1.0.5.zip`** from the [GitHub Releases Page](https://github.com/NRC-Research/SNAP-TraceForce-plugin/releases).
2. Extract the ZIP contents directly into your main SNAP directory (e.g., `C:\Program Files\snap` on Windows or `/opt/snap` on Linux).
3. Restart **SNAP Model Editor** and the **Calculation Server**.

---

## 2. Generate the Piping Layout (YAML)

1. Open your existing **TRACE model** in the SNAP Model Editor.
2. In the menu bar, select **Tools** -> **Generate Piping Force Segments...**
3. Save the file as **`segments.yaml`**.

---

## 3. Configure and Run the Job Stream

1. Open your **Job Stream** in the SNAP Model Editor.
2. Drag the **Piping Force** (📊 icon) step from the palette into your Job Stream.
3. Draw a connection arrow from your **TRACE** job step to the **Piping Force** job step.
4. Select the **Piping Force** step, go to its properties, select the `yaml_in` input slot, and select your **`segments.yaml`** file.
5. **Export / Submit** the Job Stream. 
   *(Note: The plugin automatically updates your TRACE model's graphLevel to 'Full' during export).*

---

## 4. View Results

1. Open the **Job Status Viewer** after the run completes.
2. Double-click **`forces.th`** to open and plot the transient forces directly in **AptPlot**.
