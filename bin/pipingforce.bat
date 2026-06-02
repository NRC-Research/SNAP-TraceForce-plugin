@echo off
set "SNAP_HOME=%~dp0.."
set "PYTHONPATH=%SNAP_HOME%\python;%PYTHONPATH%"
python -m trace_force %*
