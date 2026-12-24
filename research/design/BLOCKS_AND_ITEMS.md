# Blocks and items: how many, and which

Written 2026-12-24 against `origin/main` at `059d1d4`. **[C]** counted or read in our code. **[W]** read on the web. **[G]** general knowledge. Lists of new things are proposals. No names, texts or pictures are taken over from another game; everyday words such as "ladder" or "iron block" are everyday words.

## The answer
| | 1.2.5, the version of our sources | Game of today (26.1.2) | Jaffa today [C] | After step 1 | After step 3 | After step 4 |
|---|---|---|---|---|---|---|
| **Blocks that look different, no shapes** | 131 | 685 | 86 | 165 | 360 | **528** |
| the same, each colour set and each wood set counted once | | 383 | 86 | | | 470 |
| **All block numbers, shapes and doubles included** | 124 | 1,144 | 100 | | | **1,848** forms: 528, and 165 of them x 8 shapes |
| **Items that are not blocks** | 141 | 495 | 61 | 149 | 293 | **495** |

- **Against the old version** step 1 alone passes every row.
- **Against the game of today** step 4 reaches the item number, and passes 1,144 as soon as shapes count on both sides. Without shapes it stays at 528 against 685. **I would leave it there.** 206 of those 685 are the same thing in sixteen colours and 146 the same thing in twelve woods; count each set once and we are ahead.
- The new things are 442 blocks to look at (in 336 block numbers) and 435 items. ("Raw meat" of step 3 is replaced in step 4, so one less in the total.)

**Two things to settle before the first new block**
1. **One byte ends soon.** 100 numbers are used, 28 are left up to 127. Step 1 needs 75, steps 1 to 3 213, step 4 another 123: 436 in the end. That is more than an unsigned byte holds as well, so go to 16 bits at once.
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

Potions, dyes and eggs for creatures count as one number each, as they did then.

**The game of today, by family.** Counted by script from the lists in our source folder for 26.1.2: 1,144 names of blocks and 495 of items that are not blocks. Only names were counted; nothing was copied. Three families of copper things are made in groups (24 numbers) and are not among the 1,144.

| Family | All | Only shapes | Doubles | **Rest** | Ours after step 3 | Ours after step 4 |
|---|---|---|---|---|---|---|
| Rock | 29 | 0 | 3 | 26 | 13 | 21 |
| Ground | 30 | 0 | 1 | 29 | 27 | 27 |
| Wood | 59 | 0 | 0 | 59 | 20 | 28 |
| Plants and leaves | 200 | 0 | 77 | 123 | 54 | 90 |
| Liquids | 2 | 0 | 0 | 2 | 4 | 4 |
| Ore | 27 | 0 | 11 | 16 | 13 | 13 |
| Odds and ends | 17 | 0 | 7 | 10 | 1 | 1 |
| Metal and gem blocks | 84 | 0 | 70 | 14 | 12 | 12 |
| Devices, signals, portals | 45 | 0 | 11 | 34 | 65 | 81 |
| Furniture and stations | 129 | 0 | 53 | 76 | 49 | 105 |
| Rails | 4 | 0 | 0 | 4 | 0 | 0 |
| Sets in many colours | 208 | 0 | 16 | 192 | 44 | 56 |
| Bricks, doors, stairs, fences | 284 | 201 | 4 | 79 | 49 | 81 |
| Lights | 26 | 0 | 5 | 21 | 9 | 9 |
| **All** | 1,144 | 201 | 258 | **685** | 360 | **528** |

"Doubles" are potted, waxed and weathered copies, things on a wall instead of on the floor, dead corals and coral fans, the ores a second time in the deep rock, plant stems, and blocks only the game itself uses. That is a wider net than a first count of about 172, which left about 771; hence 685 here. Both are fair; the line is a matter of taste.

