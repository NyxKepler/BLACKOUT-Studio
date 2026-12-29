# BLACKOUT Studio

[![Build and test](https://github.com/NyxKepler/BLACKOUT-Studio/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/NyxKepler/BLACKOUT-Studio/actions/workflows/verify.yml)
[![Release](https://img.shields.io/github/v/release/NyxKepler/BLACKOUT-Studio?label=Windows%20x64)](https://github.com/NyxKepler/BLACKOUT-Studio/releases/latest)

A JavaFX desktop simulator for exploring power outages and testing recovery decisions. Start with the AAU sample network, take a transformer offline, and decide which loads to restore before you run out of spare capacity.

**[Download for Windows x64](https://github.com/NyxKepler/BLACKOUT-Studio/releases/latest) · [User guide](docs/guide.md) · [Simulation model](docs/model.md) · [Build and test](docs/build.md) · [Release history](CHANGELOG.md)**

The screenshots show the current `main` branch. The [v2.1.0 Windows release](https://github.com/NyxKepler/BLACKOUT-Studio/releases/tag/v2.1.0) uses the earlier interface.

![BLACKOUT Grid showing the T2 outage, four disconnected areas and three proposed switching actions](docs/images/recovery.png)

## Run your first outage

Extract the entire Windows ZIP and open `BLACKOUT/BLACKOUT.exe`. A Java runtime is included. Keep the `app` and `runtime` folders next to the executable.

1. On Home, choose **Open G1**. Transformer T2 goes offline. The hospital H1, pump W1 and two residential areas lose power.
2. Choose **Recover**. Read the three proposed tie closures in the Recovery tab.
3. Select **Preview after** to check the projected load on T3. Choose **Apply plan** to close the ties. Use **Ctrl+Z** to undo.

| Sample grid at ×1.00 demand | Areas supplied | Supplied | Unserved |
| --- | ---: | ---: | ---: |
| G0 · Normal supply | 12 of 12 | 21.5 MW | 0 MW |
| G1 · T2 offline | 8 of 12 | 14.8 MW | 6.7 MW |
| G1 · After priority recovery | 11 of 12 | 20.3 MW | 1.2 MW |

T3 has 5.5 MW of spare capacity. H1, W1 and R3 use all of it. R4 still needs another 1.2 MW.

## What changes when demand rises?

Reload G1, set demand to **×1.20**, then open **Compare**. Priority first restores H1 and 3.60 MW. Maximum MW restores 4.44 MW while leaving H1 offline. The extra 0.84 MW comes at the cost of hospital service.

![Comparison of priority first, maximum MW and balanced margin on G1 at 120 percent demand](docs/images/strategies.png)

## Workspaces

| Workspace | What you can do |
| --- | --- |
| Home | Load an example or open a saved project. |
| Grid | Inject faults, switch ties, play a daily demand curve and scan single failures. Switch between schematic, city and split views. |
| Builder | Edit a draft network, check its connections and run it in the simulator. |
| Compare | Evaluate three recovery strategies on the same starting state. |
| Training | Solve six manual switching missions with closure budgets. |
| Reports | Replay session snapshots and export diagrams, data or a printable report. |
| Presenter | Walk through a four-step demonstration with speaker controls and an audience window. |

Use the labeled left rail to switch workspaces. Studio starts in dark mode. The sun or moon in the top bar changes the theme across all open windows. **Ctrl+K** finds a node or line. The [sample JSON](examples/AAU-grid.json) is a starting point for custom networks.

## Run from source

Install a JDK 21 and Maven 3.9 or later. From the repository root, run the following commands in a desktop session.

```sh
mvn clean verify
mvn javafx:run
```

The project uses JavaFX, Gson and JUnit. The [build guide](docs/build.md) covers the Windows walkthrough, packaging and release checks.

## Scope and origins

BLACKOUT is a classroom model of connectivity, rated capacity and priority-weighted demand. It does not solve AC power flow or model actual protection systems. **Never use it to direct real switching.**

Studio continues [Project-BLACKOUT](https://github.com/NyxKepler/Project-BLACKOUT) in a separate repository. Its `main` branch integrates the full `feature/blackout-2.0` workspace set. The earlier three-workspace build is preserved at `v2.0.1`. See [release history](CHANGELOG.md) for the difference between tags and packaged releases.
