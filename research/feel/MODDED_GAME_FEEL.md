# What mods add to the weight and feel of Minecraft

Companion to `BASE_GAME_FEEL.md`, same method: a scripted player with normal inputs, off-screen, logged every tick (20 per second) and every frame. Small groups of mods from the packs on this computer were run, with the packs' own settings unless noted.

- **[M]** measured in our runs. **[R]** read from settings or data files, not run. **[J]** judged from numbers and still pictures. Recommendations are our own design.
- No code, textures, models or sounds were taken. `t` = tick = 50 ms. Distances in blocks, damage of 20. Mostly one clean run per value, so ±1 t.
- Nobody heard the sounds or felt the controls. Names, volumes, pitches and times were logged.

## 1. What was run
| Group | From pack | Mods and versions | Ran |
|---|---|---|---|
| Combat | Arkane Enderverse (1.21.1) | Better Combat 2.4.0, Simply Swords 1.70.2, CutThrough 21.1.0 | yes |
| Digging, instant trees | same | FallingTree 1.21.1.11, Fast Leaf Decay 35, Gravel Miner 21.1.3, Just Hammers 21.1.4, FTB Ultimine 2101.1.15, a paxel mod 0.1.3 | yes |
| Movement | Create: New World (1.21.1) | ParCool 4.0.2.0, Particular 1.6.1, Snow Real Magic 12.2.7, Sound Physics Remastered 1.5.2, AmbientSounds 6.3.11 | yes |
| Building, shapes | same | Quark 4.1-488, Copycats+ 3.0.11, Create 6.0.10, Chipped 4.0.2, Sawmill 1.8.0, Construction Sticks 1.5.0, Bridging Mod 2.6.2, Building Gadgets 2 1.3.9 | mostly |
| Moving blocks | same | Sable 2.0.6, Create Aeronautics 1.3.3 | yes |
| Dungeons | Arkane Enderverse, Crushing Spirits | YUNG's Better Dungeons 5.1.4 and Mineshafts 5.1.1, Dungeon Crawl 2.3.17, Dungeons and Taverns, Lootr 1.11.38 | yes |
| Falling trees | creative intrustions (26.1.2) | Vanilla Timber 2.4.36, Treemendous 0.1.0 | yes |
| Tools from parts | same | Hephaestus and Hephaestus Tools 1.1.0 | yes |
| Rolls, stealth, fire | Vampires Strike Back (1.20.1) | | read only |

Better Combat and FallingTree are in almost every pack here (19 and 18 of them). That is the best sign of what these players miss in the base game: **weapons that differ, and trees that come down.**

## 2. Fighting
### Weapons one by one [M]
The base game hits at 0 t with every weapon and pushes 1.99 with all of them.

| Weapon | Hit after click (t) | Time between hits (t) | Damage | Push |
|---|---|---|---|---|
| Stick, pickaxe (left as in the base game) | 0–1 | 5 / 17 | 1 / 4 | 1.99 |
| Sai | 2 | 8 | 3 | 0.84 |
| Rapier | 2 | 9 | 4.5 | 1.08 |
| Katana, twinblade | 3 | 10 | 4.8 | 1.31 |
| Sword, longsword | 3 | 12.5 | 6 | 1.99 |
| Axe | 3 | 22 | 9 | 1.99 |
| Mace | 2 | 33 | 6 | 1.99 |
| Spear, scythe | 4 | 15 | 6 / 7 | 1.99 |
| Claymore, halberd | 4 | 17 | 6 / 9 | 1.99 |
| Trident | 5 | 18 | 9 | 1.99 |
| Greataxe | 6 | 22 | 9 | 1.98 |
| Greathammer | 6 | 25 | 10 | 1.98 |

- This pack halves the wind-ups [R]. The mod's own values are about twice as long.
- Push only goes **down** for fast weapons. The greathammer pushes no further than a sword: the weakest point of the set.
- A part-built mace from Hephaestus hit at once, like the base game: material and shape changed only numbers, not motion.

### Combos with the button held, three targets [M]
| Weapon | Pattern (damage per target × targets) | Beat (t) |
|---|---|---|
| Sword | 4.5×3, 4.5×3, thrust 6×1 | 13 |
| Rapier | 3.25×3, 5.5×1 | 9 |
| Katana | 3.3×3, 7.2, 7.2, 3.3×3 | 11 |
| Claymore | 4×3, 6×3, 10×1 | 17 |
| Axe / mace | 6.75×3 / 6×1, always the same | 22 / 34 |
| Greataxe | 6.75×3, 10.35×3, plus bleeding | 23 |
| Greathammer | 7.5×3, 7.5×3, 12.5×3 | 25 |

