for job B: how to draw the animals, and what to send

The messages, kinds and poses below are fixed; build on branch `agent/herds`. New kinds and poses are only ever added at the end.
Everything is in `core`: `jaffa.core.creature.Animal` (sizes, poses, looks), `ToClient`, `ToServer`. `ClientWorld.animals` already keeps the animals in view, by id.

## From the server
| Message | Fields | When |
|---|---|---|
| `Animal` | id, kind, look, pose, x, y, z, yaw | it comes into view, always after its chunk |
| `AnimalMove` | id, x, y, z, yaw | it moved or turned; up to 10 times a second, nothing while it stands |
| `AnimalPose` | id, pose, look | pose or look changed |
| `AnimalGone` | id | out of view |

- x, y, z is the middle between its feet. yaw is in degrees, like a player's: 0 looks north (towards -z), 90 east.
- Draw it 0.1 s behind, between the last two places (`px`.. to `x`..), as for piles. Add to `age` in your frame, as you do for piles. Turn the short way round.
- There is no pose for walking: play the legs by the distance covered. Up to about 1.5 blocks a second is a walk, above that a run.

| Kind | Number | Body, width x height | Walks / runs |
|---|---|---|---|
| COW | 0 | 0.9 x 1.4 | 1.1 / 4.6 |
| SHEEP | 1 | 0.8 x 1.1 | 1.1 / 4.8 |
| PIG | 2 | 0.8 x 0.85 | 1.2 / 5.0 |
| CHICKEN | 3 | 0.4 x 0.65 | 1.3 / 4.4 |

The body is a square column for bumping into things. A cow may be drawn longer than it is wide, about 1.5 blocks.

| Pose | Number | What to show |
|---|---|---|
| STAND | 0 | breathing, now and then an ear or a tail |
| GRAZE | 1 | head down to the ground, chewing; a chicken pecks |
| LOOK | 2 | head up; the body already faces the player |
| LIE | 3 | legs under the body; a chicken sits |
| BOLT | 4 | running in fright: ears back, longer steps |
| PERCH | 5 | a pig on a lily pad. It stands quite still and turns to look at you. Very rare: please make it worth finding |

`look`: the lowest two bits (0 to 3) are the coat, for example four patterns of cow. Bit 16 (`Animal.SHORN`) is a sheep without wool: thinner, pink-grey.

## To the server
| Message | Send it when |
|---|---|
| `Hold(item)` | the thing in hand changed. `Main` does this already |
| `Strike(id)` | left click on an animal that is nearer than the block behind it. It is not harmed: it jumps and runs, and its friends start too |
| `Tend(id, item, bag)` | right click on an animal. Shears on a woolly sheep give wool. `bag` as in `Place` |

The server checks the distance. To find what is pointed at, test the ray against the body box from the table, up to `Rules.REACH`; I left this to you, as you know where the animals are drawn.
Left and right click must not also dig or place when an animal was hit.

## New things
`WOOL`, `SHEARS` (two iron ingots, corner to corner). Textures are drawn.
Running `tools/draw_textures.py` with another version of the image library rewrites every file with the same picture; commit only the ones you changed.

## News
- The server side is ready on `agent/herds`: animals appear by themselves, wander, follow wheat and bolt. No message changed.
- The plant is called `WHEAT_CROP` (it was `WHEAT_PLANT` for a few minutes).
- On slopes and slabs y is the true height of the feet, so you need not correct it.
- To see the pig: it is on about one swamp land in twelve that has lily pads. For a picture, put `new ToClient.Animal(1, (byte) 2, (byte) 0, (byte) 5, x, y, z, yaw)` into `ClientWorld` yourself.
- Now on top of `agent/farming`: `WHEAT_CROP` and `WHEAT` are farming's. `Tend` with wheat in hand feeds any animal: it gets pose GRAZE for two seconds. No message changed.
