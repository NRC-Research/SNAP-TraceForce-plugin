#!/usr/bin/env python3
import sys
import os
import re
import math
import argparse
import yaml
from pathlib import Path

# Add SNAP python path dynamically (relative to script location or from CAFEAN_HOME environment)
snap_python_path = str(Path(__file__).resolve().parent.parent)
if snap_python_path not in sys.path:
    sys.path.insert(0, snap_python_path)

try:
    import snap
except ImportError:
    cafean_home = os.getenv("CAFEAN_HOME")
    if cafean_home:
        if cafean_home.startswith("file:"):
            import urllib.request
            cafean_home = urllib.request.url2pathname(cafean_home[5:])
        snap_python_path = os.path.join(cafean_home, "python")
        if snap_python_path not in sys.path:
            sys.path.insert(0, snap_python_path)

# Global imports placeholder

def connect_gateway(port=64443):
    """Connect to the Py4J gateway. Fall back to launching a headless Model Editor JVM if no active server on port exists."""
    global model_editor, JavaGateway, GatewayParameters
    import snap.model_editor as model_editor
    from py4j.java_gateway import JavaGateway, GatewayParameters
    try:
        # Try connecting to the specified port (e.g. active headless server)
        print(f"Attempting to connect to Py4J gateway on port {port}...")
        gateway = JavaGateway(gateway_parameters=GatewayParameters(port=port))
        # Test connection by accessing entry point
        jvm = gateway.jvm
        print("Successfully connected to existing Py4J gateway.")
        return gateway, True
    except Exception:
        print(f"No active gateway on port {port}. Starting a local ModelEditor session...")
        try:
            # Initialize model editor batch JVM
            model_editor.find_plugin("TRACE")
            # Get the gateway from model editor
            me = model_editor.__MODEL_EDITOR__
            if me.is_active():
                print("Local ModelEditor session initialized successfully.")
                return me.py4j_interface.gateway, False
            else:
                raise RuntimeError("Failed to activate ModelEditor.")
        except Exception as e:
            print(f"Error starting local ModelEditor: {e}")
            sys.exit(1)

def get_component_drawn_angle(model, comp_ident):
    """Scan all Views in the model to find the DRAWANGLE of the component with comp_ident."""
    try:
        views = [c for c in model.components().toArray() if c.getCategory().getShortName() == 'Views']
        for view in views:
            pib_blocks = view.getPibBlocks()
            if pib_blocks:
                for block in pib_blocks:
                    if block.getClass().getName() == 'com.cafean.client.io.med.DrawnComponentRec':
                        if block.getCOMPONENT_DB_ID() == comp_ident:
                            return math.radians(block.getDRAWANGLE())
    except Exception as e:
        print(f"Warning: error reading drawn layout angle: {e}")
    return 0.0

def get_junction_type(model, component_number):
    """Determine the junction type (BOUNDED or CONTINUED) for a given component number."""
    if component_number <= 0:
        return "OPEN"
    
    # Find component in model
    target = None
    for c in model.components().toArray():
        if c.getComponentNumber() == component_number and 'components' in c.getClass().getName():
            target = c
            break
            
    if target is not None:
        class_name = target.getClass().getName().lower()
        if 'fill' in class_name or 'break' in class_name:
            return "BOUNDED"
            
    return "CONTINUED"

def sanitize_segment_name(name):
    """Restrict a name to the character set trace_force accepts for segment
    names ([A-Za-z0-9_][A-Za-z0-9_-]*). Segment names become output column
    headings, so characters like spaces or commas would change the column
    layout of the .th/.frc files; the config loader rejects them."""
    cleaned = re.sub(r'[^A-Za-z0-9_-]', '_', name.strip()) or "Pipe"
    if cleaned[0] == '-':
        cleaned = '_' + cleaned
    return cleaned


def chunk_by_cell_length(cell_indices, cell_lengths):
    """Split a run of cells into consecutive chunks of (near-)equal dx.

    trace_force requires cell_length per component entry, so a segment whose
    cells vary in dx is emitted as several component entries of the same pipe.
    """
    chunks = []
    run_cells = [cell_indices[0]]
    run_dx = cell_lengths[0]
    for c, dx in zip(cell_indices[1:], cell_lengths[1:]):
        if math.isclose(dx, run_dx, rel_tol=1e-6, abs_tol=0.0):
            run_cells.append(c)
        else:
            chunks.append((run_cells, run_dx))
            run_cells, run_dx = [c], dx
    chunks.append((run_cells, run_dx))
    return chunks