- Each target took 75 % of the damage when three were hit, 62.5 % with four.
- Reach against a sword: dagger −0.5, scythe +0.5, halberd +0.75, spear +1. Arc: spear and hammer a straight box, sword 120°, claymore 150°, greataxe 180° then all round [R].
- With normal mobs the first swing threw the group out of reach, and held swings then cut air until they came back. **Push breaks combos** unless only the last blow has the big push.

### The swing itself [M]
| | Pull back | Strike | After the hit |
|---|---|---|---|
| Rapier | 0–50 ms | to 120 ms | at rest by 450–600 ms |
| Sword | 0–80 ms | 100–170 ms | follow-through to 270 ms, pose held to 540 ms |
| Greathammer | 0–220 ms, slowing at the top | 216–283 ms | stays about 100 ms, follow-through to 600 ms, still out at 1.08 s |

- **Walking slows while attacking:** from 4.32 to about 2.2 blocks/s as a smooth curve. Back to normal after 8 t (sai), 14 t (sword), 22 t (axe), 25 t (greathammer), 33 t (mace).
- **No hit pause and no camera movement at all**, with any weapon. The weight comes from wind-up, slowdown and the long follow-through.
- The recharge starts at the hit, not at the click. Each weapon class has its own swing sound.
- CutThrough: a swing through tall grass hit the mob behind it for 6 and left the grass. Behind glass the mob took 0 and the glass stayed.
- In the pictures the hammer leaves the screen in the wind-up and then floats at the side for a second, with no arms drawn. Looks broken in first person [J].

Read only [R] (1.20.1 pack): a combat roll lasts 8 t, cannot be hurt during it, 5 s wait. A backstab within 100° gives +5 and ×1.25. Armour makes noise by material, and mobs see you from 16 blocks when you do not sneak.

## 3. Digging and trees
### Large tools [M]
| Tool | Result | Time | Note |
|---|---|---|---|
| Iron hammer | 3×3 stone | 8 t | same as **one** block with a pickaxe |
| Iron impact hammer | 3×3×3 | 8 t | 27 for the price of 1 |
| Sledge hammer from parts | 3×3 | 5 t (its pickaxe: 4) | the honest one: 25 % slower |
| Excavator from parts | 3×3 dirt | 2 t | |
| Ultimine, key held | 128 stone | 8 t | no hunger, no wait |
| Paxel | any | as the right tool | takes away the choice of tool |

- The 3×3 hammer showed the outline of **one** block only, and 9 blocks gave the dust of one (71 chips). Nine times the result, one block's worth of feedback.
- Ultimine draws the outline before the first hit and writes "Mining 128 blocks". Shape changes with a key plus the wheel. Good preview, no weight at all.
- Sneaking always means "just this one block". All these mods share that rule, so players expect it.
- Gravel Miner: a column of 8 went in 8 t instead of dropping into the hole seven times. It cures the main annoyance noted for the base game.

### Three ways to bring down a tree [M]
| | FallingTree (18 packs) | Vanilla Timber | Timber, chop mode |
|---|---|---|---|
| Oak, 4–10 logs, iron axe | 10 t | 10 t cut + 21 t fall | 105 t + fall |
| Spruce, 12 logs | | same | 116 t |
| Dark oak, 39–54 logs | 10 t | 10 + 21 t | 296 t |
| Big spruce, 100 logs, diamond | **8 t (0.4 s)** | 8 + 28 t | 307 t |
| By hand | 61 t, whole tree | one log only | not felled in 400 t |
| Fall | none, all gone in one tick | tips over and slams | same |
| Axe wear | 1 in all | 1 per log | 1 per chop |

One small fancy oak fell after a single cut in chop mode; the reason was not found.

**The tipping tree is the best weight effect seen in any mod here:**

| Time after the cut | What happens |
|---|---|
| 0 | loud crack, low pitch, one chip of trunk falls off |
| 0.15 s | creak like an old door; the tree starts to lean, slowly |
| 0.45 s | second, deeper crack and a groan |
| 0.8 s | rush of air |
| 1.05 s (big spruce 1.4 s) | slam: three layers of sound at 1.2 to 1.6 volume and half pitch, 25 to 80 dust puffs, leaves burst |
| +0.35 s, +0.6 s | two small bounces, quieter and higher each time |
| +0.6 to 1.5 s | trunk breaks up piece by piece, one pop per log, **pitch rising** each time |

