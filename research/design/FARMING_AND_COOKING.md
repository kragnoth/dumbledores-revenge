# Farming and cooking

Design to type in. Written 2026-12-24 against `agent/farming` (uncommitted state), `agent/job-D` and `agent/herds`.
**[C]** read or measured in our code. **[R]** read in a source at the end. **[G]** general knowledge. Everything else is our own design and a first guess, not yet played.

## 1. In short

A pan sizzles on the furnace, a pot bubbles, beans climb a frame you can walk under, and the harvest stands on the table and gets smaller as people eat. All of it can also run on belts.

| # | Build | Size | New ids | Needs |
|---|---|---|---|---|
| 1 | Pan and pot on a lit furnace | M | 1 COOKWARE | furnace (job-D) |
| 2 | One block for all further field crops | S | 1 CROP | agent/farming |
| 3 | Trellis | M | 1 TRELLIS | 2 |
| 4 | Dishes that stand on the table | S | 1 DISH | 1 |
| 5 | Soil that remembers good care | S | 0 | 2 |
| 6 | Flour, dough, juice | S | 0 | crusher, press |
| 7 | Kitchen on belts, picking by funnel | M | 0 | 1, 3 |
| 8 | Maize with beans, scarecrow, drying rack, sandwich board | S each | 0 | 1, 2 |
| 9 | Flat fruit trees and arbours; sweep arm | M | 0; 1 | 3; shafts |

**First version worth showing:** the pan with tomatoes, dough and maize, plus tomatoes on a trellis.

**Ids.** 82 now + 4 farming + 10 job-D = 96 of 127 [C]. Less 12 for dungeons leaves 19. This plan takes 4, or 5 with the sweep arm.

## 2. What we learned

**Farmer's Delight, as it plays.** Food is made *in the world*: a pot over heat, a pan in the hand or on a stove, a board to cut on. Compost turns into better soil, tomato vines climb ropes, baskets catch drops, and big meals are placed and shared. [R1]
- *Loved:* clear steps, each ingredient has a purpose, it looks good, it is not bloated. [R2]
- *Disliked:* belts and hoppers struggle, because the same ingredient cannot be relied on to land in the right slot [R2, R3]; reward does not always match effort [R4].
- One long critique of an *older* food mod: too many steps in a crafting grid, dozens of near-equal dishes that only fill a bar. [R5]
- These are a few reviews and pages, not a survey.

**What we take from that:** cook in the world; few dishes with clear differences; sort by *type* of food, so belts just work; more effort always gives more.

**Real plants worth using**
| Real | In the game |
|---|---|
| Beans twine up cords; vines need support from planting day [R6] | Trellis first, then plant |
| Hops wind clockwise, grow 15-20 feet, come back every year [R7] | The tallest climber; picture winds clockwise; never replant |
| Grapes: trained along wires or over an arch, about three years to the first small crop [R8] | Slowest climber, the only one that likes to go overhead, then bears for ever |
| Flat fruit trees: fruit at eye level, little space, much pruning [R9] | Keep the eye level and the space, drop the pruning |
| Maize holds beans, beans feed the soil, squash shades it [R10] | One small bonus each |
| Barley is generally hardier than wheat [R11] | Already in our `Farming.pace` [C] |

## 3. Rules for everything here
1. Nothing rots, withers or gets trampled. Time stands still where no player is near, as fields do now [C].
2. Soil never gets worse than plain wet farmland. Care adds, neglect takes nothing.
3. A ripe plant waits for ever. Picking never kills it.
4. Hand and machine use the same recipes.
5. At most 6 pot dishes, 6 pan foods and 4 table dishes in the first year.

## 4. How the ids are saved
The four new blocks keep a **note** in the 16-bit number beside the cell, as crops do now. Add `Block.noted()` for CROP, TRELLIS, COOKWARE, DISH and both farmlands, and use it where the code now asks `crop()`: in `World.shape` (answer 0) and `World.stage`, `Mesher` (move the number out of `shape[]`), `sendBlock` and saving.

| Block | Bits |
|---|---|
| CROP | 0-1 steps left (0 ripe); 2-6 kind; 7 upper half; 8 beans climb it; 9-10 steps left for those beans |
| TRELLIS | 0-1 steps left; 2-6 kind (0 bare); 7 runs along z; 8 lies flat overhead |
| COOKWARE | 0-3 kind; 4-5 which way; 6 working. Contents in a server table, like furnaces |
| DISH | 0-4 kind; 5-7 servings left minus 1; 8-9 which way |
| FARMLAND, WET_FARMLAND | 0-1 care, 0 to 3 |

