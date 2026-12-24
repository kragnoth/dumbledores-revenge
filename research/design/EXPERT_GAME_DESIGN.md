# Game design: what the game needs next

Written 2026-12-24 against the play tree (`55a95a8` plus its uncommitted recipe fixes).

**Marks.** **[R]** page or paper opened and read, mostly through a machine summary. **[S]** only a search extract was read, not the page. **[M]** measured for this report by running our own `core` classes, or seen in still pictures of the real client. **[C]** read in our code or our notes. Everything without a mark is my opinion. Numbers marked * are first guesses to tune.

## The verdict
We have good parts and no game yet. Digging, shapes, falling trees, weather and gears are strong toys. What is missing is a **reason**: to walk somewhere, to make a second press, to open a chest. The parts that would give reasons (15 ruins, 7 dungeon themes, graded loot, ten creatures) are written and tested, and **not one of them is used by the server or the client** [C]. The next month should connect what exists, not invent more.

Four facts that carry this report:
1. **The first view is empty.** In 52 of 60 worlds no landmark lies within the 160 blocks we draw. In 4 of 60 one is in the first view [M]. The tall ones stand south; a new player is turned north [C].
2. **The factory has no customer.** One of every machine costs about 28 iron ore. An average chunk near the start holds 31 [M]. After one chunk there is nothing to produce for.
3. **There is nothing to find.** No chest, ruin or dungeon is in the generated land [C].
4. **Nothing can go wrong and nothing gets better.** No health, no use for food or armour, no tool wear [C]. Iron and diamond ore come out by bare hand in 4.8 s [M].

---

# 1. Ten principles, and what they mean for us

**1. Start from the feeling, not from the feature.** Rules make behaviour, behaviour makes feeling; the player meets them in the opposite order. The authors list eight kinds of fun, among them discovery, expression, fellowship and challenge. [R1]
*For us:* pick three, in this order: **discovery, expression (building), fellowship**. Challenge comes fourth. A feature that serves none of the first three waits. Our 14 ideas and 877 planned blocks and items were never sorted this way.

**2. A game is a loop: idea, action, answer, better idea.** Cook advises taking away everything that can be used up and looking whether the loop still holds. [R2]
*For us:* it holds for building. It breaks for machines (no next need) and for exploring (no answer when you arrive).

**3. Pull players with things they can see.** In early tests of a famous open world about 80 % followed the main route and the others got lost or found little. The fix was many visible places of different pull, and hills that hide and then reveal the next one. [R3]
*For us:* we need three sizes: a tall far shape (geyser), a middle one (tower, mill roof), a small one (cairn, hatch). Today only the first exists, and fog hides it.

**4. Get to the real game fast.** The makers of a factory game found their tutorial took 30 to 45 minutes to reach automation, and that hand work at the start gave a false picture. Tight guidance taught players to solve the tutorial, not the game. [R4] But dropping all explanation failed too: a missed basic step was "very frustrating", and five minutes with a friend beat two hours of trying. [R5]
*For us:* the first turning machine belongs in the first 20 minutes*, and it should be one that already stands there with one part missing.

**5. Teach by doing, in few words, and only to those who are stuck.** One action with a visible result; about eight words at a time; text that does not stop play; tips only for players who need them. [R6]
*For us:* our teaching is a README table of about 40 controls. The game itself says almost nothing.

**6. Do not turn curiosity into a task list.** The makers of a survival game nearly spoiled it by adding quests: players looked only at the list, and removing even objectives without rewards mattered. [S1]
*For us:* the travel book must record what you saw, never tell you what to do. No percentage, no "3 of 10 cows". The Big Bake list is risky for this reason.

**7. People stay for freedom, skill and company.** Feeling free, feeling able and feeling connected each predicted enjoyment and the wish to play again, over four studies. [S2]
*For us:* freedom is strong. "Able" is weak, because nothing shows that you got better. "Connected" does not exist: two people cannot play together yet [C].