def calculate_pipe_segments(model, pipe_comp):
    """Calculate 3D unit vectors and group cells into straight segments."""
    # pipe_comp is a Python Pipe wrapper
    java_pipe = pipe_comp.java_object
    pipe_name = java_pipe.getName()
    pipe_num = int(java_pipe.getComponentNumber())
    comp_ident = int(java_pipe.getIdent())
    
    # Get cells via the Python wrapper to avoid Py4J collection issues
    cells = pipe_comp.cells
    cell_count = len(cells)
    print(f"\nProcessing Pipe {pipe_num} ('{pipe_name}') with {cell_count} cell(s)...")
    
    # Retrieve general draw angle for fallback orientation
    draw_angle = get_component_drawn_angle(model, comp_ident)
    
    cell_vectors = []
    for idx in range(cell_count):
        cell = cells[idx] # Python Cell wrapper
        java_cell = cell.java_object # Underlying Java cell object
        L = float(java_cell.getDx().getValue())
        
        # Calculate vertical orientation (elevation angle theta)
        theta = 0.0
        if java_cell.isElevEnabled():
            dz = float(java_cell.getElev().getValue())
            sin_theta = dz / L if L > 0 else 0.0
            sin_theta = max(-1.0, min(1.0, sin_theta))
            theta = math.asin(sin_theta)
        elif java_cell.isAngleEnabled():
            theta = math.radians(float(java_cell.getAngle().getValue()))
            
        # Calculate horizontal orientation (azimuth angle phi)
        phi = draw_angle
        if java_cell.isYAngleEnabled():
            phi = math.radians(float(java_cell.getYAngle().getValue()))
            
        # Calculate direction components
        L_xy = L * math.cos(theta)
        dx_val = L_xy * math.cos(phi)
        dy_val = L_xy * math.sin(phi)
        dz_val = L * math.sin(theta)
        
        # Unit vector calculation
        mag = math.sqrt(dx_val**2 + dy_val**2 + dz_val**2)
        if mag > 1e-6:
            u_vec = [dx_val / mag, dy_val / mag, dz_val / mag]
        else:
            u_vec = [1.0, 0.0, 0.0]
            
        cell_vectors.append((idx + 1, u_vec, L))
        
    # Group cells into segments of similar directions
    segments = []
    if not cell_vectors:
        return segments
        
    current_segment_cells = [cell_vectors[0][0]]
    current_vector = cell_vectors[0][1]
    current_lengths = [cell_vectors[0][2]]
    
    for idx in range(1, len(cell_vectors)):
        cell_idx, u_vec, cell_len = cell_vectors[idx]
        # Compute dot product to see if directions align
        dot_product = sum(a * b for a, b in zip(current_vector, u_vec))
        if dot_product > 0.999: # 0.999 tolerance (aligned within ~2.5 degrees)
            current_segment_cells.append(cell_idx)
            current_lengths.append(cell_len)
        else:
            # Save current segment
            segments.append({
                "cells": current_segment_cells,
                "vector": current_vector,
                "lengths": current_lengths
            })
            current_segment_cells = [cell_idx]
            current_vector = u_vec
            current_lengths = [cell_len]
            
    segments.append({
        "cells": current_segment_cells,
        "vector": current_vector,
        "lengths": current_lengths
    })
    
    # Parse boundary connections
    jun1_cc = int(java_pipe.getJun1CC())
    jun2_cc = int(java_pipe.getJun2CC())
    inlet_type = get_junction_type(model, jun1_cc)
    outlet_type = get_junction_type(model, jun2_cc)
    
    yaml_segments = []
    base_name = sanitize_segment_name(pipe_name)
    for s_idx, seg in enumerate(segments):
        seg_cells = seg["cells"]
        vec = seg["vector"]
        
        # Snap near-axis components to exact values, then RENORMALIZE before
        # rounding: trace_force enforces |norm - 1| <= 1e-6, and snapping a
        # 0.99999-ish component to 1.0 while a small transverse component
        # survives would otherwise push the norm past that tolerance.
        dir_vector = list(vec)
        for i in range(3):
            if abs(dir_vector[i]) < 1e-5:
                dir_vector[i] = 0.0
            elif abs(dir_vector[i] - 1.0) < 1e-5:
                dir_vector[i] = 1.0
            elif abs(dir_vector[i] + 1.0) < 1e-5:
                dir_vector[i] = -1.0
        mag = math.sqrt(sum(x * x for x in dir_vector))
        if mag < 1e-9:
            dir_vector = [1.0, 0.0, 0.0]
            mag = 1.0
        dir_vector = [round(x / mag, 9) for x in dir_vector]
                
        # Inlet/outlet mapping
        seg_inlet = {"type": "CONTINUED"}
        seg_outlet = {"type": "CONTINUED"}
        
        if s_idx == 0:
            seg_inlet["type"] = inlet_type
            if inlet_type == "BOUNDED" and jun1_cc > 0:
                seg_inlet["id"] = jun1_cc
        if s_idx == len(segments) - 1:
            seg_outlet["type"] = outlet_type
            if outlet_type == "BOUNDED" and jun2_cc > 0:
                seg_outlet["id"] = jun2_cc
                
        # Pipe number in the name keeps names unique across pipes that share
        # a component name (trace_force rejects duplicate segment names).
        seg_name = f"{base_name}_{pipe_num}_Seg{s_idx + 1}"
        # One component entry per run of equal cell length: cell_length is
        # required by trace_force and cannot be derived from the XTV (the vol
        # channel is time-independent), but the live model carries per-cell dx.
        components = [
            {
                "id": pipe_num,
                "type": "pipe",
                "cells": run_cells,
                "cell_length": round(float(run_dx), 9)
            }
            for run_cells, run_dx in chunk_by_cell_length(seg_cells, seg["lengths"])
        ]
        yaml_segments.append({
            "name": seg_name,
            "direction_vector": dir_vector,
            "components": components,
            "inlet_junction": seg_inlet,
            "outlet_junction": seg_outlet
        })
        
    return yaml_segments

