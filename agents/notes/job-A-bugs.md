open
# Job A to main: bugs in files that main is changing

Found on `d1774a1`. Pictures and commands are in `research/feel/PLAYTEST_OUR_GAME.md`; numbers in brackets refer to it.
The old instant sand is out of date there, but where sand is *generated* (bug 1) still matters for the new falling sand.
Nothing about slabs, stairs, slopes, posts or fences: that code was not in my checkout.

## Terrain.java: patch ready
`git apply agents/notes/job-A-terrain.patch` adds three failing tests (`TerrainTodoTest`) and the fix for each.
Without the fix all three fail; with it they and all other tests pass, on top of this branch.

| | Seed and place | What happened | Expected |
|---|---|---|---|
| 1 (2) | 2: 358,56,61; 42: 257,54,-62 | sand with air under it, whole slabs hovering | rock over caves; sand only on something |
| 2 (3) | 6: -823,47,-176 and 330,46,-438; 2: 269,46,-716 and 25,48,-516 | cave open to still sea water | a wall between them |
| 3 (6) | 42: -88,49,202 | crystals under open sky | crystals in caves only |

Limits: slabs that touch nothing stay in the air as sandstone. I did not repeat the 8-seed scan with the patch.

**`Terrain.VERSION` must go up to 3** when this branch is merged, with or without the patch: craters, slime ponds, leaves and vines
changed for the same seed. The patch does it. Without it, chunks saved in old worlds will not fit their new neighbours.

## GameServer.java
**A flower is lost when the block under it is dug (12).** `set()` clears what no longer stands, without a drop. Expected: the drop that breaking it gives.
Suggested: in `set()`, before clearing `y + 1`, call `drop(Items.dugUp(above), 1, ...)`, but not from `explode()`. Fails today:

```java
@Test void aFlowerDropsWhenItsGroundIsDug() throws Exception {
    try (GameServer s = new GameServer(dir, 42)) {
        Fake a = new Fake(s, "a"); ready(s, a); int x = a.x() + 2, y = a.y() + 2, z = a.z();
        a.link.send(new ToServer.Place(x, y, z, Block.PLANKS.id())); a.link.send(new ToServer.Place(x, y + 1, z, Block.ROSE.id())); run(s, 3, a);
        a.link.send(new ToServer.Break(x, y, z)); run(s, 3, a);
        assertEquals(Block.AIR, a.world.get(x, y + 1, z));
        assertTrue(s.drops().stream().anyMatch(d -> d.item == Items.of(Block.ROSE)));
    }
}
```

**`visit()` lands in treetops or looks out of the biome (5).** Seed 42: REDWOOD, MAGIC_FOREST, OCEAN, JUNGLE. Suggested: choose the best of four directions.

## Client: Mesher, Renderer, Main
- Mesher (4): water takes one light level per block, so the sea floor is black. Seed 42 at 60,42,330.
- Renderer (11): map text wider than 72 dots runs over the frame. Seed 42, `--visit BLOOD_SHRINE`.
- Renderer (11): counts of 100 and more cover the item.
- Main (14): `shoot()` draws with no time passing, so the map is never redrawn. Suggested: let one `frame(1)` pass before the picture.
