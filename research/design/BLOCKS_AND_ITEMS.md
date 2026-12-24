# Blocks and items: how many, and which

Written 2026-12-24 against `origin/main` at `059d1d4`. **[C]** counted or read in our code. **[W]** read on the web. **[G]** general knowledge. Lists of new things are proposals. No names, texts or pictures are taken over from another game; everyday words such as "ladder" or "iron block" are everyday words.

## The answer
| | Game version of our sources (1.2.5) | Jaffa today [C] | After step 1 | After all three steps |
|---|---|---|---|---|
| **Kinds of block, no shapes** | 98 | 86 | 161 | 299 |
| **Blocks that look different, no shapes** | 131 | 86, not counting the five plants inside CROP | 165 | 360 |
| Shapes counted as blocks of their own | 11 more kinds | 24 blocks x 8 shapes = 192 | | about 113 x 8 = 904 |
| **Items that are not blocks** | 141 | 61 | 149 | 293 |

- **Step 1 alone passes the old game in every row.** The rest is what makes the world ours.
- The new things are 274 blocks to look at (in 213 block numbers) and 232 items.
- The game of today is far larger: about 1,159 block numbers in version 1.21.11, by one unofficial count that includes technical blocks and shapes [W 2]. If that was meant, shapes are what gets us near it, not a longer list.

**Two things to settle before the first new block**
1. **One byte ends soon.** 100 numbers are used, 28 are left up to 127. Step 1 needs 75, all steps 213: 313 in the end. That is more than an unsigned byte holds as well, so go to 16 bits at once.
2. **Item numbers collide.** Items below 128 are blocks and 128 upwards are materials (`Items.FIRST_MATERIAL` [C]), and both are saved in bags and chests. Block number 128 would be read as coal. Easiest way out: keep all old numbers, and give blocks from 128 up the item number `8192 + number`. Pieces of blocks sit at `4096 + number` and gear at `1 << 20` [C], so that room is free. `Items.block`, `of`, `valid` and `name` are the places to change, and `Textures.picture` in the client.

## 1. How the old version was counted
**Which version.** Our main series was played with a pack on 1.2.5 (BRIEF, "Tekkit Classic"). Later series used 1.4.7 and 1.6.4. The packs added hundreds of blocks more: our own list `research/art/blocks.tsv` has 609 rows for that pack, some of them two sides of the same block. The wish names the game, so the packs are not the measure.

**How.** Every block number from 1 to 124 and every item number from 256 to 385 and 2256 to 2266 was put into one family by hand; a script checked that none is missing or there twice. The page [W 1] says it is for 1.2.5 but also lists later things, so the numbers above those limits were cut off, and the numbers it leaves out were filled in from general knowledge [G]. The upper limits themselves are general knowledge too. An error of one or two is possible.

| Family of blocks | Numbers | Second states | Only shapes | **Kinds** | Look different |
|---|---|---|---|---|---|
| Rock | 9 | 1 | 0 | 8 | 10 |
| Ground | 11 | 0 | 1 | 10 | 10 |
| Wood | 2 | 0 | 0 | 2 | 8 |
| Plants and leaves | 21 | 2 | 0 | 19 | 26 |
| Liquids | 4 | 2 | 0 | 2 | 2 |
| Ore | 7 | 1 | 0 | 6 | 6 |
| Glass, sponge, egg | 3 | 0 | 0 | 3 | 3 |
| Metal and gem blocks | 4 | 0 | 0 | 4 | 4 |
| Devices, signals, portals | 20 | 4 | 0 | 16 | 16 |
| Furniture and stations | 14 | 3 | 0 | 11 | 11 |
| Rails | 3 | 0 | 0 | 3 | 3 |
| Coloured wool | 1 | 0 | 0 | 1 | 16 |
| Bricks, doors, stairs, fences | 19 | 0 | 10 | 9 | 12 |
| Lights | 6 | 2 | 0 | 4 | 4 |
| **All** | **124** | **15** | **11** | **98** | **131** |

