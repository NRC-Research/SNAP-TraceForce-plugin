#!/bin/sh
# Get SNAP install directory (parent of bin)
SNAP_HOME=$(dirname "$(dirname "$(readlink -f "$0")")")
export PYTHONPATH="$SNAP_HOME/python:$PYTHONPATH"
python3 -m trace_force "$@"
