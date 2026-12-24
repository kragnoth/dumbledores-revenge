# Ideas for further work

Written 2026-12-24 after going through the notes, the design files and the code. Part 1 is ranked; part 2 lists the rest and what was turned down.
Plans in `SHAPES_AND_TREES.md`, `LOOT_AND_DUNGEONS.md`, `research/IDEAS.md` and `research/art/ZELDA_ERA_RULES.md` are built on here, not repeated.

**Where a claim comes from**
- **[E]** evidence: seen or said in the reviewed episodes, with the place. `J22` is Jaffa episode 22, `M96` is Moonquest episode 96. Files are in `research/notes/` and `research/world_all.tsv`.
- **[G]** general knowledge of games of that time. Not checked for this file.
- **[O]** our own invention. **[C]** seen in our code, or measured by running our terrain code on several seeds.

**Go-ahead column**: *add* = fits everything the user has said, can go into the plan. *ask* = holds a choice that belongs to the user.

| # | Idea | Size | New block ids | Must exist first | Go-ahead |
|---|---|---|---|---|---|
| 1 | A sky with weather you see coming | medium | 0 | day and night | add |
| 2 | Skyline, spyglass and travel book | medium | 0 | nothing | add |
| 3 | The raft and the sea trip | small to medium | 0 | nothing | add |
| 4 | Herds, and the pig on the lily pad | medium | 0 | first creature code | add |
| 5 | Falling star | medium | 1 | nothing (better after 1) | add |
| 6 | Oil that is good for something | large, in steps | 4 | furnace, for step 3 | add steps 1-2, ask for 3 |
| 7 | Signs of someone | small | 1 | nothing | add |
| 8 | Cloud banks you sink into | small | 1 | nothing | add |
| 9 | The peg drum, a music machine | medium | 3 | sound | add |
| 10 | Creatures in hats | small | 0 | 4, loot drops | add |
| 11 | Wild hives and spreading flowers | medium | 2 | nothing (better with 4) | add |
| 12 | Spring pads | small | 1 | nothing | add |
| 13 | The Big Bake, a long goal | medium | 1 | 3, 4, 11, sound, dungeons | ask |
| 14 | The taped-off digging rig | medium | 2 | record of placed blocks | add |

**Block ids are the tight budget [C].** 82 of 127 are used, so 45 are left. Loot and dungeons want 12, this list 16. That leaves 17 for ruins, furnace, trees and missing items.
Widening ids to 16 bits before the big content jobs would remove the worry; it touches chunks, saves and network messages, so it gets harder with every month.

# Part 1: best ideas

## 1. A sky with weather you see coming
**Player sees and does.** The day ends in bands of orange and mauve, a chunky moon and square stars come up. A dark wall of rain stands on the horizon and walks towards you; the light goes flat, then drops hit the ground and rings spread on water. It rains through the hole in your roof, so you build the roof.
**From.** [E] sunsets J75 and J99; rain through an open roof as the reason to build one J31; thunder with the hatch open M69; crickets as the sign of dusk J2 [08:00]. The wall of rain that travels is [O].
**Why it fits.** Background is what the user asked for, and this changes every view at once. The era's sky was simple shapes, which is cheap for us.
**Links.** Day and night is queued; this is the part that makes it more than a dimmer. The world shader already has separate sky light and block light, so only sky light needs a time factor [C]. Sky and horizon colours are already mixed per biome [C].
**Smallest fun version.** Clock on the server, four sky colour sets, square sun and moon, stars. Then one kind of rain: slanted streaks round the camera wherever sky light is full, darker fog, rings on water.
**Needs.** Pictures: moon (16x16, pale grey, three flat tones, facets not craters), sun (16x16 plain square with a one-pixel darker rim), rain streak (4x32, two blues, mostly see-through), ring (16x16, 4 frames). Sounds: rain on leaves, on stone, on a roof overhead; crickets; far thunder.
**Checked.** Sky today is a two-colour gradient: no sun, stars or clouds [C]. Snowy land gets snow instead, desert only wind.
**Could go wrong.** Rain as real water blocks would flood builds and save every chunk: puddles must be drawn only. Nights too dark to build in: keep a floor of light and a server switch for time and weather.

