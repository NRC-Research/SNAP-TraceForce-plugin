# TraceForce v1.0.7

One fix: the `forces.th` column-header row is comment-prefixed (#), so the
file reads directly into AptPlot, xmgrace, and any other Grace-family NXY
plotter (issue #5). Every other header line already carried the prefix; the
column-name row was the one that did not, and it made an otherwise plottable
file abort the reader with nothing drawn.

The `.frc` CSV output keeps its bare header - spreadsheet and CAESAR II
import expect it there.

Ships in SNAP distribution v5.0.0-r13 as part of `overlay/python/trace_force/`.