"Second states" are numbers for the same thing lit, flowing or half moved. "Look different" counts the 16 wools and the 4 kinds of wood one by one.

| Family of items | Number |
|---|---|
| Tools | 25 |
| Weapons | 5 |
| Armour | 20 |
| Food | 16 |
| Materials | 34 |
| Seeds and crops | 5 |
| Carried things that get placed | 8 |
| Buckets and bottles | 7 |
| Travel | 8 |
| Books | 1 |
| Spawn eggs | 1 |
| Records | 11 |
| **All** | **141** |

Potions, dyes and eggs for creatures count as one number each, as they did then. Sixteen dyes would add 15.

**Ours today [C].** The list `Block` has 100 entries. Air, the 12 steps of running water and lava, and wet farmland are not kinds: 86. The list `Material` has 61. Of the blocks, 24 can take shapes, and a player can choose eight besides the whole block: slab, upright slab, stair, slope, gentle slope, strip, post, fence.

## 2. What the list is built on
1. **A thing gets in for one of three reasons:** it tells whose place this was, it does something you can see, or it makes one land different from the next.
2. **One stone, many shapes.** We never list stairs, halves, walls or fences. A new brick is one picture and nine ways to build.
3. **Small things share a number.** Saplings, wild plants, cloth, coloured glass, banners and dishes keep their kind in the shape number, as CROP and TRELLIS do today [C]. Things that can be cut into shapes cannot do that, because the shape number is taken.
4. **Twelve colours, not sixteen,** and they are the colours of the nations. Every one must be told from its neighbour at dusk.
5. **Left out on purpose:** a second world of fire, portals, potions with ingredients from monsters, wires and signal dust, books of story, gear for enchanting. None of it belongs here.

## 3. The blocks
"Numbers" is what it costs in block numbers. A star marks what is already drawn or built on a branch.

**Step 1: 79 to look at, 75 numbers**

| Family | How many | Numbers | Which | Why |
|---|---|---|---|---|
| Dressed stone of the nations: brick | 8 | 8 | limestone brick, cobble brick, claystone brick, sandstone brick, stone brick, redwood shingle, jungle stone brick, marble brick | walls. One look says whose wall it is |
| Sign brick, one for each nation | 8 | 8 | wheat-ear brick, leaf brick, eel brick, half-sun brick, hook brick, ring brick, stair brick, eye brick | one in every wall or so; also over doors |
| Rock and ground | 18 | 18 | mossy stone, mossy cobblestone, chalk, pumice, petrified wood, salt rock, clay, mud, peat, wet sand, black sand, ash, cracked dry ground, forest floor, moss, ice, blue ice, trodden path | each land gets a ground of its own under your feet |
| Wood: logs and leaves | 8 | 8 | pine log, willow log, willow leaves, jungle log, jungle leaves, palm log, palm leaves, charred log | the pine and the jungle stand on ordinary logs today |
| Planks | 7 | 7 | redwood planks, pine planks, willow planks, jungle planks, silverwood planks, greatwood planks, charred planks | the cheapest way to more buildings: every shape works at once |
| Ore and crystal in rock | 8 | 8 | silver ore, gold ore, sulphur vein, salt vein, amber in stone, jade in stone, clear crystal in stone, lodestone | each has a land where it is common, see the nations |
| Kitchen | 6 | 2 | pan, pot, stew kettle, apple pie, pumpkin pie, harvest board | two numbers, COOKWARE and DISH, see FARMING_AND_COOKING |
| Dungeon | 12 | 12 | dungeon brick, mossy dungeon brick, gate, brazier, dungeon bars, spikes, pressure plate, dart stone, key stand, marking bench, ashen altar, heart | the twelve that LOOT_AND_DUNGEONS asks for |
| Machines drawn already | 4 | 4 | peg drum*, chime*, hot meteor*, cloud* | on branches today |

**Step 2: 134 to look at, 95 numbers**