## 2. Skyline, spyglass and travel book
**Player sees and does.** Far off, past where the land ends, stands a thin black column. You raise a brass spyglass, hold it steady, and the book in your bag writes "Oil geyser, seen from the south". Go there and the line becomes a stamp with a small picture. Empty stamp frames show how many kinds are left, not what they are.
**From.** [E] the black column spotted from 50-70 blocks J22; the pagoda on the horizon and the excitement about it J22 [11:30]; a giant of dirt standing over the swamp J18-19; naming lands from the air M12-15. Book and spyglass are [O].
**Why it fits.** Those series ran on "what is that over there?" It gives a goal without a quest list, and rewards looking.
**Links.** `Terrain.find` and `Terrain.at` already find and name landmarks, and `/what` uses them [C]. Dungeon rubbings can write into the same book. Extends "Far Line" from `ZELDA_ERA_RULES.md` from hills to single tall things.
**Why it is needed.** Measured on 195 dry spots over 5 seeds [C]: at 70 % of them no tall landmark lies within 160 blocks, our normal view. Within 400 blocks only 7 % have none. The world is full of things to spot, and we hide them.
**Smallest fun version.** Draw volcano, geyser, pagoda, giant tree and floating island as flat dark shapes at the fog edge up to 500 blocks away. A key zooms in. Pointing at one for a second adds it to the book.
**Needs.** Pictures: spyglass (32x32 item, brass with a dark leather grip, light from top left), book cover, one 32x32 stamp per kind (10 now) in two ink colours like a rubber stamp. Sounds: slide of the tube, soft stamp thump.
**Checked.** No book, map marks or zoom exist [C]. The server knows the seed, the client gets chunks: the server must send a short list of tall places nearby.
**Could go wrong.** Shapes that do not match the place when it loads: build the shape from the same size numbers. A list of 100 % boxes becomes a chore: stamps only for kinds, never for every copy.

## 3. The raft and the sea trip
**Player sees and does.** You drop a raft in the water, step on and push off. It is slow to start and drifts on when you let go. The shore sinks into the haze and the geyser grows ahead. In the black slick the raft turns sluggish and leaves a clean trail behind it.
**From.** [E] the first voyage: boats to look for oil J22 [07:30], currents near the pump and jokes about needing a lighthouse J22 [08:30]; lily pads breaking under a boat M74. Clean trail and slow slick are [O].
**Why it fits.** The home region is already laid out for it: geyser, pagoda and giant tree island all stand in the southern sea [C]. Today you swim or fly.
**Links.** `Fluids.current` gives the push of flowing water [C]. The feel research says mass comes from things that answer slowly, and ice and water are where that is welcome.
**Smallest fun version.** One raft for one player, an item you place on water and pick up again. Second step: a seat for a passenger and space for one chest.
**Needs.** Picture: raft item. Model from boxes: five logs, two cross planks, a short pole, using bark and plank pictures we have. Sounds: water lap by speed, wood knock on shore, pad crunch.
**Checked.** Movement runs in the client and the server believes it, so riding can start as a mode beside "swim" in `Player.update` [C]. A raft left behind needs a server object.
**Measured [C].** Open sea starts about 230-250 blocks south of the start. In 8 seeds the home river never connects to it, the swamp is in the way. So the raft must be light to carry, or the river gets a dredged mouth in new worlds.
**Could go wrong.** Bumping along one-block shallows feels bad: let it slide over anything with water on top. Losing it is a pain: it never breaks from a bump, unlike the boats of that time [G].