**8. Safety is worth more when there is weather outside.** Cosiness needs safety, enough of everything and softness. Danger outside makes the inside warmer; danger that breaks in destroys it. [R7] A successful Viking game decided that nobody can starve; food only makes you better. [S3]
*For us:* this backs the wish for no hunger bar. Keep rain, dark and ruins outside. **Nothing may ever damage or enter a build.** Food gives, never takes.

**9. Fewer finds, each worth stopping for.** After trouble with its loot, a large action game changed to "dropping fewer but better" items, because playing had to be the best way to get gear. Its former director said the trading house "really hurt the game". [S4]
*For us:* our plan gives 9 to 15 graded pieces in one dungeon run [C]. That is a sorting job. Give 3 to 5. And because we have few fights, a find must change *how you build or travel*, not add 6 % damage.

**10. Remove rules that teach nothing.** The factory game took out mining tools as "just bloat" and a machine limit that only had to be explained. [R8] Simple rules that act on each other give more than many separate ones. [R9]
*For us:* prefer one more use for water, sand, fire and rotation to one more station. Spring pads throwing sand and lit TNT are the best example we have.

**Also used.** *Player types:* achievers, explorers, socialisers, and those who act on others; easy building and a large world favour the world side, and too many attackers drive the rest away. [R10] So: no player fights by default. The author warns against using the types outside his kind of game [S5]. *Flow:* let players choose their own difficulty inside the play, not in a menu. [R11] For us that means depth: floor 1 is easy, floor 3 is not, and you decide when to turn back. *Feedback:* none and extreme amounts both did worse than a middle amount [C, `HOW_PLAYERS_SEE.md` 27a].

---

# 2. Our loop today

**What it should be:** see it, reach it, bring it home, build with it, show it (`IDEAS.md`). **What it is:** dig, craft, build, and then you need your own idea.

| When | What happens | What the player asks | Where it breaks |
|---|---|---|---|
| **Minute 1** | A flowery meadow, facing north. The bar shows nine things: grass, stone, planks, TNT, all with a 0 [M]. A line of text about modes. | "Do I have these? Where do I go?" | The bar lies: 36 slots of things you do not own. No shape on the horizon. In one of five starts the outline of a grass tuft was the largest thing on screen [M]. |
| **Minute 10** | Wood, planks, sticks, tools, torch; coal and iron lie close to the surface [C]. Feels good: strokes, cracks, falling trees. | "Now what?" | A crafted pickaxe goes to the bag, **not to the bar** [C]. The list shows all 143 things from the start, 45 to a page. Bare hands are good enough, so the first pickaxe is no event. |
| **Hour 1** | Furnace, bronze, a press, perhaps a belt. A field. Rain. | "What do I need more iron for?" | Nothing. One chunk pays for every machine. A water wheel gives speed 8 and a press cycle of 6.2 s; a motor (about 6 iron) gives 128 and 0.75 s, for ever, without fuel [M, C]. The wheel is the prettier machine and the wrong choice. One source drives any number of machines. |
| **Hour 10** | The house is good. The geyser, altars and shrines have been seen. | "Is there anything inside?" | No. Landmarks are scenery. A star every 40 to 60 minutes gives iron, of which there is plenty. Food, armour, swords and crystals still do nothing. The only one left playing is the pure builder, and alone. |

**Other cracks**
- **Travel costs nothing in survival.** `/tp`, `/visit`, F3 and F4 work in every mode, and so do `/star`, `/time set` and `/weather` [C]. The raft, pads and roads compete with a key that puts you there at once. Only `/give`, flying and free building are refused.
- **Dead ends:** twelve things. Bread, apple, cooked meat and four pieces of iron armour have no use at all; five vegetables and fruits are good only for planting again [M, C]. Cooked meat cannot even be got. New players will try to eat the bread.
- **Four ways to place, nine shapes, a chisel, exact building:** excellent for hour 5. Nobody should meet them in minute 5.
- **The place where work is lost is between branches:** raft, herds, clouds and the peg drum are finished or nearly so and wait outside main [C].

