# Upstream sync plan: vendored trace_force is a stale snapshot

**Date**: 2026-08-22
**Problem**: `python/trace_force/` in this repo — and therefore the Python
shipped in the plugin zip and present in installed SNAP distributions — is a
snapshot of [NRC-Research/trace-pipe-force-tool][up] taken **before** that
repo's 2026-08 correctness and robustness campaign (its PRs #2–#23). The
divergence is ~320 lines across three files; `cli.py`, `output_writer.py`,
`xdrfile.py`, and `__init__.py` are already identical, so the sync is clean.

[up]: https://github.com/NRC-Research/trace-pipe-force-tool

## 1. What the vendored copy is missing

Every item below is fixed on upstream `main` and absent here (verified by
marker diff, 2026-08-22):

| Missing fix | Consequence in the shipped copy | Upstream ref |
|---|---|---|
| Fail-closed XTV parser (bare `except`s narrowed, record-length reconciliation) | header damage silently mis-offsets **every channel read** — plausible wrong forces, exit 0 | PR #2 |
| `cell_length` requirement (vol-derivation removed) | lengths derived from the time-independent `vol` channel, which **indexes into a neighboring channel's data** | PR #3 |
| `direction_vector` unit-norm check | vector magnitude silently scales the gravity term | PR #4 |
| duplicate-segment-name rejection | one segment's forces silently overwrite another's column | PR #6 |
| junction `area` override rejection / OPEN semantics | override accepted and ignored; OPEN computes a capped-end force | PRs #7, #13 |
| flow-area validity guard | non-positive area zeroes shear+gravity while output stays plausible | PR #8 |
| segment-name allowlist | names with `,`/space/`=` corrupt `.th`/`.frc` column layout, spreadsheet formula injection | PR #9 |
| XTV header liveness guards | crafted/corrupt file: **infinite parser hang** or ~50 GB allocation | PR #10 |
| bounded YAML load | sub-kilobyte `segments.yaml` merge bomb exhausts memory in `safe_load` | PR #11 |

The upstream repo also gained a 48-case test suite (stdlib-only) and a
V&V record (VAL-001..006 + the R5FORCE S/RV benchmark) that this plugin
inherits for free by syncing.

## 2. Compatibility consequences of the bump (deliberate, loud)

Upstream now **rejects** inputs the old copy silently mishandled. Three
touch this plugin directly:

1. **`cell_length` is required** per component. `generate_segments.py`
   currently emits segments without it, so its skeletons will fail
   validation after the sync. The right fix is an upgrade, not a shim:
   unlike the XTV (where length is unrecoverable — the reason upstream
   removed the fallback), this generator reads the live model over py4j
   and can emit **true per-cell lengths from the model's `dx` data**.
2. **Segment names** must match `[A-Za-z0-9_][A-Za-z0-9_-]*`. The
   generator builds names from the SNAP component name, which may contain
   spaces — sanitize (e.g. `re.sub(r'[^A-Za-z0-9_-]', '_', ...)`).
3. **Field configs written for the old copy** may now be rejected
   (missing cell_length, non-unit direction vectors, junction `area`
   keys). Every rejection message explains itself and the fix; release
   notes should state this is intentional fail-loud behavior replacing
   silent wrong answers.

## 3. The sync, step by step

> **Status 2026-08-22**: steps 1–4 DONE. Steps 1–3 in commit 806e999
> (files synced, 48 vendored tests green, UPSTREAM_VERSION added);
> step 4 in commit 2e7c388 — generate_segments emits cell_length
> (chunked by equal-dx runs, verified against VAL_004/VAL_005 models,
> output loads in the synced validator), sanitizes/uniquifies names,
> renormalizes snapped direction vectors, and survives headless
> sessions. Follow-ups noted there: direction fidelity depends on
> cell-level elev/angle annotation; junction-type detection relies on
> junction/component numbering coincidence. Steps 5–6 (repackage
> v1.0.1 via SNAP-Distribution, release notes) remain.

1. **Replace** `python/trace_force/{config,force_engine,xtvreader}.py`
   with upstream `main`'s copies (the other four files are already
   identical). Keep the plugin-local additions: `__main__.py` (entry
   shim) and `generate_segments.py`.
2. **Vendor the upstream tests**: copy upstream `tests/` and run
   `python3 -m unittest discover -s tests` in this repo's CI/build. The
   suite is stdlib-only; it is the drift alarm this repo lacked.
3. **Record provenance**: add an `UPSTREAM_VERSION` file carrying the
   upstream commit SHA synced from, and update it on every sync. (A git
   subtree/submodule is the stronger version of this if the build can
   tolerate it.)
4. **Upgrade `generate_segments.py`**: emit `cell_length` from model
   `dx`; sanitize segment names; keep emitted direction vectors exact
   unit axes. Bonus available cheaply: seed `direction_vector` per leg
   from the model's edge inclination angles instead of defaulting.
5. **Repackage**: the jar itself needs no change for the Python bump
   (the Python ships beside it, not inside it) — rebuild the plugin zip
   as v1.0.1 and publish via the SNAP-Distribution release flow; refresh
   installed copies from that zip.
6. **Release notes**: list §1's table (user-facing: "configs that
   previously produced silently wrong forces are now rejected with
   explanatory messages") and the `generate_segments` changes.

## 4. Verification gate

- Upstream's 48 tests green from the vendored tree.
- End-to-end through SNAP: run the **VAL-004 job stream** that upstream
  ships exactly for this purpose (`test-validation/VAL_004.med`: TRACE →
  Piping Force step → AptPlot, config `segments_VAL_004-b.yaml`,
  `--mock-friction 0.005`) and confirm the produced `.th` matches
  upstream's committed `test-validation/VAL_004.th` byte-for-byte.
- One skeleton round-trip: `generate_segments.py` on a model → emitted
  YAML loads without edits.

## 5. Effort estimate

Steps 1–3 are mechanical (an hour). Step 4 is the only real code
(half a day with the py4j model access already in place). Packaging and
release per the usual SNAP-Distribution cadence.