## 4. Herds, and the pig on the lily pad
**Player sees and does.** Shaggy cattle and sheep graze in loose groups. Hold up wheat and heads turn, then the whole crowd trots after you, over the hill and into your pen. A shorn sheep eats grass and is woolly again. And now and then, far out in a swamp, one pig stands on a lily pad with no idea how it got there.
**From.** [E] herding with wheat J61 and M8; the lone pig on a pad J22 [09:00], J23, and the talk it caused for episodes after; sheep regrowing wool and chickens crowding into corners J82-83. The rare-pig rule is [O].
**Why it fits.** It makes land look lived in and gives the first jokes that nobody wrote.
**Links.** The queue has "later mobs". Do these first: they need walking, following and drawing, but no fighting and no health. `Body` already handles walking, steps and falling for any upright box [C].
**Smallest fun version.** One sheep-sized grazer that wanders, follows wheat and bolts when struck. Then the pig: at most one per swamp, always on a pad, looking at you. The travel book has a stamp for it.
**Needs.** Creatures from 6-9 boxes, moved in held poses 8-12 times a second. Cow: dark brown shag, pale uneven eyes of our own shape. Sheep: grey-cream. Pig: dusty pink, slightly too large for the pad. Pictures: hides as 32x32 sheets, wheat item. Sounds: three calls each, short and a bit silly, plus hooves.
**Checked.** No creatures, no animal models, no wheat yet; moving parts by matrix work for machines [C]. New messages are needed for appear, move and vanish.
**Could go wrong.** Hundreds of animals: cap by area and freeze those far from players. Path finding: start without it; animals that bump into things are funnier anyway.

## 5. Falling star
**Player sees and does.** A white streak crosses the sky with a long tail, the ground flashes, and seconds later comes the thud. Smoke stands over the spot. You run. The crater still glows; the stone is too hot to dig at first and spits sparks. When it darkens, you dig out the iron inside.
**From.** [E] a streak in the sky M52; a deep crater with ore in its walls and fires M38; a hot stone that lands near the players and slowly cools M48, M61. The smoke mark and the cooling wait are arranged by us [O].
**Why it fits.** An event with a direction: everyone online drops what they do and runs the same way.
**Links.** Crater fields, meteor stone (glows, crushes to iron) and explosions exist [C]. `research/IDEAS.md` has a meteor *called* by the player; this is the wild one, and can share its code. A star that lands can mark a dungeon under it.
**Smallest fun version.** Every 40-60 minutes, 120-250 blocks from a random player: streak, flash, delayed boom, crater 9 wide, 6-12 meteor stones, smoke for ten minutes.
**Needs.** 1 block: hot meteor (dark crust with orange cracks, same drawing as our meteor stone, glow 12), turning into the existing one. Pictures: streak, smoke puff (16x16, 4 frames). Sounds: rising whistle, far boom, ticking of cooling stone.
**Checked.** Only changed chunks are saved [C], so "nobody has touched this" is easy to ask: a star may only fall where the chunk and its 8 neighbours are unchanged.
**Could go wrong.** Hitting a base would be unforgivable: the rule above, no fire, and a server switch. Too often, and it turns into a chore.

## 6. Oil that is good for something
**Player sees and does.** You set a pump on the black pool, turn it with a shaft, and see dark slugs move along glass-sided pipe into a barrel. As the pool sinks, brick shows below the waterline: something was built under there. Later the oil feeds an engine that shakes, puffs and needs water beside it.
**From.** [E] pumps, visible slugs and barrels J23-29; the drained chamber under the geyser J29; the pump that swallowed the sea instead J23; the engine left dry and the crater it made J24, J29. The door under the pool is [O].
**Why it fits.** It joins the most famous background thing to machines and dungeons.
**Links.** Oil has pools, seeps and geysers but no use and no flow [C]. Landmarks are where the dungeon plan puts entrances: pumping dry becomes a way in.
**Steps.** (1) Bucket, barrel, and a hand crank or shaft pump next to a barrel. Already fun, because the pool visibly drops. (2) Pipe, straight and corner, and the stair at the bottom. (3) Burner engine.
**Needs.** 4 blocks: pump, pipe, barrel, engine. Pump: iron plates and rivets like our press, one leather-brown bellows. Pipe: iron rings around dark glass. Barrel: oak staves, two hoops, a level mark. Engine: squat, one big flywheel. Item: bucket. Sounds: gulp, slug passing, uneven engine beat.
**Measured [C].** The home geyser holds about 2,000-2,130 oil blocks in five seeds. At one block per half second a pump needs 17 minutes: a good length. At one per two seconds it is over an hour: too long.
**Checked.** Because oil does not flow, the pump must take the highest connected oil block itself; limit the search. The motor is free and runs at 32-128, the water wheel at 8 [C]: next to a free motor an engine has no purpose.
**Ask the user.** Does the free motor become a creative-only part? If yes, step 3 makes sense. And does a dry engine blow up? Advice: no, it jams, whistles and blows soot over everyone near. The joke stays, the build stays.