- The trunk hit a husk for 3.9 and threw it about 2 blocks. Small and large trees fall almost equally fast, so the 100-log spruce looks too light [J]. The camera did not move at the slam.
- Chop count grows with the logarithm of the tree size [R]: 10 logs cost about 7 chops, 54 about 19. A big tree is more work, but far less than log by log (296 t against about 860).
- When a tree is not felled, a short line of text says why [R]. Trunks set by players are protected [R].
- Leaves with Fast Leaf Decay: gone in 20–30 t instead of over 200 s.
- Right-clicking a log with an axe still strips it at once. This misclick survives in every pack.

## 4. Moving, falling, landing [M]
| Fall (blocks) | 4 | 6 | 8 | 12 | 16 |
|---|---|---|---|---|---|
| Damage, plain | 1 | 3 | 5 | 9 | 13 |
| With a roll (key held at landing) | 0 | 0 | 3 | 5 | 8 |

- The roll replaces the dead stop with 10 t at 5.5 blocks/s and a sound that grows with the height. **A skill that softens a fall is worth more than softer falls** [J].
- Dodge: 4.4 blocks/s for 12 t, 2.6 blocks. That is walking speed: only the body animation and sound sell it.
- Wall jump: pushes off at 6.0 blocks/s and adds 1.1 of height. Ledge: hangs by the hands with the feet 0.98 below, then pulls up 2.1 blocks in about 8 t.
- Slide fired only as a crawl (eyes at 0.40, 1.3 blocks/s). A clean wall run was not reached. The pack locks these moves behind learning; the lock was switched off in our copy.
- **Landing is as in the base game:** same dust, no dip of the view. No mod in the group fixes it.
- Explosion shake: ±0.6° at 4 blocks, ±0.4° at 8, ±0.2° at 12, none at 16, about 0.4 s long. Anvils and sand: no shake.
- Snow in layers: a 9-block fall cost 4 instead of 6. Layers fall and land with a sound.
- Echo by room [R]: hard stone and metal reflect, grass, moss and wool swallow; walls between you and the sound muffle it. Needed for caves, but we could not hear it.

## 5. Blocks as loose bodies (Sable) [M]
- A lump drops with a pull of about 10.5 blocks/s². Ten blocks take 28 t, against 23 t for sand and 15 t for a player. **It floats down.** Mass made no difference: stone 54, planks 13.5, same curve.
- Landing: no bounce, two very quiet sounds (0.08 of full), a puff of 18 chips. A 27-block stone cube landed on a cow without hurting it.
- A nine-long beam on a post, off centre: 3° after 5 t, 10° after 9, 21° after 13, 36° after 17, touches down at 41° after about 1 s. Starting slowly and speeding up is what makes it look heavy.
- A tree given a push went over in 21 t, then rolled for another second on its crown. More believable than a scripted fall, but it does not come to rest cleanly.
- A wall broken into 35 loose blocks simply stayed up, still. "Loose" alone is no collapse; something must push.
- Walking into a loose stone block did not move it. A punch moved it 0.2, then 0.1.

## 6. Building and shaping
### How a player picks a shape
| Way | Steps | Misclick risk | Seen |
|---|---|---|---|
| Craft each shape | grid, menu | none, but the bag fills with halves | base |
| Saw or stonecutter | walk there, pick a picture | none | [M] saw, log: 12 pictures visible, more below |
| Chipped tables | walk there, search box, large preview | none, but hundreds of variants to scroll | [M] opens |
| **Shape wheel (Quark)** | hold a key, move the mouse, let go | low: the shape is chosen before placing | [M] |
| Hammer on a placed block (Quark) | click with a tool | only while the hammer is held | [M] |
| Aim decides (Copycats) | click near a corner or edge | high, no preview | [M] |
| Tool on a block (axe strips, shovel makes a path) | right click | **highest**: same tool and button as normal work | [M] |

**The wheel is the answer to the stairs problem.** Measured with the feature switched on in our copy; the pack ships it off.
- Hold the key: a wheel of seven wedges for planks (block, slab, stairs, fence, gate, vertical slab, one empty). It opens in the same tick. The current shape is green, the one under the mouse blue. Letting go chooses.
- The bag keeps **one stack of plain blocks**. Placing uses one block, whatever the shape.
- The hand shows the shape, and a small "block → shape" sign stands under the crosshair.
- The same key and wheel feed the hammer: one click turned a placed plank block and a stone block into stairs. Dirt, which has no shapes, did nothing.
- **Trap:** the choice stays on when you change to another material. Stone went down as stairs because planks had been stairs. The sign was there, but it is small.
- The settings warn that turning dropped shapes back into blocks lets players make items from nothing [R].