---

# 3. Twenty improvements, ranked

S = up to a day of one agent, M = a few days, L = a week or more. Ranked by effect for the effort.

| # | What | Effect | Effort | Touches |
|---|---|---|---|---|
| **1** | **Begin facing the geyser, and draw tall places beyond the fog** | a goal in second one | S, then M | `GameServer.spawn`, `Terrain`, `ToClient`, `Renderer` |
| **2** | **An honest first five minutes:** empty bar, new things go to the hand, "you can make this now" | removes the largest confusion | S | `Main.loadHotbars`, `Screen`, `Storage` |
| **3** | **Ruins in the land, first the mill with the missing shaft** | something at the end of a walk; teaches machines without text | M | `Terrain.generate`, `RuinSet`, `chestAt` |
| **4** | **One dungeon that can be played,** under the oil seep, no fights | the first real adventure, and loot at last | L | `Dungeons`, `GameServer`, `GearBook` |
| **5** | **Give machines a customer and a limit** | a reason for the second machine | M | `Items`, `Gears.solve`, `Hover` |
| 6 | **Commands by mode.** `/tp`, `/visit`, F3, F4, `/star`, `/time set`, `/weather` only in creative and spectator, or for the owner of a server. `/home` stays, but not inside a sealed dungeon | distance means something again | S | `GameServer.say`, `Visit` |
| 7 | **Merge raft, herds, clouds, drum** before any new content; one at a time, 20 minutes of play after each | four finished toys for the price of merging | M | branches |
| 8 | **Food does something small.** Bread: run 4 % faster for 2 minutes. One effect at a time, never a penalty (`FARMING_AND_COOKING`, section 13) | closes eight dead ends | S | `Use`, `Player`, a server timer |
| 9 | **Two people in one world.** Network `Link`, other players drawn as boxes with a name. Before health, before creatures | everything is funnier with a second person; it also finds wrong assumptions early | L | `Link`, `ClientWorld`, `Models` |
| 10 | **Travel book, small.** Page per *kind* of place: seen, then visited. Unknown pages stay blank, without a count | remembers discovery without giving orders | M | new `ToClient` message, `Screen` |
| 11 | **Health and a gentle defeat,** only once dungeons are played. 20 health, heals by itself. Defeated: wake at the bed with everything **except finds not yet appraised**; those wait in a sack where you fell, for ever, and only you can open it | risk only for ill-gotten gains, never for builders | M | `Player`, `GameServer`, `gear.bin` |
| 12 | **Three creatures, not ten:** Rattlepot (runs away with loot), Wick (light), Cogback (warns by ticking). Only in dungeons | each is a small puzzle, not a sack of health | L | `core/creature`, server |
| 13 | **Tools that differ in kind.** The hammer breaks 3x3 stone in three times the time, with all nine outlined; Shift gives one block. It has no digging purpose today | makes quarrying a choice | M | `Digging`, `Mining`, `Toil` |
| 14 | **The right tool gives more, the hand still gives something.** Copper, tin, coal and diamond: 2 lumps with stone or better, 1 by hand. Not iron ore, which drops as a block and could be laid and dug again for profit | the first pickaxe becomes an event, nobody is locked out | S | `Items.dugUp`, `GameServer.dig` |
| 15 | **One job for each crystal:** air lifts loose items, fire lights and smelts what lies on it, water keeps soil wet, earth holds sand up | four finds become building parts; rules act on each other | M | `tickDrops`, `Farming`, `World.carries` |
| 16 | **A bed worth sleeping in.** All players in bed: it is dawn. Nobody is ever forced to | an evening ritual, and a use for night | S | `Sky`, `Use` |
| 17 | **A record of who placed what,** and `/undo NAME MINUTES` for the server owner | the only real protection of builders online; also needed by creatures, stars and the rig | M | chunk save, `GameServer.set` |
| 18 | **Marks for the first time.** First plate, first bronze, first seal broken: one short sound and the picture large for a second. Once in a world, never again | shows "I got better" | S | `Cues`, `Screen` |
| 19 | **Maker and year on good finds, and "Taken by you"** (step 1 of `WORLD_HISTORY`) | gives loot its own voice, cheaply | S after 4 | `Gear.Piece`, `GearText` |
| 20 | **An order board, later.** Someone long gone still wants 200 roof tiles and a pie. Any player may deliver; the thanks is a thing to put on a shelf. One order at a time, can be ignored | a shared goal for hour 20 | L | after 5, 8 and 9 |