Kinds start at 1, so a note is never 0 and a lost note shows up at once. Care must be carried over when soil turns wet or dry: today `set` writes a fresh block there [C].

## 5. Field crops and climbers

**Player.** Produce is its own seed: plant a tomato, get tomatoes. No extra seed items beyond wheat and barley. Empty hand on a ripe climber picks it; hoe on a ripe field crop picks and replants, as now.

Seconds per step on wet soil, in the right land. Three steps to the first crop, as now.

| Plant | Where | Step | First crop | Falls back to | Again after | Gives | Grows wild in |
|---|---|---|---|---|---|---|---|
| *Wheat (exists)* | field | 140 | 7 min | 3 left | 7 min | 2 | plains, forest |
| Cabbage | field | 160 | 8 | 3 | 8 | 2 | snowy, plains |
| Maize, 2 high | field | 180 | 9 | 3 | 9 | 3 | jungle edge |
| Pumpkin | field | 220 | 11 | 3 | 11 | 1 | swamp |
| Ember pepper | field | 240 | 12 | 3 | 12 | 2 | near volcanoes |
| Snowberry | field | 200 | 10 | 1 | 3.3 | 1 | snowy, redwood |
| Beans | trellis | 150 | 7.5 | 2 | 5 | 2 | forest |
| Tomato | trellis | 170 | 8.5 | 2 | 5.7 | 2 | jungle |
| Hops | trellis | 200 | 10 | 2 | 6.7 | 2 | redwood |
| Grapes | trellis | 300 | 15 | 2 | 10 | 3 | forest hills |
| Apple, trained flat | trellis | 400 | 20 | 2 | 13.3 | 3 | from any apple |

- Wrong land: step x1.5. Dry soil: x2. Never "cannot grow".
- Wild plants stand in patches of 3 to 8, found like wild wheat now.
- **Build order:** beans, tomato, cabbage, pumpkin; then maize and grapes; the rest with the lands they belong to.
- **Smallest version:** CROP with cabbage alone. If that saves, loads and draws, the others are table rows.

**Pictures** (32x32, light from top left, dark olive greens, no pure black, 4 stages each)
- *Cabbage:* two pale leaves; a rosette; a loose head; a tight blue-green ball with light ribs.
- *Maize:* blade; knee-high fan; tall stalk; stalk with two yellow cobs and a rust-brown tassel. Upper half is its own picture.
- *Pumpkin:* two round leaves; a creeping vine; a green ball; a fat orange one with 5 ribs, half as wide as the cell.
- *Ember pepper:* dark, narrow leaves; ripe pods red with an orange tip that seem to glow (drawn, no light).
- *Snowberry:* low grey-green bush; ripe with 7 to 9 white-blue berries.

**Sounds:** a leafy rustle for picking, a hollow knock for pumpkin, a dry snap for maize. Three variants each.

## 6. Trellis

**Player.** A light wooden frame, one block wide and up to 3 high. Put it on farmland, plant at the foot. The plant climbs cell by cell. Two rows with frames overhead make a green tunnel with grapes hanging at eye height.

**Smallest version:** upright only, beans only.

| | |
|---|---|
| Craft | 7 sticks (`/ /`, `///`, `/ /`) give 4 |
| Place | runs across your view; click its top to go up, at most 3 high; click the upper cell's side with a trellis to lay one overhead, at most 3 out |
| Climb | a cell with 1 or 0 steps left starts the bare one above it, or else beside it overhead, at 3 steps left |
| Water and care | asked at the foot only: down at most 3, along at most 3 |
| Foot cut | the rest stays green but stops bearing; replant at the foot and it goes on. Decoration survives |
| Walking | a body passes through at first. Solid like a thin fence later; animals treat it as closed from the start |
| Wall behind | brick, stone or marble directly behind an apple: step x0.75. Real walls keep the warmth of the sun [G] |

**Faces.** A crop costs 4 quads (two crossed cards, both sides) [C, measured]. A row of 16 fence blocks costs 356, so 22 a cell [C, measured]: **do not build the trellis from fence shapes.** Draw the lattice as one flat card with holes (2 quads) and the plant as one card on each side, 2/16 away, seen from outside only (2 quads): 4 a cell. A real post (4 quads) stands at every fourth cell and at the ends.