## 7. Signs of someone
**Player sees and does.** Small odd things with no explanation. A round hatch in a meadow with light in the seam, which does not open. A grove where the trunks are gone and the leaves still hang. A lone mast with a red light blinking at night. A great stone face in a cave whose eyes light up only once you have walked past.
**From.** [E] a lit hatch with numbers J39 [17:30]; cut trunks under floating leaves and the guessing it set off J21 [07:30]-[10:00]; sand glowing at dusk with no source J21 [09:30]; a mast on the headland J84; a stone head with burning eyes J48-53 (made by one of the players as a prank). Our versions, faces and signs are [O].
**Why it fits.** In the notes, small riddles kept people talking longer than big buildings. This is the cheapest way to get that.
**Links.** Works like `Structures` and `Landmark`: a place worked out from the seed [C]. Each is under 9x9 blocks. `/what` answers "no idea" for them. The travel book leaves a blank page with a pencil question mark.
**Smallest fun version.** Three kinds, about one place in each 600x600 area: hatch, cut grove, mast. A later kind may open once, somewhere, for a reason we write down only in the code.
**Needs.** 1 block: a seam lamp (dark iron plate with a thin pale-yellow gap, glow 7) for hatch and mast light. The rest is stone, leaves and obsidian we have. Sounds: a faint hum at the hatch, a click behind you at the head.
**Checked.** New places change what the seed makes. Raising `Terrain.VERSION` sets old worlds aside [C], so use the per-world switch proposed in the loot plan and add all new places in one go.
**Licence and taste.** The hatch in the episode refers to a television show: no numbers, no copy of its look.
**Could go wrong.** Explaining it, or placing too many. The cut grove clashes with leaf decay if that comes: mark those leaves as lasting.

## 8. Cloud banks you sink into
**Player sees and does.** A white shelf hangs in the air near the floating island. You jump, land without a sound, and slowly sink to the waist, then the chest. Keep hopping and you can cross. Stand still to enjoy the view and you drop out of the bottom.
**From.** [E] M107 [09:00]-[09:30]: solid clouds you can stand on, dig and place, but fall slowly through.
**Why it fits.** One block, one rule, and everybody laughs the first time. Builders get soft landings and slow lifts.
**Links.** Same generator idea as the slime island at height 100 [C]. The nearest slime island is 100-280 blocks from the start in five seeds [C], so clouds beside it are found early.
**Smallest fun version.** The block and small flat banks around slime islands. A fall into cloud from any height is safe.
**Needs.** 1 block: cloud (32x32, almost white, three soft blue-greys, lumps lit from top left, no outline; drawn see-through at the edges). Sound: a breathy puff.
**Checked.** Must not count as solid. `Player.update` already treats liquids as "slow, push up with jump" [C]; cloud is a second case of that, with a sinking speed near 0.6 blocks a second. Drops and falling sand should pass through.
**Could go wrong.** Falling out by surprise into deep void hurts later, when there is health: the bottom layer lets go slowly and leaves a second to hop.

## 9. The peg drum, a music machine
**Player sees and does.** A wooden drum with holes. Click holes to put pegs in. Put it on a shaft and it turns; each peg plucks a tongue on the block beside it. Turn faster and the tune speeds up. Two drums on one shaft stay in time for ever. A drum also gives a tap to a funnel or gate, so a song can run a machine.
**From.** [E] a door chime made of note blocks J80; music discs as altar and dungeon treasure J93-94, M4; dancing machines J35. The drum itself is [O], after real musical boxes [G].
**Why it fits.** A toy for builders that uses rotation instead of wires. The moving part is the whole display, which is what makes these machines pleasing.
**Links.** `Gears` solves speed and direction for whole shaft trains [C], so staying in time costs nothing. Rare tunes found in dungeons are ready-pegged drums.
**Smallest fun version.** One drum with 16 steps and 5 notes, and one tongue block; the material under it picks the voice: wood knocks, stone clicks, iron rings, slime boings.
**Needs.** 3 blocks: peg drum (oak barrel on its side, iron bands, grid of dark holes, brass pegs), chime (row of five iron tongues on a plank), bell (weathered bronze). Sounds: 5 voices with 5 notes each, made by us.
**Checked.** There is no sound at all, and no sound library in `client/build.gradle` [C]. The sound job must come first. The client works out drum position from speed and time, the server only stores pegs.
**Could go wrong.** Noise next door: fades out within 24 blocks, own volume slider, and a limit on voices at once.