## The five best, ready to build

### 1. Begin facing the geyser
**What the player sees.** Open your eyes: meadow, river, and far behind it a thin black column standing in the haze. Nobody says anything.

**Why it will work.** The start is always about 290 blocks north of the geyser at (77, 285), top at height 80 [C]. The bare ground leaves the line of sight open from a spot within 48 blocks of the origin in **60 of 60 worlds**, in 52 of them from the origin itself [M; trees not counted]. In a straight line that is about a minute of walking; the last 40 to 60 blocks are sea, so it also gives the raft its first job. We hide the best thing we have with fog and a wrong angle.

**Step A, an hour or two.**
- `GameServer.spawn()` returns yaw 0, which is north. Look towards the geyser: `yaw = toDegrees(atan2(dx, -dz))`, roughly 165.
- Choose the spot better: among the points it already tries within 48 blocks of the origin, take the first from which the line to (77, 72, 285) is open against `terrain.height + 1`. Trees in the first 40 blocks count as closed. If none fits, use today's rule.

**Step B, a few days: shapes beyond the fog.**
- New message `ToClient.Far(kind, x, z, ground, height)`, sent when a player comes within 500 blocks of a tall landmark: geyser, pagoda, giant tree island, volcano, floating slime island. At most 8 at a time.
- The client draws each as one dark flat shape made of 5 to 20 boxes with the real proportions, turned as the real one is. The far plane ends at 1.8 times the view distance [C], 288 blocks, so draw it *nearer and smaller*: at 0.95 of the view distance, scaled by the same factor. The angle on the screen stays right.
- Colour: 80 %* horizon colour, 20 % dark, no texture. Rain and night cover it like the hills.
- Fade it out over 24 blocks as the real chunks arrive. Never both at full strength.

**Tests.** 60 seeds: the first view holds the geyser within 10 degrees of the middle. The same place on the screen, within 2 %, for shape and real thing at the change. Under 200 faces in all. Then the real one: **six of eight new players walk towards it without being told**.

### 2. An honest first five minutes
**What is wrong.** `Main.loadHotbars` fills 36 slots with machines, lava and an iron pickaxe, also for a survival player with an empty bag [C]. They stand there dark with a 0. What you pick up or craft goes to the bag only; getting it into the hand needs E and a Shift+click. The bar is one file for all worlds.

**Build it.**
- **Empty bars** for a new survival player. The full set stays for creative. Keep two sets, by mode, and save them with the player in the world (`Storage.savePlayer`), not in `config/hotbars.txt`.
- **Into the hand by itself.** When a *kind* of thing comes into the bag for the first time, from the ground or from crafting, and no slot shows it, it goes to the first empty slot of the first bar. A new tool goes to the slot of the same tool of a lower make. If there is no empty slot, nothing happens. Never move or replace what a player has put there, and switch it off (one setting) for builders who dislike it.
- **A slot that runs out keeps its picture, dimmed.** Builders want that. Only slots never filled are empty.
- **"You can make this now."** When a recipe can be paid for the first time in this world, its result shows for 4 seconds at the edge of the screen with E beside it, at most one every 20 seconds*. Only for: planks, sticks, wooden pickaxe, furnace, torch, chest, press. Nothing more after that.
- **The list opens on CAN MAKE** in survival, until the player changes it. All 143 things stay one click away.
- **Help for the stuck only.** 90 seconds* without a broken block: "Hold the left button on a tree." Bag has five kinds and E was never pressed: "E opens your bag." Once each. At most eight words.