### Placing [M]
- Quark's vertical slab always lay flat against the clicked face, wherever we aimed (5 points). Simple and never wrong. Copycat slab: the same at 3 points.
- Copycat bytes (eighths of a block): the aimed corner gets the piece. Aiming at the middle still picks a corner, and the outline shows the block behind, not the corner. Pure guesswork.
- Copycat pieces take any material by clicking with it. The wrench gives the material back first, and sneak + wrench gives the piece back into the bag. **Nothing lost, always reversible.** Layers grow by one per click.
- Create's wrench did not turn vanilla stairs in our two tries.
- Construction stick: outlines every block before the click, then places 9 / 27 / 45 at once (copper / iron / diamond, 45 filled our wall), taken from the bag. Our undo attempt (sneak + click) did nothing: its undo key has no default binding, which is itself a fault.
- Bridging, place button held: 22 blocks in 100 t walking and 28 sprinting, so **bridging at full running speed**. The base game needs 16–20 t per block, sneaking backwards. The crosshair changes when it would work.

### What annoys builders [J, from the above]
1. A work tool that changes a block on right click.
2. A mode that stays on with only a small sign.
3. Placement by aim without a ghost picture.
4. Undo that exists but has no key.
5. Tables with hundreds of variants and no groups.
6. Bags full of single slabs and stairs.

## 7. Dungeons and loot [M]
Reached by teleport, not on foot. The player stood beside a chest for 20 s with an iron sword, then opened it.

| Place | Size (blocks) | Spawners | Chests, barrels | First monster near |
|---|---|---|---|---|
| Small dungeon | 9×7×11 | 1 | 6 | 2 s |
| Skeleton dungeon | 31×13×31 | 4 | 26 | 2 s |
| Spider dungeon | 64×54×72 | 4 | 4 | none in 15 s |
| Zombie dungeon | 96×26×104 | 18 | 29 | 2 s |
| Mineshaft | 123 × 147 wide | 1 | 3 | none within 24 blocks in 17 s |
| Dungeon Crawl, several floors | 161 × 112 wide | 72 | 92 | 2 s |

Large boxes also cut through caves and neighbouring places, so their counts are upper limits.

- A chest held 11 to 20 small stacks, mostly bone meal, redstone, string and seeds. The best of six: one diamond and two emeralds. **Loot is wide and thin** [J].
- Dungeon Crawl has one loot list per depth (five), plus food, supply, treasure and secret room lists [R]. Going deeper has a reason.
- Lootr gives each player their own contents in the same chest, marked in gold until opened. Fair on a server, and a clear "not yet looted" sign.
- Themes are clear at a glance: cobwebs and a pit, graves and lanterns, sandstone halls. Broken walls and rubble do more than any new block [J].
- Spawners next to the chest give a fight at once but never a pause. No warning sound or build-up was seen.

## 8. What feels heavy, what does not
| Heavy | Weightless |
|---|---|
| Tipping tree: creak, lean, slam, bounces | 100 logs vanish in 0.4 s |
| Wind-up of 0.3 s and half walking speed with a hammer | No hit pause; hammer pushes like a sword |
| Follow-through that is held | 27 blocks with the dust of one |
| Beam that starts slowly and speeds up | Lumps that fall slower than sand, land silently, hurt nobody |
| Roll after a fall, louder with height | Landing without a roll: still nothing |
| Chop count that grows with the tree | Dodge at walking speed |

## 9. Recommendations for our game, most valuable first
1. **A separate shaping tool, and no other tool ever reshapes a block.** Hand, pickaxe, axe and shovel only dig, hit or place.
   - Hold a key: wheel with at most 8 wedges, open within 50 ms, chosen on release. A quick tap swaps between the last two shapes.
   - A ghost at the target shows the exact result, turned the way it will be. Left click changes the block, right click turns it, the wheel of the mouse steps through the shapes.
   - Allow only blocks that have shapes; anything else gives a dull tap and no change.
   - Changing one block takes 0.15 s with a chip sound; held, one block each 0.2 s along a line.