| 30x30 field | Quads |
|---|---|
| Soil, top faces | 900 |
| All wheat | + 3,600 = 4,500 |
| Every third row a trellis 2 high (10 rows, 600 cells), the rest wheat (600 cells) | 900 + 2,400 + 2,400 + about 700 for posts = 6,400 |

That field covers about 3.5 chunks, so 1,800 quads a chunk; an average forest chunk has 2,955 in all (`HOW_PLAYERS_SEE.md`). Beyond 43 blocks at 240 lines, or 80 at 448, draw one card per crop and drop the posts: about half.
**Redraws:** each growth step rebuilds a chunk mesh. 900 cells with a step every 140 s are over 6 changes a second. Collect them: let a chunk's crops change on **one tick every 10 seconds**, so it is redrawn 6 times a minute at most.

**Pictures.** Bare: two uprights and three slats, warm grey-brown, cord crossings. Beans: heart-shaped leaves, long pods. Tomato: ragged leaves, fruit from green over orange to red. Hops: winding clockwise, pale green cones. Grapes: large notched leaves, deep blue bunches that hang below the card when overhead. Apple: one trunk, three level arms, red fruit.
**Sounds:** creak when placed, soft pop when picked.

**Could go wrong:** forgetting which way it faces when it stands alone (show the ghost); long green tunnels at 3 high everywhere (that is a success).

## 7. Pan and pot

No separate stove: **the furnace is the stove.** Pan or pot stands on top. `Furnace.works()` burns only when there is something to smelt [C]; it must also say yes when cookware above has work. Coal burns 48 s [C], so one coal cooks two pots.

### Pan
**Player.** Put 1 to 4 pieces in. They lie there, brown slowly, hiss and jump. A tap between 4 and 6 seconds flips them: golden, and better. Miss it and they are simply done. Nothing burns.
**Craft:** 3 iron plates + 1 stick (`PPP`, ` / `). **Time:** 8 s for whatever is in it.

| In | Out |
|---|---|
| Dough | Flatbread |
| Tomato, cabbage, pumpkin or beans | Fried greens |
| Maize | Popcorn, 3 pieces, **jumping out of the pan** as drops |
| Egg, when chickens lay | Fried egg |
| Apple | Baked apple |
| Snowberry | Berry syrup |

### Pot
**Player.** Drop in 2 to 4 things. The colour of the water changes with each. Two seconds after the last one it starts; 20 s later the lid rattles. Empty hand takes a bowlful, as many as things went in.
**Craft:** 5 iron plates (`P P`, `PPP`). **Water:** none needed; a well-meant extra step that nobody would miss.

Types: **grain** wheat, barley, maize, flour. **Veg** cabbage, tomato, pumpkin. **Hearty** beans, egg, cooked meat. **Fruit** apple, grapes, snowberry. **Spice** ember pepper, hops.

First rule that fits, from the top:

| | Rule | Dish |
|---|---|---|
| 1 | only fruit | Jam |
| 2 | spice, and at least 2 of grain, veg or hearty | Ember stew |
| 3 | hearty and veg | Hearty stew |
| 4 | at least half grain | Porridge |
| 5 | at least half veg or hearty | Soup |
| 6 | anything else | Odd broth |

Checked by script: of the 70 ways to put in four things by type, 18 end as odd broth, nearly all with fruit beside other food or with too much spice. Odd broth is safe, purple, and gives hiccups: a small hop every few seconds for half a minute.
Before it starts, pointing at the pot shows the dish's name. That replaces a recipe page.

**By machine.** Funnel into the pot, funnel out. A funnel puts in **at most 2 of the same thing** and the pot waits for 4. So two mixed belts always give a mixed dish, and one belt with one thing stops instead of making nonsense. Funnels already have a filter [C]. `Funnels.faces` needs COOKWARE in its list. A pan fed by funnel never gets the golden bonus: hands stay worth something.

**Pictures.** Pan: black iron, worn bright rim, long handle over the furnace edge. Pot: round belly, two ears, copper-brown, lid tilted when done. Contents: one 32x32 picture of the surface, tinted. Steam: 3 puffs, at most 6 cookware in view.
**Sounds:** hiss on contact, soft frying loop, bubbling loop, lid rattle, a clear "ting" when done. Loops fade out after 12 blocks.
**Faces:** pan about 14, pot about 26.
**Touches:** furnace tick, funnels, a contents message like `ToClient.Furnace`.
**Could go wrong:** the furnace screen and the pot both want the right button. Rule: top face means cookware, front means furnace.

## 8. Dishes on the table

