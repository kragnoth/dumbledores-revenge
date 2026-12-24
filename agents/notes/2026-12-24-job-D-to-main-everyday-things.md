for main: furnace, torch, lantern, door, ladder, bed, glass, three ores, bronze and diamond, buckets, food, iron armour

- **Numbers**: ten new blocks (93 of 128 used). Direction, halves, open and lit are in the shape, as a fourth kind beside octants, slopes and posts: `Shapes.FITTING`, read by `Fittings`. A new thing that hangs or faces a way needs a line in `Fittings`, a drawing in `FittingModel` and no change in `Mesher`.
- **Popping off**: `GameServer.set` asks the six neighbours of every change (`loosen`). Taking one half of a door or bed takes the other silently; whoever called answers for the one item.
- **Furnace**: `furnaces.bin`, its own file, so `machines.bin` did not change. All furnaces work in every tick, also where no land is loaded; the lit look follows when the land comes back.
- **Bucket**: `ToServer.Use` on the cell to empty or fill. No new message.
- **Veins**: the new ores have their own random numbers, so for one seed gravel and crystals lie where they lay; compared over 676 chunks, only rock had turned into ore. `Terrain.VERSION` is unchanged: old worlds get the new ores where nobody has changed the land yet.
- **Merging**: Job C also appends blocks and materials. Whichever comes second changes its numbers, so do that before anyone keeps a world.
- `Digging` (pull request 7) clamps its table at iron: diamond tools dig like iron until it gets a fourth step. Bronze counts as iron.
- **Without a recipe**: bread waits for wheat, cooked meat for animals. **To do once agent/herds is in main**: a recipe for bread from WHEAT, and WOOL in place of the vines in a bed.
- **Ladders**: one line and one small method in `Player`; agent/movement rewrote that place, so keep `climb` when merging.
- Not tried by hand: how climbing and the doors feel. Checked in still pictures and a 20 second robot run.
