# What gives base Minecraft its weight and feel

Clean-room notes. Minecraft Java 26.1.2, unmodified rules, was played off-screen by a scripted player who used the normal inputs (keys, mouse buttons, inventory clicks). Position, camera, hand, sounds, particles and blocks were logged every tick (20 per second) and every frame (60 per second).

- **[M]** measured in these runs. **[GK]** general knowledge, not measured. Anything under "Recommendations" is our own design.
- No code, constants, textures, sounds or recipe files were taken. Distances are in blocks, `t` is ticks (50 ms).
- Most values come from one clean run, so read them as ±1 t. Camera and hand positions are in blocks in view space.

## 1. Moving
### Speed, start and stop [M]

| Movement | Top speed (blocks/s) | Start | Stop after letting go |
|---|---|---|---|
| Walk | 4.32 | 3.6 after 1 t, 95 % after 3 t, full at about 10 t | about 0.2 blocks, still after 6 t |
| Sprint | 5.61 (+30 %) | 4.7 after 1 t, 95 % after 3 t | about 0.25 blocks, still after 6 t |
| Sneak | 1.30 | at once | at once |
| Walk diagonally / backwards | 4.41 / 4.32 | same as walk | same |
| Sprint-jumping, steady | 7.12 average, 11.1 in the take-off tick | 2 to 3 hops | about 1.2 blocks, 9 t |
| Walk-jumping | 3.85 average (slower than walking) | builds up slowly in the air | |
| Ice / blue ice, walking | 4.1 / 4.35 | 1.2 after 1 t, 3.9 after about 20 t | slides about 1.5 / 1.75 blocks, 35 to 40 t |
| Soul sand, honey | 2.51 | at once | at once |
| Slime | about 1.33, jittering | at once | 3 t |
| Cobweb | about 0.5 | | |
| Swimming under water with sprint | 3.91 | 2.0 after 5 t, 3.6 after 20 t | slow glide |
| Blocking with a shield | 0.86 | | |

Ground control is nearly instant. The feeling of mass comes from air, ice and water, where the same key press takes 5 to 10 times as long to act.

### Jumping and falling [M]
- Jump: top 1.25 blocks after 6 t (0.3 s), back on the floor after 12 t (0.6 s). Holding the key jumps again at once, also every 12 t. One sprint hop covers 4.27 blocks.
- Heights while rising, per tick: 0.42, 0.75, 1.00, 1.17, 1.25, 1.25, then down. Two ticks hang near the top.
- Falling speed after 0 / 5 / 10 / 20 / 40 / 60 / 80 t: 1.6 / 9.0 / 15.6 / 27 / 44 / 56 / 63 blocks/s. Drag keeps bending the curve, 69 was the most seen after a 240-block drop.
- Distance fallen after 10 / 20 / 40 t: 5.5 / 17 / 54 blocks.
- Walking up a slab lifts the camera 0.5 blocks in about 60 ms, a quick ramp and not a jump cut.

### Landing [M]
| Drop (blocks) | 3 | 4 | 5 | 6 | 8 | 10 | 12 | 16 | 20 | 22 | 23 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Damage (of 20) | 0 | 1 | 2 | 3 | 5 | 7 | 9 | 13 | 17 | 19 | dead |
| Dust particles | 0 | 0 | 40 | 50 | 70 | 90 | 100 | 150 | 180 | 210 | 210 |

- Damage is the drop minus 3. Drops up to 3 make **no** landing sound and no dust; from 4 there is a thud plus a sound of the floor material. A harder thud plays for big falls.
- **The camera does not dip on landing.** It moves with the feet and stops dead. The only reaction is the damage tilt: up to 14° about 1 to 2 t after the hit, below 1° after 0.3 s, no bounce.
- Hay: a 10-block drop costs 1 instead of 7. Slime: no damage, bounces to 6.3, 4.3, 2.8, 1.8, 1.2, 0.8. Deep water: no damage from 30 up, splash volume grows with speed.

