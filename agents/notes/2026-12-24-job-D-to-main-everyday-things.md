for main: furnace, torch, lantern, door, ladder, bed, glass, three ores, bronze and diamond, buckets, food, iron armour

- **Numbers**: ten new blocks (97 of 128 used, with the four of farming before them). Direction, halves, open and lit are in the shape, as a fourth kind beside octants, slopes and posts: `Shapes.FITTING`, read by `Fittings`. A new thing that hangs or faces a way needs a line in `Fittings`, a drawing in `FittingModel` and no change in `Mesher`.
- **Popping off**: `GameServer.set` asks the six neighbours of every change (`loosen`). Taking one half of a door or bed takes the other silently; whoever called answers for the one item.
- **Furnace**: `furnaces.bin`, its own file, so `machines.bin` did not change. All furnaces work in every tick, also where no land is loaded; the lit look follows when the land comes back.
- **Bucket**: `ToServer.Use` on the cell to empty or fill. No new message.
- **Veins**: the new ores have their own random numbers, so for one seed gravel and crystals lie where they lay; compared over 676 chunks, only rock had turned into ore. `Terrain.VERSION` is unchanged: old worlds get the new ores where nobody has changed the land yet.
- **Merged with farming (#24)**: one `BREAD`, theirs. A lit furnace counts as light for crops. A torch, door or bucket of water on a crop leaves what the crop was worth.
- **Held things**: `Textures.picture(item)` says what is shown flat. A new block that hangs on walls needs nothing more to be held.
- **Digging**: every block has its line in `Digging.matter`. Bronze digs like iron; diamond takes a third fewer blows than iron. No hoes of bronze and diamond yet.
- **Without a recipe**: cooked meat waits for animals. **To do once agent/herds is in main**: WOOL in place of the vines in a bed.
- **Ladders**: one line and one small method in `Player`; agent/movement rewrote that place, so keep `climb` when merging.
- Not tried by hand: how climbing and the doors feel. Checked in still pictures and a 20 second robot run.