## 10. Creatures in hats
**Player sees and does.** Some creatures wear a hat. No reason is given. Win it and it is yours to wear, for ever. A sheep in a tiny crown is worth a detour.
**From.** [E] M2, M29, M41, M71: any creature may wear a hat, the first to beat it unlocks it; hats as the standing joke and as status.
**Why it fits.** Loot people show each other, with no numbers on it. It fills the gap between two good weapon drops.
**Links.** Loot grades exist on paper: hats have none. Peaceful animals swap their hat for wheat, so nobody has to hurt a sheep. Hats sit on stands as trophies.
**Smallest fun version.** Six hats, 1 creature in 40 wears one, wearing it shows on your character and in the bag.
**Needs.** Each hat 1-4 boxes and one 32x32 sheet. First six [O]: bucket, tea cosy, paper boat, traffic-cone shape in plain red and white, flower pot with a daisy, crown of planks. Sound: a small pop.
**Checked.** Needs creatures, and other players must be drawn: they are not yet [C].
**Licence.** The hats of that time came from a mod with many borrowed characters. Take the rule only, never the hats.
**Could go wrong.** Paying or grinding for hats. Keep it plain luck, and never add strength to them.

## 11. Wild hives and spreading flowers
**Player sees and does.** A humming, faintly glowing hive hangs in the meadow, another on a cliff, one in the desert. Over days the ground around it fills with flowers. Bees go home at dusk and in the rain. Take a comb with a smoking stick and you have honey, and wax for candles.
**From.** [E] hives by kind of land, glowing J94-99; bees stop at night and in rain J94-99; flowers slowly carpeting the ground J112, J116. Smoke and candles are [G] and [O].
**Why it fits.** The world changes by itself, for the better, and a player can plant beauty by moving a hive.
**Links.** Three flowers and tall grass exist [C]. Uses the clock and rain of idea 1. Honey is an ingredient in 13. Honeycomb is soft light underground.
**Smallest fun version.** One hive block with a colour per biome, bees drawn by the client only, one flower tried every minute within 7 blocks.
**Needs.** 2 blocks: hive (golden-brown layers, dark mouth, glow 5, tinted per biome), candle (cream, short, warm glow 11). Items: comb, honey jar. Sounds: hum that swells as you come near, stops at night.
**Checked.** The biome tint for grass and leaves can be reused. Flower growth must stop at about 20 in range, only on grass with air above, or every meadow chunk gets saved.
**Could go wrong.** Breeding trees and tables were the main content of the source: leave them out. Flowers in someone's lawn: growth only starts where the hive hangs, so moving it stops it.

## 12. Spring pads
**Player sees and does.** A steel plate on a fat coil. Step on it and it throws you in the direction it faces. Drops, sand and lit TNT fly too. Set the strength with the wrench hand, line up five, and cross the valley without touching the ground.
**From.** [E] launch tracks tuned by trial and error, with a cart flying through things, J86-87. We take the tuning and the flying, not the rails.
**Why it fits.** Contraptions and accidents with no trains involved. Goes with falling sand, belts and TNT.
**Links.** Explosions already throw the player in `Player.push` and drops have physics [C]. Slime could be a natural weak pad.
**Smallest fun version.** One block, four strengths, six directions, with an arc of dots showing where you will land while you hold the tool.
**Needs.** 1 block: spring pad (dark iron plate with yellow-black edge, coil from three box rings that stretches and settles). Sound: a wobbling twang.
**Checked.** Players are moved by the client, drops and TNT by the server: both need the same numbers in `Rules`. Not checked: how steady the landing point is at low frame rates; test it.
**Could go wrong.** Being thrown out of loaded land: movement already stops where no chunk has arrived [C], which would look like hanging in the air. Limit throws to about 40 blocks.

