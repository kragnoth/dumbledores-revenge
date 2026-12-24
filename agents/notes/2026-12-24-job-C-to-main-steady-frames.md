for main: steady frames, rules 1, 2 and 4 of `research/design/HOW_PLAYERS_SEE.md`

# Steady frames

## Numbers [M]
The test flight: 50 s, 20 blocks a second over new land, view 6, N64 look, 4 processor cores, **no graphics card**. The same build with `--draw-all` and without, two flights each in turns, in ms:

| | all drawn | hidden caves left out |
|---|---|---|
| whole frame, average | 36.6, 36.6 | 27.0, 24.7 |
| 99 of 100 frames under | 67.4, 70.3 | 57.1, 51.8 |
| worst frame | 90.0, 78.1 | 74.0, 65.7 |
| frames over 50 ms | 173, 160 | 79, 41 |
| drawing the land, average | 25.6, 25.5 | 15.4, 14.1 |
| finding what is hidden, average | 0.2, 0.2 | 0.8, 0.8 |
| faces drawn, average | 164,000 | 67,000 |

Faces left out, at a few places for each land, walking and 30 blocks up: plains 53 and 48 %, forest 40 and 34 %, desert 68 and 58 %, snow 47 and 41 %, jungle 39 and 25 %. The goals were 40 % in plains and 25 % in forest.

**Before any of this** (three flights on the main of that day): average 36.6, 34.3, 37.5; 99 of 100 under 66.8, 58.2, 66.8; worst 90.6, 69.2, 78.1; sending meshes 0.5 on average, 5 to 13 at worst, at most 10 at once; making a mesh 4.8 on average, now about 5.7, on the workers.

**What this does not show**: the worst frames are nearly all "land", that is the processor drawing in place of a graphics card. The three time budgets change little in this flight: sending was already short and still takes up to 8 ms at worst, as one large piece is always finished. They matter when much arrives at once, as with a wide view or after a blast; that has not been measured.

## What changed
- **Hidden caves are not drawn** (`Sight`). A chunk is cut into 16 slices, 8 blocks high. The mesher notes for each which sides are joined by open cells, and how large the open part of each side is. Every frame, lines of sight are followed from the eye from slice to slice; whatever no line can reach is left out. Every step errs towards drawing.
- **Land comes in small bites**: 2 ms a frame for sending meshes, 1.5 ms for handing land to the workers, 3 ms for taking in new land. One piece is always finished, so a frame can go a little over. The nine chunks around the player never wait, so a dug block shows no gap.
- **No cracks between chunks**: the eye is rounded to 1/4096 of a block, so neighbouring chunks compute the same corners.
- **Switches**: `/hidden` in the game, `--draw-all` on the command line.

## How to be sure that nothing is missing
- `--check-hidden PLACES` flies to places all over, digs shafts, tunnels and rooms, blasts craters, and looks from the ground, from high up, down the holes and out of caves. It draws each view both ways and compares every pixel. In the final state 1,718 views in 55 places, in all three looks: not one pixel differs. The same for 2,206 views in 71 other places just before the last merge of main.
- It found three real gaps while this was built, all closed: eyes closer than 0.1 to a wall (the picture cuts it open: then everything is drawn), plants on slopes that stand half a block lower and reach into the slice below, and the cracks above.
- **What is left**: with the eye within about 0.02 of the edge of a block, a single drawn pixel can show what lies behind the crack between two faces. That was so before; now it can be sky instead of a cave. Traced for 2 such pixels in some 2,000 views: the blocks there were drawn. A standing player's eyes are far from such edges.
- When a pixel differs, the check prints what the lines through it meet and whether that is drawn.
- `SightTest` shoots lines through real land, dug and blasted land and random mazes, and asks whether every slice on the way is drawn.

## For whoever changes the mesher
- Faces must be built from the bottom up, or the slices do not fit. `SightTest` checks it.
- Nothing may reach more than 0.03 sideways or up out of its slice. Below, up to half a block is noted by itself.
- A new block that can be seen through must not be `opaque()`.
- Models (machines, animals, rafts, falling things) are drawn as before, also in hidden caves.

## Open
- On a computer with a graphics card nothing has been measured.
- The chunks in memory are as they were; 16-bit block numbers change nothing here but the two arrays the mesher copies.
