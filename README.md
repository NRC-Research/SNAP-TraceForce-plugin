# SNAP TRACE Dynamic Force Plugin

This repository contains the source code, metadata, build configurations, and post-processing engines for the **SNAP Dynamic Piping Force Plugin**.

## Documentation

* 🚀 **[Quick Start Guide](QUICK_START.md)**: Fast-track instructions for installing and running the plugin.
* 📖 **[User Guide](USER_GUIDE.md)**: Detailed workflow guide, parameter schema, and manual YAML configuration reference.

> [!NOTE]
> **Development Background & Core Engine:**
> The core force calculation solver, command-line utilities, and validation algorithms are maintained in the standalone repository [trace-pipe-force-tool](https://github.com/NRC-Research/trace-pipe-force-tool.git). This repository focuses on the Java Swing integration and SNAP Job Stream plug-in wrapper. Refer to that repository for the full history and details on the underlying Python solver engine.

---

## 1. Mathematical Formulation Reference

The plugin executes the **Watkins Pressure-Shear Formulation** to estimate transient fluid-induced forces on piping segments using TRACE hydrodynamic XTV outputs:

$$\vec{F}_{\text{net}}(t) = \sum_{k \in \text{cells}} \vec{F}_{\text{shear}, k}(t) + \sum_{k \in \text{cells}} \vec{F}_{\text{gravity}, k}(t) + \vec{F}_{\text{inlet}}(t) + \vec{F}_{\text{outlet}}(t)$$

### A. Phasic Wall Shear Force
$$\vec{F}_{\text{shear}, f, k} = \frac{wfl \cdot \rho_f u_f |u_f|}{8} \cdot (1-\alpha) \pi D L \cdot \vec{e}_k$$
$$\vec{F}_{\text{shear}, g, k} = \frac{wfv \cdot \rho_g u_g |u_g|}{8} \cdot \alpha \pi D L \cdot \vec{e}_k$$
- **`wfl`, `wfv`**: Liquid/vapor wall friction factors (requires TRACE run with `graphLevel = full`).
- **`alpn`**: Void fraction ($\alpha$).
- **`roln`, `rovn`**: Phasic densities ($\rho_f, \rho_g$).
- **`vln`, `vvn`**: Phasic velocities ($u_f, u_g$).

### B. Boundary Terms
- **Continued Junction**:
  $$F = \pm \left[ (P_J + \rho_J u_J^2) A_{\text{int}} - P_{\text{ambient}} A_{\text{ext}} \right]$$
- **Bounded Junction (Elbow/Bend)**:
  $$F = \pm \left[ (P_J + \rho_J u_J^2) - P_{\text{ambient}} \right] \cdot AV_{\text{cell}}$$

---

## 2. Command Line Interface

You can run the python engine directly from the command line:

```bash
python3 python/trace_force.py \
  --input /path/to/run.xtv \
  --config /path/to/segments.yaml \
  --output /path/to/output.th
```

### Options:
- `-i`, `--input`: Path to the TRACE binary XTV file.
- `-c`, `--config`: Path to the YAML configuration file defining piping segments.
- `-o`, `--output`: Path to write the output force file (supports `.th` format).
- `--mock-friction`: Override missing friction factors with a constant mock coefficient if TRACE was not run with `graphLevel = full`.

---

## 3. How to Compile and Install

### A. Compilation Requirements
- **Java SDK**: Java 11 or later.
- **Apache Ant**: Build automation tool.
- **SNAP Libraries**: `cafean.jar` and `job_stream.jar` (typically located in the SNAP installation `lib/` directory).

### B. Build Commands
To compile and package the plugin:
```bash
ant clean
ant compile
ant distribution
```
This produces `trace-force.jar` in the root folder.

### C. Installation
1. Copy `trace-force.jar` to `<SNAP>/plugins/`.
2. Copy `python/trace_force/` directory contents to `<SNAP>/python/`.
3. Restart SNAP.
