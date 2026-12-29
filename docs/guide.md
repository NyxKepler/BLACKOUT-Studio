# Operator guide

[Overview](../README.md) · [Model and scoring](model.md) · [Build instructions](build.md)

## Navigate Studio

Use the left rail to switch among the seven workspaces. On Home, the AAU Distribution Grid schematic shows the current network. After opening a grid file, use **Recent projects** to reopen it during the same session.

Select the sun or moon in the header to switch between light and dark mode. Open windows follow the same theme, including the audience display. Switching themes preserves the simulation and any recovery preview.

## Start with the T2 outage

Open **G1** from Home or choose **G1 · Transformer T2** in the scenario selector and click **Load**. At ×1.00 demand four areas lose supply. Click **Locate** to find hospital H1. Hover over an unserved consumer to trace its usual route toward the failure where available.

1. Select **Recover** or press **Space**. The Recovery tab lists three feasible closures. The switches remain open.
2. Select **Preview after** to inspect projected loads. T3 rises from 5.0 MW to 10.5 MW. Return to the current view to inspect the original fault.
3. Select **Apply plan** to close TL1, TL2 and TL3. H1, W1 and R3 regain supply. See **Unrestorable** for the 1.2 MW shortfall affecting R4.
4. Press **Ctrl+Z** to undo. Press **Ctrl+Y** to redo. Undo can also cross grid loads.

![T2 outage before applying the proposed closures](images/recovery.png)

## Explore Grid

Click a source, transformer, load or line to inspect it. Use **Ctrl+K** to find an ID such as `T2` or `TL1`. With the grid focused, **F** fails the selected asset and **R** restores it. Click a dashed tie to close it, then click the same line to reopen it. Manual switching can cause overloads.

- Use the wheel to zoom the schematic, right-drag to pan and **Fit** to reset. Animated dots follow the assigned routes.
- Choose **City** or **Split** for a second view of the same state. In the city, drag to pan and double-click to fit.
- Use **N−1 scan** to rank individual failures and enable the heat overlay. Review the ranking alongside the current loads.
- Open **Windows** to detach telemetry, event history, inspector, recovery details, comparison or city view.

| Preset | Starting condition |
| --- | --- |
| G0 | Normal supply |
| G1 | T2 failure |
| G2 | S1–T1 line failure |
| G3 | S1 failure |
| G4 | T2 and tie TL1 unavailable |
| G5 | Demand at ×1.40 |
| G6 | Both sources unavailable |

## Compare recovery strategies

Reload G1, set demand to ×1.20 and select **Compare**. Check the hospital count alongside restored MW. Priority first preserves hospital service at the cost of some total restored load. Use **Refresh** after changing the grid. Stale or overloaded results cannot be applied.

![Three alternative switching plans at 120 percent demand](images/strategies.png)

## Test changing demand

**Play** advances one hour every five seconds through 23:00. Scrub the timeline to set a specific hour. The common multiplier ranges from ×0.80 to ×1.36. Moving the timeline replaces a manual demand setting.

To see a cascade, start from G0 and set demand to ×1.25. Enable **Cascade trip** and leave Grid open. T2 trips after three consecutive overloaded ticks. The emergency transfer can then overload T3 and trigger another trip. Switch off Cascade before undoing. Only transformers trip automatically. The clock pauses outside Grid and during the before/after comparison.

## Practice manual switching

Choose **Training** and start one of six challenges. Each starts with T2 offline. Close a tie on the diagram and click **Submit**. First Response requires H1 with one closure. Critical Care requires both H1 and W1 within two closures. Every closure counts toward the budget, even if you reopen the line. Use **Retry** to reset a mission. Loading a scenario or applying an automatic plan ends the challenge.

## Build and share a grid

Builder works on a private draft. **Use live grid** copies the topology without transient faults. **Blank** starts an empty draft. Place or drag components, select **Line** or **Tie**, then choose two endpoints. Use **Select** to edit properties. Deleting a node removes its incident lines. Builder has its own undo and redo.

**Validate** checks basic structure and connections. Islands are possible. **Run** opens the draft with its initial switches at normal demand. **Save** and **Open** use grid JSON. Try the [sample network](../examples/AAU-grid.json).

## Replay, export and present

Use **Export** on Grid for a quick export or open **Reports** from the left rail for playback and report options.

- **Reports → Save log** writes the displayed recording to replay JSON. **Open log** loads one. Step, double-click a frame or play at two-second intervals. Playback changes the live simulation. Save your grid first. Reopening Reports returns to the session recording.
- **PNG** captures the schematic at double resolution. **CSV** exports metrics, a single-failure ranking and events. **Export HTML** embeds the schematic, report and tables for offline viewing. Use browser printing for PDF. **Ctrl+E** on Grid exports text.
- **Presenter → Audience window** opens a projection without presenter notes. Choose schematic, city or split view. **Start demo** resets to G0. **Next step** advances through the T2 outage, recovery preview and application. Test display placement before using full screen.