**Player.** Set down a pie. Each click eats a slice and the slice is gone. Friends eat from the same one.

| Dish | Made from | Servings |
|---|---|---|
| Apple pie | craft 2 dough + 3 apples, then furnace | 6 |
| Pumpkin pie | craft 2 dough + 1 pumpkin, then furnace | 6 |
| Stew kettle | craft 4 hearty stew + 1 pot (pot comes back when empty) | 8 |
| Harvest board | craft 1 flatbread + 1 jam + 1 grapes + 1 fried greens | 8 |

An unfinished dish can be picked up by nobody; it waits. **Smallest version:** apple pie. The raw pies are items; DISH holds only finished ones.
**Pictures:** pie with lattice crust, thick rim, steam holes; a cut shows the filling. Draw as 6 wedges cut from one box shape: about 20 quads. **Sound:** crust crunch, spoon on iron.
**Later:** the Big Bake from `IDEAS.md` is a DISH with more cells.

## 9. Soil that remembers

**Player.** Soil you treat well turns darker and richer, with small light crumbs. Pointing at it says "good soil 2 of 3".

- **Compost bin** (a COOKWARE kind; craft 6 planks in a U). Any 8 plant things, leaves and seeds too, become 1 compost after 60 s; the bin steams. Funnels work.
- Compost on farmland: care +1, up to 3.
- Picking **beans** gives their soil +1. Picking anything else takes 1 away, down to 0.
- Each point of care: steps 15 % shorter, and 25 % chance of one more piece when picked.

So wheat, then beans, then wheat is a little better than wheat for ever, and a player who ignores all this loses nothing. That is the real reason for rotation [R12] without the punishment. A field left bare for a year (fallow) is turned down: waiting is no game.
**Pictures:** farmland plus an overlay with 3 strengths; compost heap brown with green bits.
**Could go wrong:** it feels like duty. Test: ten minutes of farming without compost must feel complete.

## 10. Flour, dough, juice

| Machine | In | Out |
|---|---|---|
| Crushing wheels | wheat or barley | flour, 1 and half the time 2 (`new Result(FLOUR, 2, .5)`) |
| Crushing wheels | maize | flour, 2 |
| By hand | 2 flour | 1 dough |
| Furnace | dough | bread |
| Press | grapes or apple | juice |

Three wheat make 1 bread by hand (stays) and about 2.2 through the mill. That is the reason to build one, not a gate.
**Smallest version:** flour and dough only. **Sound:** stone rumble under the crusher's own noise when grain goes through.
Malting is real and long: soak, sprout for days, dry [R13]. In the game: barley on the drying rack gives malt, malt and hops in a pot give a hop brew. Only if ageing barrels are built.

## 11. Machines in the field

- **Funnel picks from a trellis.** An emptying funnel against a trellis cell takes ripe produce and drops it on the belt. No new id. One funnel serves its cell and the two above it.
- **Sweep arm** (1 id, optional). A post in the field, turned by a shaft, with an arm 4 long. It picks ripe field crops in its circle, replants, and pushes the harvest outwards. It leaves a round pattern in a square field, and people will ask who made the crop circle. One turn a minute at speed 32; picks at most 4 cells a second.
- **Water.** Running water already wets soil within 5 blocks, level or one lower [C]. So channels and stepped terraces work today: show that in the village scene, build nothing.

## 12. Small things
- **Maize and beans:** plant beans at growing maize, they climb it (bits 8-10). A pumpkin beside keeps dry soil counted as wet. Three small gains, no message; people find it.
- **Scarecrow** (COOKWARE kind, 2 high; pumpkin, wheat, 3 sticks). Wears any hat. Now and then, when nobody looks, it faces the last player who picked something. Chickens stay 8 blocks away. No crows, no duty.
- **Drying rack** (2 sticks, 3 wheat). Up to 4 things hang from a beam: grapes become raisins in 3 minutes, the rest just looks good.
- **Sandwich board** (3 planks). Bread, then anything edible, up to 6 layers, bread on top. The tower leans a little more with each. Eaten on the spot; effects of the layers add up to the best meal. The joke is the point.

## 13. What food does

**Now, without health.** One meal effect at a time. A better or equal one replaces it; a weaker one is refused with "still full of stew", so nothing is wasted.

**Later:** 20 health [C, creature plan]. Food heals at once and the rest over 20 s. **No hunger bar.**