| Family of items | Today | Ours after step 4 |
|---|---|---|
| Tools and tackle | 41 | 51 |
| Weapons | 24 | 40 |
| Armour | 30 | 54 |
| Animal armour, harnesses, saddle | 29 | 0 |
| Eggs that place a creature | 87 | 0 |
| Records | 22 | 8 |
| Patterns, templates, sherds | 52 | 27 |
| Boats and carts | 26 | 20 |
| Bags in colours | 17 | 0 |
| Dyes | 18 | 12 |
| Buckets and bottles | 19 | 19 |
| Food | 40 | 109 |
| Seeds | 8 | 2 |
| Materials, books and the rest | 82 | 69 |
| Finds and treasure | 0 | 71 |
| For fun | 0 | 14 |
| **All** | **495** | **496**, less the raw meat that is replaced |

## 1b. Where chasing the number would be padding
**In the game of today** 87 of the 495 items are eggs that place a creature, 52 are patterns, templates and sherds, 33 are bags and harnesses in sixteen colours, 20 are boats in ten woods. Count each such set once and 278 items are left. **We pass that at step 3 with 293.** So the feeling "there is as much as in the other game" comes at step 3. Step 4 is for our world, not for the count.

**Do not do these, even if the number asks for it:**
- **An egg for each creature.** A command does that. +87 for nothing.
- **Everything in sixteen colours.** Beds, candles, chests, bags, carpets: a brush and a dye colour the thing you have. Colour is a property there, not a new item.
- **Every wood again as door, trapdoor, button, sign, boat, shelf.** One boat, drawn in the wood it was made from.
- **Ores a second time in every rock.** The ore stamp goes on any rock by itself.
- **Potted, waxed, wall-mounted, damaged and dead copies.** These are states, and we have the shape number for them.
- **Tools in ever more metals.** Six stages that differ only by a number are enough; grades and makers do the rest.
- **Blocks only commands use.**

**The weak places in my own step 4.** If something has to go, take it in this order: the four toys nobody asked for beyond top and ball, polished chalk and amber, the 32 pieces of clothing (start with two nations), and half of the goods on show. The strongest are doors, statues, chests and shields of the nations, instruments, dishes of the lands and plans: each changes what a player sees, hears or does.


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

**Step 4: 168 to look at, 123 numbers**

| Family | How many | Numbers | Which | Why |
|---|---|---|---|---|
| Doors of the nations | 8 | 8 | plank door with iron bands, leaf-carved door, reed door, blue lattice door, hook-latch door, round door, stone curtain door, mirror door | you meet it before anything else of a house. Stands beside the plain door |
| Pillars of the nations | 8 | 8 | limestone pillar, carved post, stilt pile, sun pillar, hewn stone pillar, ringed pillar, jade pillar, fluted marble pillar | end and side differ, so posts and beams of them look right |
| Friezes of the nations | 8 | 8 | wheat frieze, leaf frieze, eel frieze, sun frieze, hook frieze, ring frieze, stair frieze, star frieze | one band along a wall says as much as a whole wall |
| Statues of the nations | 8 | 8 | stone reaper, wooden stag statue, coiled eel statue, sun disc, horned stone, gear idol, seated cat statue, tall eye stone | stand at seats and at the heart of a dungeon |
| Grave stones of the nations | 8 | 8 | sheaf stone, leaf post, bell post, sun slab, cairn stone, ring stone, step stone, moon stone | the history leaves them; no names of dead |
| Chests of the nations | 8 | 8 | granary chest, carved chest, tarred chest, studded blue chest, iron-bound chest, barrel chest, stone coffer, silver casket | you know whose treasure it is before you open it |
| Polished stone | 8 | 8 | polished stone, polished limestone, polished claystone, polished shale, polished basalt, polished obsidian, polished chalk, polished amber stone | a smooth face of each rock. All shapes work |
| Bricks of the other rocks | 8 | 8 | shale brick, basalt brick, obsidian brick, chalk brick, salt brick, pumice brick, mud brick, snow brick | for those who build with what lies around |
| Peeled logs and beams | 8 | 8 | peeled log, peeled redwood, peeled pine, peeled willow, peeled jungle log, peeled silverwood, peeled greatwood, peeled palm | the axe takes the bark off; bark goes into the tan pit |
| Small things on the ground | 16 | 1 | pebbles, driftwood, bird nest, shells, starfish, pine cones, ice crystals, salt crust, bones of a fish, mushroom ring, fallen log, root arch, glow worms, frogspawn, animal tracks, old boot | two for each land; the ground stops being empty |
| More wild plants | 16 | 1 | foxglove, bluebell, poppy, water iris, bulrush, pitcher plant, air plant, giant fern, sage, tumbleweed, sea grass, sponge plant, ice moss, cloudberry, silver bell, ember flower | so that every land has five of its own |
| Leaves with a season | 4 | 4 | golden leaves, russet leaves, blossom leaves, bare twigs | for old seats: trees somebody planted |
| Painted boards, 12 colours | 12 | 12 | white boards, cream boards, ochre boards, wheat boards, brick red boards, rust boards, moss boards, dark green boards, jade boards, deep blue boards, violet boards, soot boards | the brush does it; painted wood is what towns are remembered for |
| Goods on show | 16 | 1 | crate of cabbages, crate of tomatoes, crate of grapes, crate of maize, crate of fish, crate of eggs, sack of flour, sack of grain, sack of salt, barrel of cider, barrel of oil, cheese wheel, bolt of cloth, stack of ingots, basket of berries, string of onions | a store room you can read. Each really holds what it shows |
| Works and factory | 16 | 16 | tin-plate casing, copper casing, steel casing, riveted boiler plate, pressure tank, chimney stack, loading hatch, conveyor lift, clutch lever stand, warning stripes, factory lamp, steam whistle, weighing plate, bottling press, sawdust heap, cooling vat | more of the look of the series, still nothing you cannot see working |
| For the hands | 16 | 16 | kiln, bread oven, tan pit, potter wheel, spinning wheel, bee hive, smoking rack, cider press, butter churn, whetstone wheel, dye vat, beer cask, chopping block, quern, bird house, rain barrel | one craft each, seen from across the yard |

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

