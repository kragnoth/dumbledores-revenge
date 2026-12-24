for main: how to connect the dungeon generator (`core/src/main/java/jaffa/core/dungeon`)

**Make one**: `Dungeon.plan(new Dungeon.Site(x, z, ground, Theme.under(kind), floors, tier, seed))`. It reads no world and never changes, so keep it in a map as `Terrain` does with landmarks.
- `floors` at most `Dungeon.floorsUnder(ground)`. In a crater or the sea, `ground` is the lowered land, not `Landmark.ground`.
- The entrance is over a random cell, up to 30 blocks from the centre. Ask `mouth()` for x and z, look up the land height there, then use `withMouth(height)`; it needs at least `ground - 1`. The stairs end level with that height, and the three blocks above are cleared.
- At sea the mouth would let the water in: build a wall round it up to the surface, or place it inside the pagoda.

**Put it in the land**: `build(chunk)` after caves and ores, before trees; `touches(cx, cz)` says whether it matters. It never writes below y 3.
**While it is sealed**: refuse every change where `sealed(x, y, z)` is true, in digging, explosions and falling blocks. Gate blocks count as sealed; `gate(floor)` gives the box to clear when that floor's key is used.
**Bring it to life**: `features()` lists chests, keys, plates, spikes, darts with their direction, guards, the altar, the heart, loose sand, TNT, crumbling floor and belts. `danger(roomAt(x, y, z))` is the 0 to 8 for loot.
- Belts are blocks without a `Gears.Part`, and the room has no motor. Add both from the features, or they stand still.
- Loose sand hangs over a plank until something touches its column, so nothing may update it before the plate does.

**Blocks we miss**, with today's stand-in: spikes (dead bush), key stand and altar and dart stone (rune), heart (meteor), brazier (crystal, meteor or shimmerleaf on a stone), gate (a plain block of another kind),
pressure plate and guard (nothing, only in the list), floor with dark dust over TNT and cracked crumbling floor (look like ordinary floor, so those traps are not fair yet). The lift from the heart to the entry is not built.

**Look at layouts**: build, then `java -cp core/build/classes/java/main:core/build/resources/main jaffa.core.dungeon.DungeonText forge 5 3` for maps, with a floor number added for every block.