| Food | Effect now | Minutes | Heals later |
|---|---|---|---|
| Raw produce, bread | none, a happy crunch | - | 2 |
| Fried greens, baked apple, flatbread | run 4 % faster | 2 | 4 |
| The same, golden | run 6 % faster | 3 | 5 |
| Popcorn | none; loud | - | 1 |
| Soup, porridge | run 8 % faster | 5 | 6 |
| Jam | jump 10 % higher | 5 | 4 |
| Hearty stew | dig 10 % faster | 8 | 10 |
| Ember stew | run 8 %, dig 10 %; breath steams | 8 | 10 |
| Slice of pie | run 10 % | 6 | 8 |
| Harvest board | run 10 %, dig 10 % | 12 | 12 |

Jump: 1.25 blocks today [C], so 1.37: still no block and a half. Digging goes by whole swings [C]: shorten the time of a swing, not their number.

## 14. Turned down
| Idea | Why |
|---|---|
| Trampling, weeds, pests, rot, seasons that kill | chores or punishment for being away |
| Watering can | water nearby does it |
| Knife as a tool, cutting as a step | one more click for each meal; the pan is the hand work |
| Buckets of water and bowls for the pot | clutter |
| Yearly pruning, bare fallow, threshing by hand | true, and dull |
| Peas and cucumbers | same play as beans and tomatoes |
| Rice in standing water | needs crop and water in one cell; wait for the WET bit in `SHAPES_AND_TREES.md` |
| Rope as a climbing aid | the trellis does it and is ours |

## 15. Order of work and tests
1. `noted()` and CROP with cabbage. *Each kind and stage survives saving, sending and a mesh. An unknown kind is refused.*
2. Furnace burns for cookware; pan; three foods. *No smelting and no pan: no fuel used. Flip at 5 s gives golden, at 3 s or 7 s not.*
3. TRELLIS with beans and tomato. *Climbs to 3, not 4. Cutting the foot stops growth and removes nothing. 16 cells are at most 90 quads.*
4. Pot with the rules above. *All 120 mixes of 2 to 4 types give the dish in the table. One belt with only wheat stops at 2.*
5. DISH with apple pie. *Six clicks, then air. Two players at the last slice: one gets it.*
6. Flour and dough; compost and care. *Care survives wet and dry. Care 0 grows exactly as today.*
7. Funnels at pot and trellis; then section 12 in any order.
8. Field test: 30x30 as in section 6, redraws counted, frame time beside a forest.

**New items:** tomato, beans, cabbage, pumpkin, maize, grapes, hops, ember pepper, snowberry; flour, dough, juice, compost; flatbread, fried greens, popcorn, baked apple, berry syrup, fried egg; soup, porridge, jam, hearty stew, ember stew, odd broth; raw apple pie, raw pumpkin pie, raisins. Golden is an extra number for each pan food, or left out at first.

**Before merging:** WHEAT_CROP follows GRAVEL directly on the raft, animals and herds branches, FARMLAND does on agent/farming, FURNACE on job-D [C]. Agree on one order, or saved fields turn into something else. BREAD is an item on two branches.

**Not checked:** nothing here was run in the game. Times, yields and effects are guesses to tune; quads for pan, pot, pie and trellis are counted on paper. Farmer's Delight was not played, only read about, and little criticism of it was found.

## Sources
R1 [Guide to Farmer's Delight](https://www.minecraft-guides.com/wiki/farmers-delight/). R2 [Player reviews](https://moddex.gg/mod/farmers-delight). R3 [An add-on about automation](https://modrinth.com/project/autochefs-delight). R4 [An issue on effort and reward](https://github.com/libcraft-games/LibPack/issues/154). R5 [Critique of an older food mod](https://hackmd.io/@an0n/mcg_extras_pams). R6 [Minnesota Extension, trellises](https://extension.umn.edu/planting-and-growing-guides/trellises-and-cages). R7 [Oregon State, hops](https://extension.oregonstate.edu/catalog/pub/em-9115-growing-hops-home-garden). R8 [Missouri, home grapes](https://extension.missouri.edu/publications/g6090). R9 [Oregon State, espalier](https://extension.oregonstate.edu/node/80836). R10 [US National Agricultural Library, three sisters](https://www.nal.usda.gov/collections/stories/three-sisters).
Search summary only, page not opened: R11 [barley's hardiness](https://www.frontiersin.org/articles/10.3389/fpls.2024.1417021/full), R12 [Norfolk rotation](https://en.wikipedia.org/wiki/Norfolk_four-course_system), R13 [malting](https://en.wikipedia.org/wiki/Malting). R1 to R10 were read through a machine summary of the page.