| Family | How many | Numbers | Which | Why |
|---|---|---|---|---|
| Worn brick, one for each nation | 8 | 8 | cracked limestone brick, mossy cobble brick, slimy claystone brick, wind-worn sandstone brick, frost-split stone brick, rotten shingle, overgrown jungle brick, dull marble brick | ruins. Made from the good ones by the history, so a wall ages |
| Floors of the nations | 8 | 8 | red floor tile, parquet, slate cobbles, blue mosaic, checked stone floor, end-grain floor, jade floor tile, star mosaic | inside, and what is left when walls are gone |
| Roofs of the nations | 7 | 7 | wood shingles, reed thatch, dune dome plaster, turf roof, bark roof, leaf thatch, silver tiles | with ROOF_TILE for the Field way there are eight |
| Saplings | 8 | 1 | oak sapling, redwood sapling, pine sapling, willow sapling, jungle sapling, silverwood sapling, greatwood sapling, palm sapling | one number, the kind in the note, as CROP does |
| Wild plants | 22 | 1 | fern, reeds, cattail, heather, lavender, snowdrop, marsh marigold, bog cotton, thistle, clover, sunflower, jungle orchid, bramble, aloe, desert bloom, brown cap, red cap, glow cap, fallen leaves, kelp, red coral, blue coral | two or three per land. One number |
| Metal and other massive blocks | 12 | 12 | iron block, copper block, green copper, tin block, bronze block, silver block, gold block, steel block, coal block, hay bale, stacked logs, crate of apples | built from nine; stores and shows what you have |
| Metalwork to look through | 5 | 5 | iron bars, grating, hanging chain, window with leading, round window | factory floors, cells, towers |
| Plaster, 12 colours | 12 | 12 | white plaster, cream plaster, ochre plaster, wheat plaster, brick red plaster, rust plaster, moss plaster, dark green plaster, jade plaster, deep blue plaster, violet plaster, soot plaster | smooth painted walls in every shape; the two colours of each nation are in it |
| Cloth, 12 colours | 12 | 1 | white cloth, cream cloth, ochre cloth, wheat cloth, brick red cloth, rust cloth, moss cloth, dark green cloth, jade cloth, deep blue cloth, violet cloth, soot cloth | whole blocks only, so one number is enough |
| House and furniture | 30 | 30 | table, stool, bench, shelf, cupboard, bookshelf, barrel, crate, basket, sack, fireplace, chimney pot, wall sign, picture frame, flower pot, candle, curtain, rug, wall clock, bell, tool rack, armour stand, drying rack, loom, anvil, writing desk, plinth, weathercock, scarecrow, washtub | makes the houses in the land worth entering, and yours worth showing |
| Finds in ruins | 10 | 10 | clay urn, coin heap, stone chest, picture stone, waystone, grave mound, cracked floor, cobweb, rotten planks, lost cart | urns break with a good noise; the picture stone tells the history |

**Step 3: 61 to look at, 43 numbers**

| Family | How many | Numbers | Which | Why |
|---|---|---|---|---|
| Lamps of the nations | 7 | 7 | bracket torch, eel-oil lamp, glass dome lamp, iron brazier, basket fire, fire bowl, crystal lamp | with LANTERN for the Field way there are eight |
| Coloured glass, 12 colours | 12 | 1 | white glass, cream glass, ochre glass, wheat glass, brick red glass, rust glass, moss glass, dark green glass, jade glass, deep blue glass, violet glass, soot glass | as cloth |
| Banners, one for each nation | 8 | 1 | wheat-ear banner, leaf banner, eel banner, half-sun banner, hook banner, ring banner, stair banner, eye banner | moves in the wind; also stolen goods |
| Machines to come | 34 | 34 | hand crank, windmill sail, clutch, lever, button, pusher, lift platform, saw, drill, bellows, fan, pump, pipe, tank, tap, mixer, sprinkler, sweep arm, belt splitter, sorting gate, crane drum, rope, winding pulley, oil burner, steam boiler, steam engine, flywheel, speed gauge, rail, points, buffer stop, signal arm, big light, horn | each turns, moves or makes a noise you can see; no black boxes and no wires |

