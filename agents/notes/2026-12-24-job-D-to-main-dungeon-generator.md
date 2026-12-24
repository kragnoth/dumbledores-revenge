for main: how to connect the dungeon generator (`core/src/main/java/jaffa/core/dungeon`)

**Make one**: `Dungeon.under(terrain, landmark, floors, tier)`. It takes the ground from the lowest land over the rooms, has fewer floors where that is needed, and ends its stairs level with the lowest land beside the mouth, cut open to the sky.
**Ask through `Dungeons`, one for each world**: `new Dungeons(terrain, floors, tier).under(landmark)`. Working one out takes about 4 ms and at worst tens, so it must happen once for each landmark and never once for each chunk; `Dungeons` keeps the answer, null included, and may be asked from any thread.
It asks only for heights and `Terrain.wet`, a new question for liquid on the ground, and never throws. The mouth keeps two blocks away from water and lava and out of the middle of small landmarks; where it would not, the rooms are laid out anew.
- **Under the sea it gives null for now** (pagoda, giant tree island), until there is a wall round the mouth.
- Natural slopes need nothing special as long as `height` counts them as ground: `build` replaces whole cells, shape included, and clears two blocks more than the highest land over the mouth.
- Trees are made after it and may still grow over the mouth: keep them off the 7 x 7 blocks round `mouth()`.
- `plan(site)` and `withMouth(y)` are still there for tests and other places; those do throw if the height does not fit.

**Put it in the land**: `build(chunk)` after caves and ores, before trees; `touches(cx, cz)` says whether it matters. It never writes below y 3.
**While it is sealed**: refuse every change where `sealed(x, y, z)` is true, in digging, explosions and falling blocks. Gate blocks count as sealed; `gate(floor)` gives the box to clear when that floor's key is used.
**Bring it to life**: `features()` lists chests, keys, plates, spikes, darts with their direction, guards, the altar, the heart, loose sand, TNT, crumbling floor and belts. `danger(roomAt(x, y, z))` is the 0 to 8 for loot.
- Belts are blocks without a `Gears.Part`, and the room has no motor. Add both from the features, or they stand still.
- Loose sand hangs over a plank until something touches its column, so nothing may update it before the plate does.

**Blocks we miss**, with today's stand-in: spikes (dead bush), key stand and altar and dart stone (rune), heart (meteor), brazier (crystal, meteor or shimmerleaf on a stone), gate (a plain block of another kind),
pressure plate and guard (nothing, only in the list), floor with dark dust over TNT and cracked crumbling floor (look like ordinary floor, so those traps are not fair yet). The lift from the heart to the entry is not built.

**Look at layouts**: build, then `java -cp core/build/classes/java/main:core/build/resources/main jaffa.core.dungeon.DungeonText forge 5 3` for maps, with a floor number added for every block.
