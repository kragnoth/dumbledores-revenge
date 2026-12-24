# Parked on 2026-12-24, repaired and merged the same day

The user stopped all agents and had everything merged into one branch, `agent/parked`. On their word its faults were then repaired (`agent/fixes`) and all of it went to `main`. **The agents stay stopped until the user says so.** Whoever goes on starts from `main` and reads [VIBE.md](VIBE.md) first; the branches below are history.

## Repaired on the way
| fault | now |
|---|---|
| some worlds had a dungeon floor without a tool | every floor has a treasure room; tried with 400 worlds |
| a pipe lay in the oil in some worlds | it keeps out of it |
| larger chisel cuts snapped back in survival | the client works a cut off stroke by stroke (`Cutting`), on the clock of the server |
| the big hammer went through the sealed walls of the dungeon | it leaves them |
| a falling star promised near a ruin never came down | stars keep away from ruins |
| the tests for the six faults of the game modes were missing | written |
| 245 picture layers, own limit 230 | the limit is 250 now, OpenGL 3.3 promises 256. **There is room for five more**: share or drop pictures before adding blocks |

The land version is 5: a world opened with this does not open in older builds again.

## What is in it
| work | branch | pull request | state |
|---|---|---|---|
| Bag, recipes, chest, furnace in the new look | `agent/ui` | 44 | finished |
| Steady frames: hidden caves are not drawn | `agent/steady-frames` | 43 | finished |
| Animal tests without luck | `agent/herds-test` | 45 | finished |
| The right tool gives two lumps | `agent/right-tool` | 46 | finished, not reviewed |
| Ruins, the mill, chests in ruins | `agent/ruins-in-land` | 47 | finished, not reviewed |
| Far landmarks, spyglass, travel book | `agent/skyline` | 34 | finished; the book still has the old look |
| Cooking and eating | `agent/cooking` | 33 | finished; the line for the meal still has the old look |
| Avatar, wardrobe, F5 | `agent/avatar` | none | finished; the figure becomes round and floppy later |
| Sides in sunlight, crowns, surf, a fist | `agent/light`, `agent/light-fist` | none | finished, cost not measured |
| Earlier art pass, concept of the new look | `agent/art-pass` | none | the pass is in the game here, the concept is not |
| First minutes of a new player | `agent/ui-first-minutes` | none | finished |
| First dungeon under the oil, graded tools | `agent/first-dungeon` | none | finished |
| Six faults of the game modes | `agent/mode-faults` | none | finished; the note `notes/2026-12-24-job-B-mode-faults-unfinished.md` is history |
| Notes, reviews, plan for more than 127 blocks | `agent/job-A`, `agent/job-B`, `agent/cloud-reviewer` | none | |

Kept in the history only, with nothing of them in the game: `agent/trial-mood` (e592c81), `agent/trial-yard` (f9074d1), `agent/far-landmarks` (9cea8e0), `agent/merge-trial` (9a36cbe). `git show` finds them.

## Decided while merging
- Found tools show the new plate in the bag, with their story below; compared with the best other one of their kind.
- A fine tool and a good meal both quicken digging, multiplied, on client and server alike.

## Waiting for the user
- The new look: flat concept `vibe_yard.jpg` ("looking good, but we should take on the 3d look as well where possible"), and `art/concept/figures` with the floppy avatar and three machines, shown but not yet answered. The full repaint has not been ordered.

## Next, once the user says go on
1. The yard with real 3D shapes, and the mood of light with a lantern in fog.
2. Room for more than 127 kinds of blocks, then two people in one world.
3. The new look for the travel book and the line of the meal.