### Other movement [M]
- Sneaking lowers the eyes from 1.62 to 1.27: 60 % of the way after about 70 ms, settled after 0.25 s. The player cannot walk off an edge, but can lean 0.29 past it.
- Ladder: up 2.35/s, down 3.0/s at most, sneak holds still. One step sound each 14 t up, 11 t down.
- Water: sinks at 0.5/s, swims up at 3.2/s.
- Field of view when sprinting: 70° to 80.5°; half the change in about 90 ms, all of it in 0.4 s, back the same way. A fully drawn bow narrows it to 59.5°.

### View bob and steps [M]
- Path: a flat U. Sideways ±0.05, down 0.10 at each foot, highest where the feet change. Roll at most 0.3°, pitch at most 0.5°. The hand gets the same offset again, so it swings visibly against the world.
- Rhythm follows **distance, not time**: a left-right cycle takes 0.78 s walking and 0.60 s sprinting, both about 3.4 blocks, so one footfall per 1.7 blocks.
- Step sounds: every 8 t walking and 6 t sprinting, also about 1.7 blocks. Bob and sound are therefore in time. Quiet (0.15 of full volume).
- The same size at walk and sprint, about a third of that when sneaking. Fades out in 0.3 s after stopping, off in the air.
- Turning: the hand lags behind the view (over 30° in a fast spin) and catches up in about 0.25 s. This is the best cheap weight effect in the game.

## 2. Swinging
### Shape of a swing [M]

One swing lasts **6 t (0.3 s)**, the same for a stick, a pickaxe and a mace.

| Time (ms) | 0 | 50 | 100 | 150 | 200 | 250 | 300 |
|---|---|---|---|---|---|---|---|
| Hand, blocks right of centre | 0.56 | 0.18 | 0.17 | 0.24 | 0.34 | 0.45 | 0.56 |
| Turn of the tool, of its maximum | 0 | 95 % | 100 % | 90 % | 65 % | 35 % | 0 |

Fast out, slow back: the tool is nearly at full reach after 50 ms and takes 200 ms to return. There is no wind-up and no stop on contact.

- While mining or placing with the button held, the swing restarts every **4 t**, before it ends. The hand jumps back to rest and strikes again: a chopping beat of 5 per second. It matches the hit sound, also every 4 t.
- Switching items: the hand drops 0.6 (out of sight) in about 0.1 to 0.15 s and rises with the new item. Quick scrolling keeps it down.
- After each attack the hand also sinks, and rises **with the recharge, slowly first and fast at the end**. Heavy weapons are visibly late. This is the main thing that tells weapons apart.

### Recharge and damage [M]
| Weapon | Recharge (t) | Weapon | Recharge (t) |
|---|---|---|---|
| Fist, stick | 5 | Iron spear | 19 |
| Any sword | 12 to 13 | Diamond axe, shovel, wooden hoe | 20 |
| Iron hoe | 7 | Iron axe / wooden axe | 22 / 25 |
| Pickaxe | 17 | Mace | 33 |
| Trident | 18 | | |

Iron sword damage by charge: 20 % 1.4, 36 % 1.8, 52 % 2.5, 68 % 3.4, 84 % 4.6, 92 % 5.3, 100 % 6.0. Early clicks are punished more than in proportion.

| Attack on an unarmoured mob | Damage | Pushed (blocks) | Sound / picture |
|---|---|---|---|
| Fist | 1 | 1.99 | dull thud |
| Sword, standing | 6, neighbour 1 | 1.99 | sweep sound and one arc |
| Sword while falling | 9 (×1.5) | 1.99 | own sound, 24 sparks |
| Sword while sprinting | 6 | **3.62** | own sound |
| Iron axe / while falling | 9 / 13.5 | 1.99 | thud / 34 sparks |
| Pickaxe / mace, standing | 4 / 6 | 1.99 | |