See [WORLD_HISTORY](WORLD_HISTORY.md) for the nations, their stone and their signs. In a list of eight the order is always: Field, Wood, Fen, Dune, Frost, Giantwood, Vine, Glimmer.

## 4. The items

**Step 1: 88**

| Family | How many | Which | Why |
|---|---|---|---|
| Metals | 14 | silver lump, gold lump, sulphur, steel ingot, silver ingot, gold ingot, meteor iron, copper plate, bronze plate, steel plate, gold plate, iron nail, wire, gear scrap | smelt, press and mend |
| Stones worth keeping | 7 | flint, clear crystal, amber, jade, salt, lodestone chip, star glass | each from one land |
| Tools still missing | 14 | bronze hoe, diamond hoe, shears*, spyglass, fishing rod, grappling hook, hammer drill, paint brush, trowel, flint striker, measuring rope, watering can, bellows by hand, lock pick | a thing to do for each; the trowel lays rows, the brush colours plaster |
| Crops and seeds | 13 | maize, ember pepper, snowberry, hops, rice, onion, beet, flax seed, tea leaves, mushroom, honeycomb, egg, milk bucket | most use the CROP and TRELLIS numbers that exist |
| In the kitchen | 8 | flour, dough, juice, fat, cheese, butter, spice, sugar | see FARMING_AND_COOKING |
| Dishes | 20 | flatbread, fried greens, popcorn, baked apple, fried egg, berry syrup, jam, grape jam, ember stew, hearty stew, porridge, soup, odd broth, cheese bread, fish pie, berry tart, honey cake, roast maize, rice bowl, pickles | short effects, no hunger bar |
| Going about | 12 | raft*, rowing boat, cart, saddle, lead rope, compass, pocket clock, travel book, map leaf, kite, bedroll, bucket of oil | the world is large; this is what makes it a journey |

**Step 2: 74**

| Family | How many | Which | Why |
|---|---|---|---|
| Raw stuff | 20 | clay lump, brick, leather, hide, bone, feather, wool*, thread, rope coil, flax, cloth roll, beeswax, resin, tar, charcoal, wood ash, paper, parchment, glue, tallow | from animals, plants and seeps |
| Weapons of the nations | 8 | harvest scythe, leaf bow, eel spear, half-moon blade, hook axe, ring maul, obsidian-edged club, glass foil | one each: its outline says who made it. Bases for the gear system |
| More to fight with | 10 | sling, crossbow, arrow, bolt, fire arrow, rope arrow, round shield, tower shield, smoke pot, bomb | arrows only where the base needs them |
| Clothing and armour | 18 | hide cap, hide coat, hide trousers, hide boots, bronze helmet, bronze chestplate, bronze leggings, bronze boots, steel helmet, steel chestplate, steel leggings, steel boots, straw hat, swimming fins, snow shoes, diving helmet, warm cloak, work gloves | the last six change how you travel, not how you fight |
| Dyes | 12 | white dye, cream dye, ochre dye, wheat dye, brick red dye, rust dye, moss dye, dark green dye, jade dye, deep blue dye, violet dye, soot dye | from flowers, ores and soot; wash out in a washtub |
| Paper and secrets | 6 | blank book, rubbing, old map scrap, sealed letter case, building plan, recipe leaf | a plan shows how to build one machine; no pages of story |

**Step 3: 70**