## 13. The Big Bake, a long goal
**Player sees and does.** You find or build a huge oven. On its door is a list: flour from the plains, honey from a hive, fruit from the jungle, ice from the snow, salt from the sea, and a dark bean that lies only in deep dungeons. Belts and presses turn them into one enormous cake for everyone, with a fanfare and fireworks. Then the next, sillier order appears.
**From.** [E] the long chain of ingredients at the end of the Jaffa series J80-92, and the rare beans from a dungeon chest holding up the plan J3 [03:30]. Oven, list and orders are [O].
**Why it fits.** It is what that era was about: far too much machinery for a small treat. It gives machines, travel, creatures and dungeons one shared purpose.
**Links.** Uses crusher, press, crafter and belts [C], the raft, herds, hives and dungeon loot. The book shows the list. Orders can be shared on a server.
**Smallest fun version.** One order with four ingredients that exist by then, one oven, one cake that is placed as shaped blocks and eaten slice by slice.
**Needs.** 1 block: oven door (cast iron, brick surround, round window that glows). Items: flour, salt, bean, dough, slices. Pictures: loaves and cakes with thick crusts, light from top left. Sounds: oven roar, ding, crowd of party horns.
**Ask the user.** Is this the wanted end goal, or should it be the last dungeon or a flight to the moon? All can exist, one should lead. **Licence question:** the project name and the cake of the series point at a real product: use our own cake and packaging, and let the user decide about the name.
**Could go wrong.** A shopping list. Every ingredient must come from a place worth seeing, never from waiting.

## 14. The taped-off digging rig
**Player sees and does.** Four corner posts, and striped tape runs between them. A frame unfolds, a head travels along it and eats the ground row by row; blocks come out on a belt. After an hour you own a square hole that breaks into a cave, and you have to go and look.
**From.** [E] striped frame, orange lattice and moving arm J13-14, J40; the hole that opened a chasm J18; a wind-driven one with no owner found in the wild M96.
**Why it fits.** The most watched machine of the era, driven by shafts like the rest of ours.
**Links.** Shaft speed sets the pace, belts and funnels take the output [C]. Caves are common: about 11 % of the rock under the home plain is open [C], so breaking through is likely.
**Smallest fun version.** Posts at most 9 apart, depth at most 24, stops at chests, machines, liquid and anything a player placed. An abandoned one in the wild is a good ruin.
**Needs.** 2 blocks: tape post (yellow-black, small lamp), rig head box (iron, orange lattice arm). Sounds: track rattle, bite by material, a bell when done.
**Checked.** The arm can be drawn like the press, by matrix [C]. "Placed by a player" is not recorded today; the tree job needs the same record. Holds only loaded chunks, so the rig rests when nobody is near.
**Could go wrong.** Digging for players until there is nothing left to do by hand: keep it slower than a good pickaxe. Scars all over the land: the small limit on size.

# What ties it together
**See it, reach it, bring it home, build with it, show it.**
1. **First hour:** a shape on the skyline (2), a raft (3), a pig (4). No menu tells you to go.
2. **First evenings:** rain asks for a roof (1), wheat fills the pen (4), wax lights the house (11).
3. **Middle:** oil runs a workshop (6), the drained pool shows a stair, dungeons give gear and beans.
4. **Any time:** a star falls (5), a hat walks past (10), something hums in a meadow (7).
5. **Long run:** one order after another (13), and empty stamps in the book (2).

**Order of building.** Need nothing first: 8, 12, 7, 3, 2. Then 1 with day and night, then 4 as the start of all creature work, then 5, 11 and 10. 9 follows sound. 6 grows beside the furnace and dungeons. 14 after placed blocks are recorded, 13 last.

# Part 2: the rest

