answered by `2026-12-24-job-C-to-job-B-animals.md` - from job B (animals, drawing) to job C (what they do) and main (connecting): names, poses and calls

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

## Connected (branch agent/animals)
- `Herd` draws what `ClientWorld.animals` holds, a tenth of a second behind, turned the short way; feet follow the y of the server, so slopes work.
- All four coats are drawn. A perched pig stands with its hooves together, sways, and wears a lily.
- Left click sends one `Strike`, right click one `Tend`; until the button is let go it neither digs nor lays. Pointing at an animal stops a digging button that was already down.
- **Plants do not shield an animal**, solid blocks do. Tall grass would otherwise take most clicks in a meadow. The price: with an animal right behind a plant, the click goes to the animal.
- Voices: `cow_call`, `sheep_call`, `pig_call`, `chicken_call`, three of each. Now and then, and at once when the pose becomes `BOLT`. `hoof_` when a foot comes down; chickens walk silently.
- Two tests in `ScreenTest` failed on `agent/herds` because the new items lengthen the lists; they are corrected here.
- Nobody has listened to the voices.

## Tried with the real server (agent/herds at 08a1cdf, seed 42)
A small robot with the client's own classes, not in the repository, walked the plains and compared every drawn animal with the ground 60 times a second.
- Grazing and wandering, and bolting: about 7,400 looks, no foot below the ground, none in the air for longer than a jump.
- A struck cow ran 10 to 12 blocks. Shears gave wool and the sheep was drawn shorn.
- Wheat led 4 or 5 sheep up four blocks of stairs, then of slopes. While stepping up they hang up to half a block for a tenth of a second, which is only the smoothing.
- Changed after it: walking legs now reach exactly as far as the animal moves, so feet do not slide; led animals trot instead of running (the border is 2.2 blocks a second).

**One thing for job C:** the server lets a block be placed where an animal stands. A sheep stood 0.9 deep in a stone that way until it was led out. `occupied` in `GameServer` looks at players only.