def main():
    parser = argparse.ArgumentParser(description="TRACE Pipe Geometry Segment Auto-Generator")
    parser.add_argument("-m", "--model", required=False, help="Path to SNAP .med model file")
    parser.add_argument("-c", "--component", type=int, required=False, help="Specific pipe component number to process")
    parser.add_argument("-o", "--output", default="segments.yaml", help="Path to output YAML configuration file")
    parser.add_argument("-p", "--port", type=int, default=64443, help="Py4J GatewayServer port number")
    
    args = parser.parse_args()

    global model_editor, trace
    import snap.model_editor as model_editor
    import snap.codes.trace as trace
    from snap.codes.trace.components import Pipe
    
    gateway, is_remote = connect_gateway(args.port)
    
    model = None
    model_obj = None
    try:
        if args.model:
            model_path = Path(args.model).resolve()
            if not model_path.exists():
                print(f"Error: Model file not found at '{model_path}'")
                sys.exit(1)
            print(f"Opening model: {model_path}...")
            # Use trace.open_model to load the model
            model_obj = trace.open_model(str(model_path))
            model = model_obj.java_model
        else:
            # Try to get the active model from the main frame
            print("No model file specified. Looking for active model in SNAP...")
            model = gateway.jvm.com.cafean.client.ui.MainFrame.getCurrentModel()
            if not model:
                print("Error: No active model found in SNAP. Please specify a model file using -m.")
                sys.exit(1)
            print(f"Active model found: {model.getName()}")
            model_obj = trace.TraceModel(model, None)
            
        # Get selected components if no specific component number is provided
        target_pipes_java = []
        if args.component:
            # Find the component with matching component number
            for c in model.components().toArray():
                if c.getComponentNumber() == args.component and 'cfnplugin.trace.components.PipeComponent' in c.getClass().getName():
                    target_pipes_java.append(c)
                    break
            if not target_pipes_java:
                print(f"Error: Pipe component {args.component} not found in model.")
                sys.exit(1)
        else:
            # If we're remote, we can try to get selection. In a headless
            # session there is no navigator and the probe throws
            # java.awt.HeadlessException - fall through to processing all pipes.
            print("No component number specified. Looking for active selection...")
            try:
                nav = model.getNavigatorComponent()
                if nav:
                    selection = nav.getComponentSelection()
                    if selection:
                        comps = selection.getTargetComponents()
                        for c in comps:
                            if 'cfnplugin.trace.components.PipeComponent' in c.getClass().getName():
                                target_pipes_java.append(c)
            except Exception:
                print("No UI selection available (headless session).")
                            
            if not target_pipes_java:
                print("No selected Pipe components found. Processing ALL pipes in the model...")
                for c in model.components().toArray():
                    if 'cfnplugin.trace.components.PipeComponent' in c.getClass().getName():
                        target_pipes_java.append(c)
                        
        if not target_pipes_java:
            print("Error: No Pipe components found to process.")
            sys.exit(1)
            
        # Wrap target Java pipe components in their Python Pipe wrappers
        target_pipes = [Pipe(model_obj, c) for c in target_pipes_java]
            
        # Generate segments for each pipe
        all_segments = []
        for pipe in target_pipes:
            try:
                segments = calculate_pipe_segments(model, pipe)
                all_segments.extend(segments)
            except Exception as ex:
                print(f"Error processing pipe: {ex}")
                import traceback
                traceback.print_exc()
                
        # Write config to yaml
        config_data = {
            "settings": {
                "ambient_pressure_pa": 101325.0,
                "units": "METRIC",
                "output_format": "TH"
            },
            "segments": all_segments
        }
        
        with open(args.output, "w") as f:
            yaml.dump(config_data, f, default_flow_style=False, sort_keys=False)
            
        print(f"\nSuccessfully generated {len(all_segments)} segment(s) in: {args.output}")
        
    finally:
        # If we opened a local model in the local JVM, we should clean up
        if not is_remote and args.model and model:
            try:
                # shutdown the local model editor
                model_editor.shutdown()
            except Exception:
                pass
            
if __name__ == "__main__":
    main()