| Family | How many | Which | Why |
|---|---|---|---|
| Steel set | 5 | steel pickaxe, steel axe, steel shovel, steel sword, steel hammer | between iron and diamond |
| Coins, one for each nation | 8 | wheat-ear penny, leaf token, eel ring, half-sun coin, hook bar, holed coin, stair bead, eye shell | small loot with a sign; nothing to buy at first, so they decorate and melt down |
| Stolen goods: cups | 8 | harvest cup, carved horn, eel-oil flask, blue glass goblet, iron tankard, burr wood bowl, jade beaker, crystal cup | stand on a shelf or plinth. The heart of "ill-gotten gains" |
| Stolen goods: figures | 8 | straw king, wooden stag, bronze eel, sun rider, walrus tooth carving, little gear man, stair cat, sleeping moon | the same |
| Stolen goods: jewels | 8 | wheat brooch, leaf pin, black pearl, sun collar, hook ring, red wood bangle, jade ear plug, eye pendant | the same |
| Dungeon keys | 7 | vault key, hall key, cistern key, star key, forge key, harbour key, root key | one picture for each theme |
| Fish and meat | 8 | raw meat, river trout, mud eel, ice cod, reef fish, cave blindfish, crayfish, cooked fish | one fish for each kind of water |
| Drinks and bottles | 10 | glass bottle, water bottle, cider, barley beer, tea, warm milk, glowing tonic, swift tonic, salve, oil flask | a few with an effect |
| Tunes for the peg drum | 8 | mill song, walking song, rain on boards, the long wall, harvest dance, under the ice, slow tide, night belt | own tunes. Found, not made; the drum plays them |

## 5. Order of building
**Before all:** wider block numbers and the item numbers above. Then in portions that can each be looked at and merged alone:

| # | Portion | Blocks | Items | Why here |
|---|---|---|---|---|
| 1 | Planks, logs and leaves, rock and ground | 33 | 0 | no new rules at all: pictures and one line each. Every land changes the same evening |
| 2 | Bricks and signs of the nations | 16 | 0 | the ruins and the history need them |
| 3 | The dungeon's twelve | 12 | 0 | loot has a home; the generator uses stand-ins today [C] |
| 4 | Ores, metals, stones worth keeping | 8 | 21 | a reason to dig in each land |
| 5 | Kitchen, dishes, crops | 6 | 41 | designed already in FARMING_AND_COOKING |
| 6 | Tools still missing, going about | 0 | 26 | the most new things to *do* |
| 7 | What waits on branches | 4 | 0 (raft, wool and shears are counted in their families) | merge |
| 8 | Step 2: floors, roofs, worn bricks, plaster, cloth, dyes, then house and furniture | 134 | 74 | ruins become houses |
| 9 | Step 3: colour in glass and banners, stolen goods, machines | 61 | 70 | one machine at a time |

**What it costs to draw.** 274 pictures sounds worse than it is. Eight signs are one 8x8 mark each on a brick that exists. Worn bricks are the good ones with a layer of cracks, moss or frost. Plaster, cloth and glass are one drawing each in twelve colours, planks one drawing in seven. That takes away about 50 drawings (estimate). What is left in work is furniture and machines, because they need a model as well.

**Watch while adding**
- **Frame rate.** A block that is a whole cube costs nothing new. Furniture and machines do: as many boxes as a chair needs, no more, and no moving part that stands still on the other side of the hill.
- **The list of blocks to choose from.** With more than 200 entries a flat list is no longer usable. Sort it by family as here, with a word search; that has to come with portion 2.
- **Two bricks that look alike are one brick.** Put all bricks side by side at 32x32 and at twenty blocks' distance before merging. If two cannot be told apart, drop one.
- **Pictures in one go.** The coherence pass over all pictures is planned for after the open branches; portions 1 and 2 belong before it.

## 6. Not checked
- No picture for this list was drawn except the example sheet at the end of the [storyboards](storyboard/index.html).
- How much memory and loading time 300 pictures of 32x32 need was not measured.
- The count of 113 blocks that take shapes assumes that ice, crystals, ores, furniture and machines do not.
- The history needs portions 2 and 3 only for how things look; it runs without them.

## Sources
1. [Item list for 1.2.5](https://nodecraft.com/tools/minecraft/item-ids?version=1.2.5), read 2026-12-24. Mixed with later versions, see section 1.
2. [How many blocks, unofficial count](https://craftdex.net/de/guides/how-many-blocks-in-minecraft), read through a search extract only.
3. Our own: `Block`, `Items`, `Placing`, `Shapes`, `dungeon/Theme` on main; the branches peg-drum, falling-star, clouds, raft, herds; `research/BRIEF.md`, `research/art/blocks.tsv`, LOOT_AND_DUNGEONS, FARMING_AND_COOKING.