- A sprint hit throws the mob up to 1.15 high; it lands after 10 t and stops 4 to 6 t later. Most of the travel is in the first 5 t. The push is the same for a fist and a mace.
- The mob turns red for 10 t [GK for the colour, M for the time] . Ten clicks in 1.5 s did the damage of one: two more landed with a "no damage" sound, then the mob was out of reach.
- **No hit pause and no camera shake for the attacker.** The sprint hit dropped the sprint for one tick but not the speed.
- Being hit: thrown back about 2 blocks and up to 0.96 off the floor, landing after 10 t, view tilts by up to 14° for 0.35 s in the direction of the blow.
- Bow: draws in 20 t, field of view shrinks along with it. Eating: hand to the mouth in 0.2 s, bite sound every 4 t, 32 t in all.

## 3. Mining and building
### Ticks to break a block [M] (20 t = 1 s, "x" = drops nothing)

| Block | Hand | Wood | Stone | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|
| Dirt / sand (shovel) | 15 | 8 | 4 | 3 | 2 | 2 |
| Grass, gravel, clay (shovel) | 18 | 9 | | 3 | | |
| Log, planks (axe) | 61 | 30 | 15 | 10 | 8 | 7 |
| Workbench, chest (axe) | 76 | | | 13 | | |
| Stone (pickaxe) | 151 x | 23 | 12 | 8 | 6 | 5 |
| Cobblestone (pickaxe) | 201 x | 30 | 15 | 10 | 8 | |
| Deepslate (pickaxe) | | 45 | 23 | 15 | 12 | |
| Sandstone (pickaxe) | 81 x | 13 | | 4 | | |
| Coal ore | | 45 | 23 | 15 | | |
| Iron ore | | 151 x | 23 | 15 | | |
| Diamond ore | | | 76 x | 15 | 12 | |
| Furnace | 350 x | 53 | | 18 | | |
| Iron block | | | 38 | 25 | | |
| Obsidian | | | | 834 x | 188 | 167 |
| Anvil | 501 x | 76 | | | | |

Others: copper pickaxe on stone 9, gold 4. Leaves 6 by hand, 1 with shears. Glass and glowstone 9, wool 24 (shears 5), ice 15, torch 1, cobweb 401 by hand and 8 with a sword.

The first tool is the biggest jump: 6.5 times faster on stone, and the block starts to drop something. Every later tier is worth 1.3 to 2 times.

### Rhythm of one block [M] (stone, wooden pickaxe)
- Hit sound at 0, 4, 8, 12 … t: quarter volume, half pitch. One chip per tick flies off the face being hit.
- Ten crack stages, one every 2 to 3 t, evenly over the time.
- Break: the same material four times louder and higher, and **64 chips in one tick**. The burst is what sells the block coming apart.
- **Pause of 6 t before the next block** while the button is held. Stone with an iron pickaxe: 8 t dig + 6 t pause = 14 t each. Dirt with a diamond shovel: 2 + 6 = 8 t each, so the pause is most of the time. In creative: one block each 6 t.
- Letting go resets the cracks at once. The pause is not reset by letting go.

### Drops, pick-up, placing [M]
- The item pops out near the middle of the block, rises about 0.23 in 3 t, drifts 0.1 to 0.2 in a random direction, and from a block at eye height is on the ground after about 14 t. It can be picked up after 10 t; if the player stands near it is taken in mid-air with a soft "pop" of random pitch.
- Thrown items leave at about 6 blocks/s, land after 11 t about 3 blocks away, and cannot be taken back for 2 s.
- Placing with the button held: the first at once, then one **every 4 t**. Clicking places one per tick. Place sound at full volume, no particles, no settling.
- Towering up (jump and place held): one block every 10 t. Bridging backwards while sneaking: one block every 16 to 20 t.

## 4. Falling and support
### Falling blocks [M]