**Tests.** A fresh survival player has 36 empty slots. Log, planks, sticks, pickaxe: all four are in the bar in this order. A bar the player has filled is never changed. No tip appears for someone who does these things unaided.

### 3. The mill, then ruins everywhere
**What the player sees.** About 200 blocks from the start a red roof with one end gone. A water wheel turns; inside, nothing moves. A length of shaft is missing and lies in the chest. Put it in: the wheels groan and start. Throw ore in and more comes out than a furnace gives.

This is the best idea in the design folder, and it is the tutorial. The layouts are finished in `FARM_VILLAGE.md`, the mill was run in `Gears`, and ground that fits was found in all ten seeds tested [C]. It does not need flour: **ore in the crusher is reward enough today** (one ore gives 1.75 crushed iron on average, a furnace one ingot [C]). Put 6 iron ore in the chest beside the shaft so that the first try works on the spot.

**Build it in three steps.**
1. **`RuinPlacer` in core.** One question, `ruinsIn(chunk)`, answered from seed and position alone. Grid of 96* blocks, one try in each cell, kept if `RuinSet.in(biome)` has a fitting layout, the slope rule holds, it is 40 away from landmarks and dry. Aim: **one small ruin every 200 to 250 blocks of walking***. Runs after caves and ores, before trees; no tree within 3 blocks. A loose stone is dropped when nothing is below it.
2. **Chests with contents.** `chestAt(key)` as the loot plan says: a generated chest is filled once, from the seed, the first time anything asks. Digging, funnels, blasts and opening must all use it. Until graded gear exists, `gear=` gives nothing.
3. **The mill near the start,** 150 to 250 blocks away and **not** in the direction of the geyser, so that two goals pull in two directions. New machines of the world must be told to `Gears` when their chunk is first made.

**Rules.** This changes the land, so do it together with the dungeon door (4) and raise `Terrain.VERSION` once. Existing worlds need no care yet. Taking the mill apart is allowed.

**Tests.** The same ruin from any chunk order. 60 seeds: one mill each, dry, wheel turning, crusher still; shaft placed, crusher turning, no jam. Nothing floats. An opened chest never refills. Average walk to the nearest ruin under 150 blocks.

### 4. One dungeon you can play, without fights
**What the player sees.** At the desert oil seep a stair goes down. Torches in hand, sandstone halls, a locked gate. The key lies in the furthest dead end. Behind a stone that does not belong is a small room with a chest. On floor 3 stands the heart: choose one of three pieces. The runes go dark, the seal falls, and the place is yours to dig up or live in.

**Why this one.** The generator puts a three-floor dungeon under the home seep in **60 of 60 worlds**, about 32 rooms and 15 chests each [M]. The seep is 272 blocks east of the start. Everything needed is in `core`; the server does not call it.

**The first version holds:**
- `Dungeons` asked in `Terrain.generate`: `touches`, then `build`, after caves and before trees. Mouth kept free of trees.
- **Seal and gates.** `GameServer.set` refuses change where `sealed(x, y, z)` holds, for hands, blasts and falling blocks. One saved bit for each opened gate and for the seal.
- **Key:** an item, one for each floor, taken from the stand by hand. It opens that gate for everyone, for good.
- **Chests:** 3 to 5 stacks. **Three to five graded pieces in the whole dungeon,** not nine or more: one on each floor, one in a secret, one at the heart.
- **No active traps.** Spikes are drawn as dead bushes and trapped floors look like any floor today [C, note of job D]. That is unfair, so leave out spikes, darts, crumbling floors and TNT until they can be seen. Darkness, the key hunt and secrets carry the first version.
- **Only tools as loot.** Without health, armour and wear just five useful affixes mean anything: digging speed, digging deep down, reach, pick-up range, swing speed [M]. Give pickaxes, axes and shovels only. Never a dead line of text.
- **One thing without numbers** in each dungeon: a cup, a bell, a small figure to stand on a shelf. This is what people will show each other.
- **Way out:** once the seal has fallen, `/home` works inside. No lift yet.

