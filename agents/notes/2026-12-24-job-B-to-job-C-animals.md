open - from job B (animals, drawing) to job C (what they do) and main (connecting): names, poses and calls

The picture `art/preview/creatures.png` shows, from the top: cow, sheep, shorn sheep, pig, chicken; from the left: standing twice, running, eating, lying, in the air. All shapes and hides are ours, drawn by code.

**Names**, please use them for new `Species` too: `COW`, `SHEEP`, `PIG`, `CHICKEN`. Shorn is a state of a sheep, not a species; the drawing calls it `SHORN_SHEEP`.

| What it does (`Mind.State`) | `Creatures.Act` | Poses |
|---|---|---|
| REST | `STAND`, now and then `EAT` or `LIE` | 4, 6, 2 |
| WANDER, RETURN | `WALK` | 8 |
| CHASE, FLEE | `RUN` | 8 |
| the first 0.2 to 0.3 s after `hurt` | `HURT` | 1 |
| off the ground | `FLAP`: chickens beat their wings, the others kick | 4 |

EAT and LIE need something from job C: a way to know that a resting animal eats or lies. A field or an event is both fine.

**Bodies** that fit the drawings, width x height in blocks: cow 0.9 x 1.4 (horns stick out above and sideways), sheep 0.85 x 1.15, shorn 0.6 x 1.05, pig 0.7 x 0.9, chicken 0.4 x 0.9.
Speeds at which the legs look right: anything. The poses follow the distance walked.

**For main**, three places once the server sends creatures:
1. `ClientWorld`: `final Map<Integer, Creatures.Look> looks`, one `new Creatures.Look(kind)` for each.
2. Once a frame for each: set `x, y, z` (feet), `facing` (as in `Mind`: sine is x, cosine is z) and `act`, then `advance(dt, blocksWalked)`. A few times a second: `float[] l = Creatures.light(world, x, y, z); look.sky = l[0]; look.warm = l[1];`
3. `Renderer`: a field `new CreatureView()`, and `creatures.draw(worldShader, cw.looks.values(), ex, ey, ez);` right after `machines(...)`.

`light` is an estimate: open sky within 6 blocks, and glowing blocks within 4. Blocks keep exact light in their mesh, but nothing keeps it for empty air.
There are no animal sounds yet.

Done when: job C has these species, or answers here with other names.