- **Fall:** sand, red sand, gravel, concrete powder, anvil, suspicious sand, dragon egg, hanging dripstone, and scaffolding without support. **Stay in the air:** dirt, snow block, wood, stone and everything else.
- Trigger: a change in a block next to it. Delay **2 t** (dragon egg 5 t).
- Speed: about half the pull a player feels. After 5 / 10 / 15 / 20 t it has dropped 0.8 / 2.5 / 4.9 / 8.1 blocks; 10 blocks take 23 t (1.15 s) and end at 14.6 blocks/s. A player falls 10 blocks in about 15 t.
- **Column of 8:** the blocks leave one after another, 2 t apart from the bottom up. They fall as a stretched string and land in the same beat. This is the best looking part.
- **Sheet:** a 9×9 floating layer that was placed without updates hung still until one block was removed. The hole then spread outwards: 81 → 68 → 40 → 12 → 0 in 16 t.
- Water does not slow it at all (10 blocks of water: same curve). In a cobweb it creeps.
- Mining the bottom of a gravel or sand column: the next one is in the hole **7 t** after each break (2 t wait + 5 t fall).

| Falls onto | Result [M] |
|---|---|
| Full block, upper slab, fence, leaves, glass, ladder, scaffolding | becomes a block on top |
| Torch, lower slab, carpet, rail, chest, farmland, soul sand, trapdoor | breaks into an item; the thing below survives |
| Grass tuft, thin snow, water | takes its place |
| Concrete powder into water | sets hard at the surface at once |
| Suspicious sand on the floor | is lost |

Lava was not measured cleanly (water had reached it). [GK] the block takes the place of the lava.

- One torch under a column of 8 gravel turned all 8 into items.
- Damage to a mob below: sand **0**. Anvil 8 / 12 / 24 / 40 for drops of 5 / 7 / 12 / 27, and it gets chipped. Dripstone 36 for a drop of 7, and it breaks.
- Buried up to the head by sand: 1 damage, then the player is pushed out sideways to the next free cell within about 10 t.
- Standing on sand that starts to fall: player and block fall apart, full fall damage.
- Landing: an anvil has a sound. **Sand made no landing sound and no camera shake.** It just turns into a block. Dust was not counted.

### Sand made by the world [M]
Two overlapping scans in one mountain area (up to 161×161 blocks, loaded chunks only, height 30 to 120) found 137 and 109 sand or gravel blocks with **air below, hanging**. They stay so until something next to them changes. Taking the stone above one three-high gravel vein dropped only that vein. So caves can have a loose ceiling that no one can see is loose.

### Needs support [M]
- Pops off as an item within 3 t when the block below goes: torch, sapling, rail, door, lantern, carpet, crops (seeds), redstone, cactus, sugar cane, pressure plate, sign, bell. Lost with no item: thin snow, grass tuft, cake.
- Stays in the air: chest, stairs, bed, campfire, flower pot.
- Scaffolding: carries 6 blocks sideways from its column, the 7th fell.
- Leaves without a trunk: 73 left → 47 after 40 s, 29 after 80 s, 13 after 140 s, 4 after 200 s. One by one at random. Dropped 3 saplings and 2 sticks.

### Builders
Helps: only a few materials fall; plain blocks never do. Water, slabs and torches as tools against falling sand. Sneaking keeps you on the edge. Towering and scaffolding. A block shows its result at once.

Annoys: gravel that drops into the hole you just dug, over and over. A door or a row of rails that pops off because of one block below. Floating tree tops for minutes. Sand cannot make a ceiling, and nothing warns you before it falls.

## 5. From empty hands to diamond
The bot really dug, crafted, placed and smelted everything. **Travel and searching were skipped by teleporting**, night and monsters were off, and the path ran in two halves (the second was given what the first had made). Real players need far longer [GK]. Bot time includes about 2 s of waiting per block and a few failed digs.

| Step | Bot time [M] | Opens |
|---|---|---|
| 7 logs by hand | 55 s (3 s of digging each) | everything |
| Planks, sticks, workbench | 12 s | 3×3 crafting |
| Wooden pickaxe | 4 s | stone, coal |
| 14 cobblestone | 59 s | |
| Stone pickaxe, stone sword | 5 s | iron |
| Furnace (8 cobblestone) | 3 s | metal, glass, cooked food |
| 2 coal, 3 iron ore, 4 torches | 38 s | light |
| 3 iron ingots | 30 s (**10 s each**) | |
| Iron pickaxe | 4 s | diamond |
| 3 diamonds, diamond pickaxe | 21 s | obsidian |