**Gear in the bag** comes first: steps 1 and 2 of the loot plan, with its tests 1 to 10. `Give`, `Throw` and `Use` from a client must never create a piece.

**For builders.** The seal stops digging only in this small space, says so with a dull thud and one line, and ends for good. Building inside is allowed.

**Tests.** Loot plan 11 to 14, 16 and 17. Then with people: from the stair to the heart in **25 to 45 minutes***. If it takes more than an hour, cut to two floors.

### 5. A customer and a limit for machines
**What is wrong.** Machines make plates, plates make machines, and 28 ore end the chain. Crafting by hand is instant and up to 64 at a time [C], so a crafter saves nothing. Only pressing, crushing and smelting take time. So the customer must need *processed* stuff in large numbers. In this game that is **the builder**.

**The customer: building material that is worked, not just crafted.**

| In | Machine | Out | New block? |
|---|---|---|---|
| claystone | press | roof tile | **no**, it exists and has no recipe today [M] |
| sand | furnace | glass | no |
| sand | press | sandstone | no |
| limestone | press | limestone brick | yes, from step 1 of `BLOCKS_AND_ITEMS` |
| stone, marble | press | their bricks | yes, same list |

- One in, one out. The furnace makes every one of these too, at 6 s each (not sandstone, since sand gives glass there). **Nobody is locked out; a machine is only faster.**
- What that means for 500 roof tiles: one furnace 50 minutes; a press at speed 8 also about 52; at 32 about 21; at 128 about 6 [calculated from `Rules.workRate` and `SMELT_TICKS`]. That is a reason to build a better machine, and you see the roof grow.
- **No cheesing:** bricks and tiles crush to nothing and never turn back into rock. Test: from any 64 blocks, no chain of recipes gives more than 64 of the same.
- Plain blocks, planks and all shapes stay free of machines. Creative is untouched.

**The limit: a train can be overloaded, and slows down.** It never breaks, stops or explodes.
- Each source has pull, each machine takes some, in proportion to its speed. Water wheel gives 64*. Press takes 1 x speed, crushing wheel 2 x, crafter 0.25 x, belt 0.1 x, shafts and cogs nothing.
- In `Gears.solve`, after the ratios are known: `k = min(1, pull / sum(weight x speed))`, and all speeds are multiplied by k. So one wheel carries one press at 64 or two at 32.
- **Shown, not counted.** Overloaded: the sound drops, the wheel shudders, dust falls from the shaft. Hover says "too much for one wheel" or "two more wheels would do". No units anywhere.
- Changes only when a part is added or taken away, so it costs no time while running.

**The motor. This one is the user's decision.** A free motor makes wheels pointless. My advice: creative has it as today; in survival it cannot be crafted, but one lies in a dungeon as a prize. Milder: it burns coal. If it must stay free, at least give it the same pull as four wheels.

**Tests.** One wheel, two presses at 32: full speed. A third: everything at two thirds, none stopped. Take it away: full speed again. All existing `GearsTest` cases still pass.

## Order of work
Week 1: **2, 1A, 6**, then merge (7). Then **3**, with the land changed once for 3 and 4 together. Then **5** and **4** side by side: they share no files except `GameServer`. Then **9**. Health and creatures only after people have finished the quiet dungeon.

---

# 4. What to leave out

**Stop now**
- **New blocks for the count.** The goal "as many as the big game" stands, but not as the next job. Twelve of our 143 things already do nothing. Rule: **a set of blocks comes in when a place, a machine or a use needs it**. Nation bricks with ruins, dishes with cooking, lamps with dungeons. The number then arrives by itself, and step 3 of the block plan already passes it by its own fair count.
- **New toys on new branches** until the four finished ones are in.
- **More design papers.** About 31,000 words are waiting for code. This is one more.

