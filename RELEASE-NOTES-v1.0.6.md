# TRACE Piping Force Plugin v1.0.6 — Release Notes

**Since v1.0.5**: this release changes only the bundled Python — the
calculation engine and the segment generator. The plugin jar and the
`bin/` launcher scripts are byte-identical to v1.0.5.

This release updates the bundled `trace_force` calculation engine to the
current upstream
[trace-pipe-force-tool](https://github.com/NRC-Research/trace-pipe-force-tool),
bringing in its 2026-08 correctness and robustness campaign, and upgrades
the segment skeleton generator to match. The plugin jar and job-stream
integration are unchanged; the Python engine and generator are.

## The headline: fail loud, never silently wrong

The previous engine could produce **plausible-looking but wrong force
histories with exit status 0** for a range of input problems. Those paths
are now closed: each one either computes correctly or is rejected with a
message that explains the problem and the fix. If a configuration that
"worked" under earlier releases is now rejected, the rejection is the feature — in
most of these cases the old result was quietly incorrect.

### Engine fixes (upstream PRs #2–#13)

| Change | What the old behavior was |
|---|---|
| Fail-closed XTV parser with record-length reconciliation | header damage silently mis-offset **every channel read** — forces computed from a neighboring variable's data |
| `cell_length` is now a required input | lengths were derived from the XTV `vol` channel, which is time-independent and **has no data records** — the computed offset read another channel's data |
| `direction_vector` must be a unit vector | the vector's magnitude silently scaled the gravity term (e.g. `[0, 0, 5.2]` multiplied it by 5.2) |
| Duplicate segment names rejected | two segments with one name produced a single output column holding whichever was computed last |
| Segment names restricted to `A–Z a–z 0–9 _ -` | a name containing a space or comma changed the column layout of the `.th`/`.frc` files; a leading `=` became a live spreadsheet formula |
| Flow areas validated | a non-positive area zeroed a cell's shear and gravity terms while the boundary terms kept the output plausible |
| `OPEN` junctions implement the annular-lip force `(A_cell − A_j)` | `OPEN` computed the identical force to `BOUNDED` — a capped end |
| Junction `area` on non-OPEN junctions rejected | the value was accepted and silently ignored |
| XTV header liveness guards | a corrupt or crafted file could hang the parser forever or drive a ~50 GB allocation |
| Bounded YAML configuration load | a malformed `segments.yaml` could exhaust memory inside the YAML parser |

The engine now also ships with its upstream test suite (48 cases, run in
this repository on every sync) and inherits the upstream V&V record:
analytical cases VAL-001 through VAL-006 and the R5FORCE/MOD3s S/RV
blowdown benchmark.

## Segment generator ("Generate Segments") upgrades

- **Emits `cell_length`** — required by the updated engine. Lengths come
  from the model's own per-cell `dx`, with each straight segment split
  into runs of equal length. (This is data the XTV file fundamentally
  cannot provide; the live model can.)
- **Emits valid, unique names** — component names are sanitized to the
  accepted character set, and the pipe number is included so identically
  named pipes cannot collide.
- **Direction vectors are exactly unit length** after axis snapping.
- **Works in headless/scripted sessions** — previously the generator
  crashed probing the UI selection when no display was available.

Generated skeletons remain a starting point for review: confirm each
segment's `direction_vector` against the plant layout (models that carry
orientation only as edge GRAV terms fall back to the drawn angle) and
review the inlet/outlet junction types.

## Migrating existing configurations

Configurations written for earlier releases may now be rejected at load. The three
common cases:

1. **`cell_length` missing** — add it to each component entry (metres,
   per cell). Regenerating the skeleton from the model produces correct
   values automatically.
2. **`direction_vector` not unit length** — the rejection message prints
   the normalized vector to use.
3. **Junction `area` on a BOUNDED/CONTINUED junction** — remove it (it
   was never applied). On an `OPEN` junction, `area` is now meaningful:
   the junction flow area `A_j` for the annular-lip force; omit it for a
   plain open exit.

Every rejection message states what is wrong, why it matters physically,
and what to change.

## Compatibility

- Existing `.med` models and job streams: unchanged, no migration.
- `.th` / `.frc` output formats: unchanged.
- Results for configurations that loaded cleanly under both versions and
  used none of the affected paths: unchanged, except that `OPEN`-junction
  segments now compute the documented annular-lip physics.

## Provenance

Bundled engine synced from upstream `main` (see `UPSTREAM_VERSION` in
this repository for the exact commit). Verification for this release:
the upstream test suite green from the bundled tree, and the upstream
VAL-004 job-stream example reproducing its committed force history
through the SNAP Piping Force step.