What a player normally reaches for, in order [GK]:

1. **Minutes 0 to 10:** logs, planks, sticks, workbench, wooden then stone pickaxe, axe, shovel, sword. Coal, torches. Meat, apples.
2. **First night:** door, chest, furnace, bed (wool). Cobblestone, planks, glass, ladders, slabs and stairs.
3. **First hours:** iron pickaxe, bucket, shield, iron armour, shears, hoe and wheat for bread, bow and arrows, boat, fences and gates, signs, lantern.
4. **Later:** diamond tools and armour, enchanting, anvil, rails, hoppers, pistons, brewing.

What our game has, from `Items.java` and `Block.java` at the time of writing (both are being extended right now):

- **Has:** planks, chest, coal, iron ingot and plate, machines, belts, funnels, TNT, fluids. Wood, stone and iron pickaxe, axe, shovel, sword and hammer have just been added.
- **Lacks, most needed first:** a **torch or any light a player can make**, furnace and workbench as blocks (or a machine that does the job early), food and a reason to eat, door, ladder, bed or other spawn point, glass, bucket, armour and shield, bow, hoe and crops, fence and gate, gravel, clay and brick, sign, lantern, and a tier above iron.

## What makes it feel heavy
1. **Time before result.** Blocks take 0.4 to 3 s and show ten steps of damage.
2. **One beat for everything.** Swing, hit sound and placing all repeat every 4 t. Steps, bob and speed share one distance.
3. **A pause after success.** 6 t of nothing after each break turns digging into strokes, not a laser.
4. **Quiet hits, loud break.** Quarter volume and one chip per tick, then full volume and 64 chips.
5. **The hand lags** behind turning, sinks after a blow and comes back late with heavy weapons.
6. **Gravity with a hang.** A strong pull (0.6 s for a jump), and speed that grows for seconds.
7. **Slow surfaces.** Ice, water, webs and soul sand change the time to respond, not just the speed.
8. **Falling columns** that leave one by one.

## Where it feels weightless and we could do better
1. Landing: nothing below 4 blocks, no camera give at any height.
2. Every tool swings in the same 0.3 s with no wind-up and no stop on contact. A mace moves like a stick.
3. No hit pause, and the push is the same for fist and mace.
4. The swing snaps back during mining. It looks like a flicker, not a stroke.
5. Particles, sound and swing are on separate clocks: a chip flies each tick, even when the tool is up.
6. Sand lands without sound or damage, and does not slow in water.
7. No warning before a ceiling falls.
8. Placing has no motion of its own: the block is simply there.
9. A broken block is gone in one frame, whatever it is made of.

## Recommendations for our game, most valuable first
Rules for all: the server decides at 20 ticks per second; the client draws from time in seconds, never from frames. Use `1 - exp(-dt / T)` for easing. Every camera effect needs one strength setting (0 to 100 %), and must never move the aim point.

1. **Digging takes time and has strokes.** We break one block per 0.22 s today, whatever it is. Aim for hand / wood / stone / iron: dirt 0.7 / 0.4 / 0.25 / 0.15 s, wood 3 / 1.5 / 0.75 / 0.5 s, stone 7 / 1.2 / 0.6 / 0.4 s. Ten crack stages of our own art. Pause of 0.25 s after a break, 0.12 s for soft blocks so that clearing dirt does not drag.
2. **One stroke = one event.** At the moment of contact, together: sound, 5 to 8 chips from the hit point, crack step, 0.02 blocks of recoil in the hand. Nothing between strokes. Break: 40 to 60 chips and a sound 3 to 4 times louder, pitch random by ±8 %.
3. **Swings by weight**, with wind-up, strike, stop and return:

   | Tool | Wind-up | Strike | Stop on contact | Return | Total |
   |---|---|---|---|---|---|
   | Hand, sword | 40 ms | 70 ms | 30 ms | 160 ms | 0.30 s |
   | Shovel | 60 | 90 | 40 | 180 | 0.37 s |
   | Pickaxe, axe | 90 | 80 | 60 | 220 | 0.45 s |
   | Hammer | 160 | 90 | 90 | 310 | 0.65 s |

   When held, blend from the return into the next wind-up, never snap. Only the hand stops, not the world. Send the hit to the server at contact.