**Cut from the first version**

| Cut | Why |
|---|---|
| Ashen altar, embers, forbidden affixes, sets | a second game about numbers, before anyone has found a first good pickaxe |
| Six of seven dungeon themes, floors 4 and 5 | one that is finished tells us what the others need. 52 rooms are too many |
| Damage, armour and bleeding affixes | no fights to use them in |
| History beyond makers, wars and ends | 500 runs of it are fun for us. A player meets **one wall, one sign, one line**. Build steps 1 to 3, then ask whether anybody noticed |
| The golden flip in the pan, soil care, compost | fine later. First, bread must do something |
| Seven of ten creatures | three with a trick beat ten with health |
| Fifth hammer, sword and shovel of new metals | six stages that differ by a number are already too many |

**Doubtful, say so honestly**
- **Three looks (PS2, N64, 3DS).** Everything must be checked three times. Keep one as *the* look, the others as extras without a promise.
- **Map with coordinates and biome name always on.** It answers "where am I?" before anyone looks up, and works against far shapes and the travel book. Try survival without the numbers.
- **Four build modes (V, X, B, C).** Good, but two of them could be found out by the game itself. Do not add a fifth.
- **The Big Bake as the lead goal.** A list of ingredients is a quest log in disguise. The order board (20) is smaller and can be ignored.

**Keep, whatever happens:** falling trees, shapes without recipes, the 30-second take-back, the wall of rain, spring pads, fields nobody tramples. These are better than what the usual games offer, and they are ours.

---

# 5. What to watch when real people play

**How.** Five to eight people, one at a time, who have never seen it. Survival, a new world, 45 minutes. Say only: "Play as you like, and think aloud." **Do not help for the first 20 minutes,** and write down each time you want to. No questions until the end. Then two people together, once 9 exists. Few people show what is broken; they do not prove what is good.

**Write to a local file, nothing sent anywhere:** time of each first (block, tool, E pressed, furnace, plate, machine turning, landmark reached, chest opened), a position every 10 s, mode changes, every refusal text. Size: S.

| Watch | Good | Bad, and what it means |
|---|---|---|
| First 10 seconds: where do they look? | they turn to the column | they read the bar: 1 or 2 failed |
| First walk: which way, and why? | "What is that?" | circles round the start |
| First block broken | under 30 s | over 90 s: the held button is not understood |
| First tool *in the hand* | under 5 min | in the bag but not found |
| First thing they say they want | their own plan | "What am I supposed to do?" after minute 10 |
| The mill | puts the shaft in, laughs or calls out | takes the shaft and leaves: the gap is not visible |
| First own turning machine | under 40 min | never: ask what they think shafts are for |
| Reading recipes | finds the way back from press to iron | scrolls through 143 pictures |
| Second machine | "I need more tiles" | builds one, looks, leaves: 5 failed |
| In the dungeon | says "one more room" | draws a map on paper, or digs at the wall for a minute |
| A find | reads it aloud, shows it | closes the chest without a word |
| Building | loses track of time | fights with modes, undoes three times running |
| **When do they stop?** | "just this roof" | a natural end nobody noticed. **Note the exact moment. It is worth more than all answers** |

**Ask at the end, only this:** What did you do? (Listen to the order.) What would you do next? What annoyed you? Tell it to a friend in one sentence. If nobody's sentence holds a place or an event, we have built an engine.

**With two people:** do they split up and come back with news, or stand side by side in silence? Does anyone break something of the other's, and what happens then? Who gets the find?

**Three numbers to decide by***
1. Six of eight walk to a place they saw, within 10 minutes. Otherwise work on 1 and 3 and on nothing else.
2. Half name a next plan when time is up.
3. Half start again on another day without being asked. This is the only one that really counts.

---

