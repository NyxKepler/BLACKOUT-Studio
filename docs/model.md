# Simulation model

[User guide](guide.md) · [Build instructions](build.md)

The AAU example contains two sources, four transformers, twelve consumers and 23 lines. Seven of the lines are normally open ties. Values are stored as integer kW and displayed in MW. The city and schematic render the same grid.

## From a switch change to a result

1. `PowerGrid` holds topology and equipment ratings. `GridState` records failed elements, open switches and demand scale.
2. `AppController` handles commands, history and projections. `WorkingGraph` presents the connections available for supply or potential recovery.
3. `SupplyAllocator` assigns routes to consumers and accumulates their full demand along those routes. `GridSimulator` counts served areas and reports equipment exceeding its rating. Manual changes can overload the network.
4. `RecoveryPlanner` considers offline areas by priority, then decreasing scaled demand, then ID. It checks spare capacity and replays proposed closures to preserve accepted routes. **Recover** proposes actions. **Apply plan** commits the closures.

The graph abstraction omits voltage, phase, impedance, reactive power, losses and protection coordination. The daily curve and trip timer are illustrative. The model cannot establish whether a switching plan is safe in the field.

## Reading the metrics

For each area the weight is `(6 − priority) × scaled demand in kW`. P1 therefore counts five times as much as P5 at equal demand. Resilience is the percentage of total weight currently supplied. The zero-weight case returns 100%. Counting supplied areas or measuring raw MW can rank plans differently.

| Strategy | Selection rule |
| --- | --- |
| Priority first | Greedy capacity-aware recovery. A locally feasible choice can prevent a later restoration. |
| Maximum MW | Choose the greatest restored kW, preferring fewer closures on a tie. |
| Balanced margin | Maximize `resilience percentage − 25 × peak²`. Peak is the highest transformer load divided by its rating, expressed as a fraction. |

The last two strategies enumerate subsets of up to ten healthy open ties. They skip overloaded candidates and candidates that disconnect previously served areas. The search covers closures only, so its result is limited to those candidates. At ten ties there are 1,024 subsets including the unchanged state.

Training awards `round(100 × resilience percentage) − number of newly closed ties`. Overloads score zero. Mission budgets count every closure, including reclosures. Passing also requires H1, the mission goal and no overload. Reserve Margin checks **all** transformer utilizations.

## File formats

| File | Contents and limits |
| --- | --- |
| Grid JSON v1 | Nodes, lines and state. Reading is limited to 2,000,000 bytes, 250 nodes and 1,000 lines. Coordinates fit a 1100 × 620 canvas. |
| Replay JSON v1 | A grid table and ordered frames with labels, grid references, state and preview flags. Up to 10,000 frames and 16,000,000 bytes. |

The demand multiplier accepted by both readers is 0.80–1.50. Use the matching Open command for each format. A replay restores recorded states rather than reproducing the wall-clock timing of the operator's actions.