## Good, but later or smaller
**Places**
- Hot spring terraces that steam in cold air; warm water later heals. [E] M9, M19. Merge with "Thaw Hollow".
- Wheat sea: waist-high gold to the horizon, hiding long cracks with ore walls. [E] M84. Needs a wheat block; give cracks a dark line in the wheat as a warning.
- Shallow reef full of violet, pink and orange coral. [E] M13-14. Glowing at night is [O]. Merge with "Painted Shelf".
- Autumn maple land, with drifting leaves [O]. [E] M96. Only new leaf colours and a biome: cheap.
- Giant bone ribs, big enough to walk through. [E] M100, there in the underworld; in our desert [O]. Shapes give good curves.
- Abandoned wind-driven rig (see 14) and a beer cellar below a plain floor. [E] M96, M99.
- The moon: black sky, low jumps, footprints that stay. [E] M46, M54, M60. The best far goal, but a second world with its own sky and gravity: large.
**Creatures**
- Wisps that circle the obsidian altar and return while it stands. [E] J94, J99. First enemy that belongs to a place; do it when fighting exists.
- A tree spirit that wakes when too many great trees are cut, and calms when you plant. [E] M101. After felling.
- A small fetcher that brings drops to a chest and now and then keeps a shiny one. [E] a helper that stole building blocks J112. It may take loose items only, never blocks from a build.
- Hopping slime with a favourite food that changes. [E] M104. Follows after 4.
- Squid left flapping in a pumped-out pool. [E] J38. A free joke once 4 and 6 exist.
**Machines and crystals**
- Air, fire, water and earth crystals have no use yet [C]. One plain job each [O]: air lifts drops, fire lights and smelts, water freezes or thaws, earth holds sand up.
- A blue beam into the sky from a rare crystal cluster. [E] M57. Joins the skyline of idea 2.
- Drinks that age in barrels, some batches awful. [E] J62-64. After 6.
- Chute and marble run from shaped blocks for drops [O]. Drops already have physics.
- A wool balloon that lifts by the share of wool. [E] M11-13. Loved, but moving groups of blocks do not exist here and touch collision, drawing and network. First try: a fixed-shape basket like the raft.
**Events**
- Fog mornings that leave only hilltops and tall landmarks showing [O]. Nearly free after 1.
- Market day: one trader's cart at a crossroads on "Trodden Ways", gone by evening [O]. After villagers.
- Green lights in the sky over snow land [G]. After 1.
**Sound and music**
- Each land has a bed of sound by day and another by night; crickets are the clock. [E] J2, rest [O].
- Music rarely, one short piece at first sight of a landmark, then quiet [O]. Muffled sound under water and in cloud.
**Small surprises**
- Chickens drift into corners and stay there. [E] J83.
- Item names with a dry line under them, one in fifty [O]. Written by us, no quotes from episodes.
- Give a TNT block a name on its label before lighting it [O].
- A door that is only painted on a cliff. Once. [O]

## Turned down, and why
- **Trains, rails, carts, cardboard boxes:** outside the machine limit set by the user.
- **The crew's bases, shops, statues and rockets as places:** their work; and the user wants the world, not the bases.
- **Real people, their characters, catchphrases or brands** as creatures, hats or signs: not allowed for this project.
- **Rot or taint that spreads by itself:** eats builds. A fixed blighted place is fine ("Sour Mere").
- **Engines and reactors that blow up a base when left alone:** punishes building. Soot and a whistle do the job.
- **Mines that cave in, quicksand that kills, tunnels that flood with poison:** settled already: physics never punishes builders. Slow quicksand you can climb out of could stay.
- **Turning any block into any other by value:** ends all reasons to travel.
- **Reactors, long refining lines, power in units:** too deep for simple machines, nothing to watch.
- **Programmable robots:** a second game inside the game. The peg drum gives the small, visible version.
- **Tree breeding and gene tables for bees:** paperwork.
- **Hunger bar:** food as a treat and a goal is nicer than food as a tax. User may see it differently.
- **Chests with a spinning wheel, daily rewards, paid hats:** wrong spirit.
- **Rare creatures that must be killed for the only copy of something:** clashes with the pig and the hats by trade.
- **Jetpacks and flight as normal gear:** kills raft, pads, clouds and roads. Free flying stays a building mode.
- **Weather that breaks things** (tornado, lightning fire on builds): lightning may strike bare hills and look good.

## Not checked
- The episodes' **sounds were never listened to**, only read about; all sound notes come from talk and captions.
- Nothing here was tried in the running game. Sizes are judgement from reading the code.
- Counts marked [C] come from 5 seeds (rivers: 8) of the terrain code as built on 2026-12-24.
- [G] points were not looked up. No web research and no pictures from outside were used for this file.