4. **Landing.** Dip the view by `min(0.25, 0.012 × speed)` blocks: down in 60 ms, up in 200 ms. Soft step sound from any drop above 0.5 blocks, thud and dust from 2.5. Damage from above 3.5 blocks, about 1 per block. Hay, water and slime soften it.
5. **Falling blocks with a body.** Wait 2 ticks, then fall one after the other from below, 2 ticks apart. Pull 20 blocks/s² (theirs is about 16, our player's is 26), top speed 40, a third of that in water. On landing: material sound by speed, 12 to 20 dust chips, shake up to 0.03 within 6 blocks. Damage for sand and gravel from a drop of 3: 1 per block, at most 6. Push a buried player out sideways within 0.5 s.
6. **A warning before the ceiling comes down.** Loose blocks over a cave drop dust now and then (1 in 5 s within 12 blocks) and creak when the block next to them is hit. When something breaks loose, 0.3 to 0.5 s of trickling first if more than 6 blocks will go.
7. **Keep builders safe.** Only loose materials fall: sand, gravel, ash, snow, rubble. Never anything crafted, and never stone or wood. A ghost preview tints red when the block would fall. Blocks laid by a player next to a solid neighbour can stay when the player asks for it (a "bind" item or mortar). A cap per tick on moving blocks; the rest wait their turn.
8. **World generation:** check loose layers once per chunk. Over a cave, turn the lowest loose block into its solid form (sandstone, packed gravel) in 9 of 10 places, leave 1 of 10 as a trap with a visible dust sign.
9. **Hand lag and bob.** Hand follows the view with T = 80 ms, at most 12°. Bob by distance: one footfall per 1.7 blocks walking and 2.1 running, down 0.05, sideways 0.03 (half of theirs), fade 0.25 s. Step sound at the lowest point.
10. **Movement values.** Our ground response (95 % in 0.2 s) matches theirs, keep it. Our jump (8.6 with a pull of 26) rises 1.42 and lasts 0.66 s, against 1.25 and 0.60 s: use 28 and 8.4 for 1.26 and 0.60 s if jumps should feel firmer. Our run (7.0) already equals their sprint-jumping, so jumping must not add speed. Widen the view by 6 to 8° when running, over 0.3 s. Ease out of a run over 0.25 blocks.
11. **Surfaces:** ice T = 0.45 s, mud and deep snow 60 % speed, slime bounce 60 % of the height, web 12 %.
12. **Hits.** Push by weight: hand 1, sword 2, axe 2.5, hammer 4 blocks, +60 % when running. Stop of 40 to 90 ms in the hand and the victim's pose, not in the world. A click before 80 % recharge does at most half. Show the recharge through the rising hand.
13. **Placing:** first at once, then every 0.2 s while held. The hand pushes forward for 80 ms; the block draws from 92 % to 100 % size in 80 ms with 4 to 6 dust chips. It is solid at once on the server.
14. **Drops:** pop up about 0.25, land after 0.6 s, can be taken after 0.4 s, and fly to the player in 0.15 s with a soft sound of varied pitch.
15. **Things that need support** fall as an item in 2 ticks. Doors, rails and lamps should also hold on to a side neighbour before they drop. Leaves without a trunk go within 20 to 30 s, from the outside in, with drifting leaves.
16. **First hour:** build torch, furnace, door, ladder, bed and simple food before more machines, then bucket, glass and armour. Smelting 10 s per piece is a good early brake that machines can beat.

## Limits of these notes
- Judged from numbers and still pictures. No one listened to the sounds; their names, volumes, pitches and times were logged.
- Not measured: falling into lava, a trident throw, riding, elytra, mace smash from a height, other players, and the pick-up flight on the client.
- Only one version (26.1.2) was run.