2. **Shape mode when placing: safe by default.** Remember the shape **per material**, not for the whole hand. Fall back to full blocks on a new material. Show the shape in the hand and as a ghost, not only as a sign. One stack of plain blocks in the bag.
3. **Always reversible.** Undo on a bound key from the first minute. Within 30 s or 32 actions the original item comes back in full. After that, a shaped block drops its own shape, and shapes never convert into more material than went in.
4. **Trees that fall.** Chops = 1 + 10 × ln(1 + (logs − 1) / 10), each chop a visible notch. Then crack, 0.3 s of creaking, fall over 1.0 s for 6 logs, 1.6 s for 15 high, 2.4 s for 30 high. Slam with dust along the trunk, two bounces, shake up to 0.4° within 12 blocks. 4 damage and 3 blocks of push under the trunk. It falls away from the player.
5. **Logs stay as a trunk on the ground** that is cut up in a few strokes (or carried whole), with one pop per log in rising pitch. Sneaking cuts one log. Never fell player-built wood; say in one line why a tree does not fall.
6. **Weapons by weight, wind-up and all:**

   | | Wind-up | Beat | Push | Walking speed | Stop on contact |
   |---|---|---|---|---|---|
   | Dagger | 0.08 s | 0.4 s | 0.8 | 90 % | 20 ms |
   | Sword | 0.12 | 0.6 | 1.5, third blow 2.5 | 70 % | 35 ms |
   | Axe | 0.18 | 0.9 | 2.0 | 60 % | 60 ms |
   | Spear | 0.18 | 0.8 | 1.8 | 65 % | 35 ms |
   | Hammer | 0.30 | 1.25 | 4.0, all in the arc | 45 % | 90 ms |

   These replace the shorter wind-ups in the base notes for fighting only; digging keeps those. Slow down and recover as a smooth curve. The recharge counts from the hit. Keep hand and tool on screen all the time.
7. **Combos of three:** two light blows with half push, then the finisher with full push and 1.4 to 1.6 times the damage. Extra targets take 75 %. Swings pass through grass and plants, never through walls.
8. **Large tools pay in time.** 3×3 takes 3 times as long as one block with the same material, not once. Outline all nine before the hit. Dust and sound grow with the number (3 to 4 times, not 9), and blocks go from the middle outwards over 0.15 s.
9. **Loose bodies must fall like everything else:** pull 20 to 26, not 10. Landing sound and dust by mass, damage from mass × speed, shake of the view for heavy lumps. Tip slowly first. Freeze into normal blocks after 1 s of rest. Loose walls need a push or a missing foot to come down.
10. **Landing:** dip the view at every fall over 1 block (values in the base notes), since no mod does. Add a roll: crouch within 0.25 s before landing takes off 3 to 5 damage and keeps 5 blocks/s for 0.5 s.
11. **Building fast without tricks:** let the place button bridge forward at walking speed (4.3 blocks/s) with a ghost and a changed crosshair, full reach, no sneaking. A line and wall mode of 9, later 27, with all outlines shown before the click.
12. **Dungeons:** one fight every 20 to 30 s, not beside each chest. A sign first (sound, bones, light) 5 to 10 blocks before danger. A chest holds 3 to 6 stacks, one of them worth the trip. Loot lists by depth, one secret room each, contents per player, and a mark for unopened chests.
13. **Loose columns:** digging the foot of a gravel column brings the rest down as rubble at once, picked up in one go.
14. **Climbing:** hang on ledges up to 2 blocks above the feet and pull up in 0.4 s. Good for ruins. Leave wall runs out.
15. **Sound by room:** three presets (open, room, cave) for echo, and a muffle filter behind walls. Cheaper than tracing rays, most of the effect [J].

## 10. Limits
- Not run: anything for 1.20.1 (roll, stealth, spreading fire, parry shields, launching shovels). These are read only.
- Not measured: Building Gadgets' menu (did not open), choosing a variant in a Chipped table, undo of the construction stick, clean slide and wall run, sounds by ear, picture quality in motion, other players, long play.
- Dungeons were visited by teleport for 20 s each. Pacing between rooms is judged from size and counts. The spider chest did not open (view blocked).
- The parts-tool numbers come from one sample tool each, material not noted. Compare them only with each other.
- Changed settings in our copy only: Quark's wheel and hammer on, ParCool's learning lock off, Timber's chop mode on for its run. In the combo runs targets could not be pushed.
- No results of another agent's reading of the mods were in this folder at the time of writing, so nothing was checked against them.