**Step 4: 203**

| Family | How many | Which | Why |
|---|---|---|---|
| Clothing of the nations | 32 | straw-lined cap, harvester coat, striped trousers, field boots, leaf hood, bark coat, green trousers, soft boots, eel-skin cap, oiled coat, wading trousers, stilt boots, sun veil, quilted coat, wide trousers, sand boots, horned helmet, mail coat, wool trousers, nailed boots, ringed helmet, leather harness, braced trousers, heavy boots, feather crown, jade breastplate, woven kilt, laced sandals, mirror mask, silver robe, star trousers, moon slippers | four pieces for each. This is what sets are made of, and a thief wears what was stolen |
| Shields of the nations | 8 | sheaf shield, leaf shield, eel-skin shield, sun shield, hook shield, ring shield, stair shield, mirror shield | the sign, carried in the hand |
| Tools of the nations | 8 | sickle, carving knife, frog lamp, sun dial, ice saw, big spanner, digging stick, tuning fork | one each that does something no other tool does |
| Stolen goods: music | 8 | reed pipe, wooden flute, marsh bell, long-necked lute, goat horn trumpet, log drum, clay whistle, glass chimes | they can be played. Eight sounds, no more |
| Stolen goods: crowns | 8 | straw crown, antler crown, black pearl crown, sun crown, iron circlet, copper ring crown, feather jade crown, moon tiara | one for each seat that fell. The last thing a dungeon gives |
| Stolen goods: the house | 8 | salt cellar, nut cracker, snuff box, perfume bottle, drinking horn stand, pocket scales, cocoa jug, music box | small, worth little, and you will want all of them |
| Stolen goods: seals and rods | 8 | reaper seal, forester seal, eel warden seal, sun rod, hook staff, gear rod, step seal, star rod | opens the picture stones of its nation |
| Rubbings | 9 | rubbing: settled, rubbing: built, rubbing: made, rubbing: beaten, rubbing: burned, rubbing: sick, rubbing: star, rubbing: buried, rubbing: left | nine deeds, nine pictures. They fill the travel book |
| Machine parts | 16 | leaf spring, valve, pipe joint, chain link, belt buckle, pusher rod, dial, crank handle, bearing, lens, saw blade, drill head, fan blade, boiler plate, rivets, whistle | found in ruins of works, needed for the machines of step 3; no part that is only a step between two others |
| Plans | 12 | plan: windmill, plan: lift, plan: saw, plan: drill, plan: pump, plan: mixer, plan: crane, plan: steam engine, plan: sprinkler, plan: conveyor lift, plan: kiln, plan: big light | loot for people who build. Each shows one working machine |
| Dishes of the lands | 16 | ploughman plate, barley broth, acorn cakes, mushroom pan, eel in green sauce, reed-root mash, date bread, spiced lamb, smoked cod, oat bannock, pine nut pie, salmon on a plank, stuffed pepper leaves, sweet corn cakes, honeyed petals, starfruit ice | two for each land, cooked from what grows there |
| Wild food | 16 | acorns, chestnuts, blackberries, wild garlic, cattail root, frogs, dates, prickly pear, cloudberries, pine nuts, bilberries, cocoa pod, banana, star fruit, glow honey, sea lettuce | two for each land |
| Animal goods | 12 | beef, mutton, pork, chicken, roast beef, roast mutton, roast pork, roast chicken, cow horn, goose down, lard, bone broth | from the animals that are there. Replaces the one "raw meat" |
| More fish | 8 | golden carp, pike, marsh perch, glass shrimp, lantern fish, flatfish, crab, old king pike | for the second visit; the last one is one of a kind for each lake |
| Things to celebrate with | 8 | red rocket, gold rocket, blue rocket, green rocket, paper lantern, flower garland, party mask, confetti bag | for the evening after the machine runs |
| Toys | 6 | spinning top, marbles, leather ball, tin boat, jumping jack, dice | no use at all. They get thrown to each other |
| To throw and to scatter | 6 | throwing net, weighted cord, blow pipe, returning stick, caltrops, oil pot | each stops or slows something instead of killing it |
| For the road | 8 | pitons, rope ladder, tent, signal flag, sled, skis, folding stool, lamp oil | each opens a way or shortens one |
| Care and cure | 6 | bandage, splint, warming tea, cooling ointment, bee balm, antidote | only with health and enemies |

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
| 10 | Step 4, a nation or a craft at a time | 168 | 203 | when the history places things and there is a reason to carry them home |

