# TRACE Piping Force Plug-in v1.0.8

Two corrections, no behavior change to force calculation or plotting.

## isAssociated now answers false

`TraceForcePlugin.isAssociated` returned true for every model. This plug-in
persists nothing in a model - its `load` and `save` are empty, and its state
lives in job streams - but answering true made every save write an empty
Plugin section for it into the MED file.

CAFEAN's MED loader dispatches only the first Plugin section in a file
(`MEDUtil.loadModel` stops scanning at the first Plugin block;
`componentReadComplete` loads only what was recorded), so an empty section
ahead of one holding real data blocks that data from ever loading - and a
section that fails to load is dropped by the next save, because its plug-in
then reports itself unassociated.

The GRAVEPlot step plug-in's identical `isAssociated` silently deleted model
notes this way: its section registered ahead of MDOCS (fixed in
graveplot-step v0.1.5). This plug-in's section landed after MDOCS only by
alphabetical luck, so it destroyed nothing - but it was the same latent
defect, removed here for the same reason: a plug-in with nothing to persist
must not claim the model.

## Manifest version corrected

`MEPluginData-Version` had been left at 1.0.5 through the v1.0.6 and v1.0.7
releases, so SNAP reported "TRACE Piping Force version 1.0.5" for both. It
now matches the release.
