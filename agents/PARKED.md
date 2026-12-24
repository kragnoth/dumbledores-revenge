# Parked on 2026-12-24

The user stopped all work and had everything merged into this branch, `agent/parked`. Nobody works on until the user says so. **Whoever goes on starts here**, not from an older branch, and reads [VIBE.md](VIBE.md) first.

`main` (f84a265) is the last state that was tested as a whole and is safe to play. This branch holds unfinished work. Do not merge it into `main` as it is.

## State
It builds. 600 of 604 tests pass. The four others, and why:

| test | reason |
|---|---|
| `MesherTest.widePicturesGoOnFromBlockToBlock` | 245 picture layers together, our own limit is 230. OpenGL promises 256, so it runs. The strips in `art/concept` bring it down. |
| `OldWorksTest`, two tests | the first dungeon is unfinished; both fail on its own branch too |
| `ModeTest.aChiselIsNoFasterThanAHand` | must be rewritten; see the note of Job B below. Fails on its own branch too. |

Nobody has played this branch yet. The land version is 5, so a world opened with it does not open in older builds again. Use copies.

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
| First minutes of a new player | `agent/ui-first-minutes` | none | unfinished |
| First dungeon under the oil, graded tools | `agent/first-dungeon` | none | unfinished |
| Six faults of the game modes | `agent/mode-faults` | none | unfinished: larger chisel cuts snap back in survival. `notes/2026-12-24-job-B-mode-faults-unfinished.md` |
| Notes, reviews, plan for more than 127 blocks | `agent/job-A`, `agent/job-B`, `agent/cloud-reviewer` | none | |

Kept in the history only, with nothing of them in the game: `agent/trial-mood` (e592c81), `agent/trial-yard` (f9074d1), `agent/far-landmarks` (9cea8e0), `agent/merge-trial` (9a36cbe). `git show` finds them.

## Decided while merging
- Found tools show the new plate in the bag, with their story below; compared with the best other one of their kind.
- A fine tool and a good meal both quicken digging, multiplied, on client and server alike.

## Waiting for the user
- The new look: flat concept `vibe_yard.jpg` ("looking good, but we should take on the 3d look as well where possible"), and `art/concept/figures` with the floppy avatar and three machines, shown but not yet answered. The full repaint has not been ordered.

## Next, in this order
1. The finished pull requests into `main`: 44, 43, 45, 47 fit together without conflict; then 46, 34, 33.
2. The unfinished: mode faults, first minutes, first dungeon.
3. The yard with real 3D shapes, and the mood of light with a lantern in fog.
4. Room for more than 127 kinds of blocks, then two people in one world.