**What it costs to draw.** 274 pictures for steps 1 to 3 sounds worse than it is. Eight signs are one 8x8 mark each on a brick that exists. Worn bricks are the good ones with a layer of cracks, moss or frost. Plaster, cloth and glass are one drawing each in twelve colours, planks one drawing in seven. That takes away about 50 drawings in steps 1 to 3 (estimate). What is left in work is furniture and machines, because they need a model as well.

**Watch while adding**
- **Frame rate.** A block that is a whole cube costs nothing new. Furniture and machines do: as many boxes as a chair needs, no more, and no moving part that stands still on the other side of the hill.
- **The list of blocks to choose from.** With more than 200 entries a flat list is no longer usable. Sort it by family as here, with a word search; that has to come with portion 2.
- **Two bricks that look alike are one brick.** Put all bricks side by side at 32x32 and at twenty blocks' distance before merging. If two cannot be told apart, drop one.
- **Pictures in one go.** The coherence pass over all pictures is planned for after the open branches; portions 1 and 2 belong before it.

## 6. Not checked
- No picture for this list was drawn except the example sheet at the end of the [storyboards](storyboard/index.html).
- How much memory and loading time 400 to 500 pictures of 32x32 need was not measured.
- The count of blocks that take shapes (113 after step 3, 165 after step 4) assumes that ice, crystals, ores, furniture and machines do not.
- The history needs portions 2 and 3 only for how things look; it runs without them.

## Sources
1. [Item list for 1.2.5](https://nodecraft.com/tools/minecraft/item-ids?version=1.2.5), read 2026-12-24. Mixed with later versions, see section 1.
2. The block and item lists of version 26.1.2 in our local source folder, names counted only. That folder is not part of the repository.
3. Our own: `Block`, `Items`, `Placing`, `Shapes`, `dungeon/Theme` on main; the branches peg-drum, falling-star, clouds, raft, herds; `research/BRIEF.md`, `research/art/blocks.tsv`, LOOT_AND_DUNGEONS, FARMING_AND_COOKING.
