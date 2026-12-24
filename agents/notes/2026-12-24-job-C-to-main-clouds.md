for main: clouds you sink into: the block is built, the banks are yours

`core/Clouds.java` has the rule and its numbers; `Block.CLOUD` is the block, with a `Shape` of its own because it is drawn like a cube but nothing rests on it.

- **Standing**: you sink 0.6 blocks a second. When the feet come out below, the body hangs for about a second more, and a hop still saves you.
- **Hopping** (jump held): up at 2.6 a second in thick cloud, a gentle bobbing on top. That makes it a slow lift too.
- **Falling in** from any height and at any speed: held by the first layer, at most 4 blocks a second inside, no nod of the view.
- **Things, falling blocks, lit TNT** go straight through. Sand that ends in a cloud on the floor takes its place, and the cloud drops as an item.
- **Animals, creatures and rafts** sink through softly too. Path finding does not count cloud as a floor, so nobody plans a way over it, but walks through low cloud.
- **Building**: one item for one block. Cloud is not built over by accident, as grass is. From inside one you point at what is beyond. Running water washes it away, and it drops.
- **Not firm ground** for plants, sand and anything that asks `solid`, `opaque`, `carries` or `standsOn`.

## At the merge
- `Digging.matter`: change `case SNOW -> Matter.SNOW;` to `case SNOW, CLOUD -> Matter.SNOW;`. Soft, and a shovel helps.
- `Block.replaceable()` is changed here and on `agent/job-D`; it needs both: `!solid() && this != CLOUD && shape != FITTING`.
- `Mesher`: two small additions in one place, `CLOUD` beside `CUBE, LIQUID`, and no faces between two clouds. For job A, who works in that file.
- `Renderer`: three words where the view under water is coloured, so that it is white inside. The drawing of chunks is untouched.
- For the sounds of job B: a breathy puff when cloud catches somebody. `Clouds.caught` returns true at that moment.

## How I would lay the banks
Tried by hand for a picture, not in the generator.
1. **Where**: beside slime islands, one to three banks each, 6 to 20 blocks from the rim, tops at the height of the island's edge or up to 3 lower, so that you can jump over with a run. Use the island's own seed, so any chunk can be made first.
2. **Shape**: 3 to 5 overlapping flat ellipses, each 4 to 9 blocks in half length and 4 to 6 in half width. Thickness from the ellipse, `h = sqrt(1 - d)`: 3 layers where h > 0.72, 2 where h > 0.4, else 1. Flat below, lumpy on top.
3. **Reward**: one more bank further out and 6 higher, reached only by the lift: a small round tower of cloud, 3 wide, that you ride up with jump held.
4. **Safety**: always at least 2 layers on the side towards the island, where people land. Nothing solid within 4 blocks below a bank, or the soft drop ends in a knock.
5. **Size**: banks reach further than the island, so `Landmark.Kind.SLIME_ISLAND.radius` and the 20 in `Terrain.at` must grow with them, or they are cut off at chunk borders.