# Limits of this report
- I did not play. I looked at five still pictures of the real client (seeds 5, 7, 11, 23, 42), read the code and the notes, and ran `core` for numbers over 60 seeds (ore: 5 seeds, 320 chunks). How it *feels* comes from the notes of others.
- Iron costs count a plate as one ingot, as from a press, and leave out coal and wood. The very first plate takes two.
- "No landmark within 160" means the distance to its centre; a wide one can show its edge a little earlier.
- The recipe fixes (first plate by hand, planks from all logs, cobblestone from other rock) are in the play tree but were not committed when I read it. Without them there are no machines at all in survival.
- Several talks could not be opened; what is marked [S] rests on search extracts. **Principles 6 and 7 and the outside evidence for 9 rest on extracts alone.** The proposals would stand without them.
- Targets such as "six of eight" are rules of thumb of mine, not statistics.

# Sources
**Read**
- R1 Hunicke, LeBlanc, Zubek 2004, [MDA](https://users.cs.northwestern.edu/~hunicke/MDA.pdf) (full text)
- R2 Daniel Cook 2012, [Loops and Arcs](https://lostgarden.com/2012/04/30/loops-and-arcs/)
- R3 Mark Brown, [How Nintendo solved Zelda's open world problem](https://gmtk.substack.com/p/how-nintendo-solved-zeldas-open-world), reporting a Japanese developers' talk
- R4 Factorio, [Friday Facts 241, new player experience](https://factorio.com/blog/post/fff-241)
- R5 Factorio, [Friday Facts 261](https://factorio.com/blog/post/fff-261)
- R6 Game Developer, [Ten tutorial tips from George Fan](https://gamedeveloper.com/design/gdc-2012-10-tutorial-tips-from-i-plants-vs-zombies-i-creator-george-fan)
- R7 Project Horseshoe 2017, [Coziness in Games](https://projecthorseshoe.com/reports/featured/ph17r3.htm)
- R8 Factorio, [Friday Facts 266, cleanup of mechanics](https://factorio.com/blog/post/fff-266)
- R9 Game Developer, [Five design lessons from Breath of the Wild](https://gamedeveloper.com/design/5-design-lessons-learned-from-i-the-legend-of-zelda-breath-of-the-wild-i-)
- R10 Richard Bartle 1996, [Hearts, Clubs, Diamonds, Spades](https://mud.co.uk/richard/hcds.htm)
- R11 Jenova Chen 2007, [Flow in Games](https://khoury.northeastern.edu/~lieber/courses/csu670/f08/materials/p31-chen-flow-in-games.pdf) (full text)

**Search extracts only**
- S1 Cheng and Forbes, Klei, [Intrinsic vs extrinsic rewards](https://support.klei.com/hc/en-us/articles/360035456011-Intrinsic-vs-Extrinsic-rewards) (page refused)
- S2 Ryan, Rigby, Przybylski 2006, [The motivational pull of video games](https://www.doi.org/10.1007/S11031-006-9051-8)
- S3 Interview with Robin Eyre on [Valheim](https://widgets.sportskeeda.com/esports/news-the-story-deathsquitoes-rule-cool-valheim-s-journey-robin-eyre-art-director-creative-lead-sportskeeda-exclusive). The extract did not make clear which of several articles held the sentence on starving
- S4 Diablo III: [on the auction house](https://pcgamer.com/diablo-3-auction-house-jay-wilson) and [on fewer drops](https://www.pcgamer.com/diablo-3s-lead-producer-talks-patch-2-0-community-feedback-and-balancing-the-game), a page that was opened but cut off before the loot part. The words quoted come from an extract of a Eurogamer interview without its address
- S5 [Bartle taxonomy](https://en.wikipedia.org/wiki/Bartle_taxonomy_of_player_types)

**Our own:** the design folder, `research/feel/`, `LOOT_AND_DUNGEONS.md`, `CREATURES.md`, the first playthrough of the reviewer, and the code named above.
