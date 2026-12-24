# Weight and feel of an open block game, measured

Marks: **[M]** measured by me, **[R]** read (source given), **[G]** general knowledge, **[J]** my judgement. One unit = one block; times in seconds.

**What ran.** Luanti 5.6.1 (still packaged as `minetest`) with Minetest Game, both from Ubuntu 24.04's package manager.
**What did not.** VoxeLibre: it is not in the package manager, and this machine's network rules refuse its two download sites. Nothing below describes VoxeLibre. Minetest Game has no sprint, hunger or automatic stair corners.

## The seven findings that matter most
1. **Sand falls at half the player's gravity.** Sand 9.8, player 19.6 blocks/s² [M]. Jump off a ledge beside it and you overtake it. This is the biggest reason sand feels like foam.
2. **Tall sand columns come undone like a zip.** Ten sand blocks falling six blocks should all land after about 1.1 s; the last one was still in the air at 3.0 s [M].
3. **Nothing reacts to a landing below a six-block fall.** No camera dip at 1 to 5 blocks [M]. Everyday jumps end in silence for the eyes.
4. **Air control is two thirds as strong as ground control.** Let go of the key in mid-jump and you stop dead in 0.2 s, still a metre up [M]. No momentum, so no weight.
5. **Walking down stairs is a series of small falls.** The player was airborne 80 % of the way down, landing on every second half-step [M].
6. **The arm swings every 0.29 s whatever you hold or hit** [M], so the break never lands on a blow.
7. **Our own jump depends on the frame rate**: 1.44 blocks high at 240 fps, 1.49 at 60, 1.57 at 30, 1.71 at 15 [M]. By those heights it clears a 1.5-block ledge below about 55 fps and not above. Worth fixing before slabs arrive.

## How it was measured
- The real client ran in a hidden 640x360 window at 60 fps with software drawing. Simulated keys and mouse buttons drove it, so input went through the normal path.
- A client mod logged position, speed, camera height and held keys every frame (about 16 ms). A server mod built each test, then logged block events and falling things every server step (0.09 to 0.12 s, the default).
- No slow frames (over 30 ms) in the walking, jumping, stair, digging or placing runs; 4 of 4,627 in the falling run.
- Falling-block times are therefore good to about 0.1 s, player times to about 0.02 s. Most tests ran once; walking and jumping ran three times and agreed within a frame or two.
- "Ours" was measured by running this repository's compiled `Player` and `Body` at commit d1774a1, at 60 steps/s. The new 0.55 step-up and the two-tick sand delay are not in that commit, so they are not measured.
- Sound was off. Nothing here is about sound.

## Walking and stopping
| | Luanti [M] | Ours [M] |
|---|---|---|
| Walk / run / sneak speed | 4.0 / none / 1.35 | 4.6 / 7.0 / none |
| Start | straight line, full speed in 0.13 to 0.15 | curve: 90 % in 0.17, 99 % in 0.33 |
| Stop | straight line, 0.13 to 0.15 | 10 % left at 0.17, 1 % at 0.33 |
| Slide after letting go | 0.24 blocks | 0.29 walking, 0.44 running |
| Forward to full backward | 0.27 | not measured |
| Shortest tap of the key (50 ms) | peak speed 0.5 to 1.0 | not measured |

- Speed changes by about 30 blocks/s² on the ground, speeding up or slowing down, and by 20 in the air. Precise, a little robotic [J].
- View bob: the camera dips 0.028 blocks, one dip every 0.41 s, which is one per 1.65 blocks walked. It is only a dip, never a rise. The head returns to rest within 0.1 s of stopping. Small enough to miss, but it does mark the steps [J].
- Sneaking stops at a ledge with the body's middle 0.29 blocks past the edge, so almost the whole foot hangs over. Good for building outwards.

## Jumping
| | Luanti [M] | Ours at 60 fps [M] |
|---|---|---|
| Height | 1.03 | 1.49 |
| Rise / whole jump | 0.33 / 0.66 | 0.33 / 0.68 |
| Take-off speed | about 6.3 | 8.6 |
| Length at walking speed | 2.6 | 3.1 (running 4.8) |
| Released in mid-air | stops in 0.2 s | still 2.4 blocks/s at landing |
| Full reverse in mid-air | 0.4 s | not finished by landing (-3.8 of -4.6) |

- Holding jump repeats every 0.66 s with no pause on the ground: pogo stick.
- A height of 1.03 clears one block with almost nothing to spare; a one-and-a-half block ledge and a two-block wall both stop you.
- Take-off came in the same frame in which the client saw the key. That feels excellent; keep it.

## Falling and landing
| Fall (blocks) | Air time [M] | Landing speed [M] | Camera dip [M] | Health lost of 20 [M] | Our time / speed [M] |
|---|---|---|---|---|---|
| 1 | 0.33 | 6 | none | 0 | 0.28 / 7 |
| 3 | 0.56 | 11 | none | 0 | 0.48 / 12 |
| 5 | 0.74 | 14 | none | 0 | 0.62 / 16 |
| 6 | 0.80 | 15 | 0.07 | 1 | |
| 8 | 0.91 | 18 | 0.07 | 4 | |
| 10 | 1.04 | 20 | 0.11 | 6 | 0.88 / 23 |
| 15 | 1.26 | 24 | 0.18 | 10 | |
| 20 | 1.43 | 28 | 0.25 | 14 | 1.23 / 32 |
| 30 | 1.78 | 34 | (dead) | 20 | |

- The dip takes 0.15 s down and 0.11 to 0.13 s back up. It works well when it happens; it just starts far too late.
- No top speed was reached in 40 blocks (39 blocks/s at the end). Ours is capped at 55.

## Steps, slabs and stairs underfoot
- Walking onto a slab: the body jumps up half a block in one frame, forward speed stays at 4.0. The camera follows by closing about 30 % of the gap each frame: half the way in 0.03 to 0.04 s, 90 % in about 0.11 s [M]. Quick and pleasant.
- Up stairs: full speed, never airborne, but each half-step kicks the camera again, about eight kicks a second [M]. Slightly rattly [J].
- Down stairs: 1.04 of 1.30 s in the air, hitting the ground at 8 to 9 blocks/s after each whole block [M]. The feet do not follow the stairs. This feels weightless [J].
- One full block is never climbed without jumping [M].

## Digging
Seconds to break one block. Numbers come from the game's own calculation for each tool; 28 pairs were also dug with the mouse held down and matched within 0.02 s [M].

| | Hand | Wood | Stone | Steel | Mese | Diamond |
|---|---|---|---|---|---|---|
| Stone, coal ore (pick) | never | 1.60 | 1.00 | 0.40 | 0.20 | 0.17 |
| Iron ore, stone brick (pick) | never | never | 2.00 | 0.80 | 0.40 | 0.33 |
| Diamond ore (pick) | never | never | never | 2.00 | 0.80 | 0.67 |
| Obsidian (pick) | never | never | never | 4.00 | 2.40 | 2.00 |
| Dirt, sand, clay (shovel) | 0.70 | 0.60 | 0.50 | 0.20 | 0.10 | 0.10 |
| Gravel (shovel) | 3.00 | 1.60 | 1.20 | 0.45 | 0.20 | 0.17 |
| Tree trunk (axe) | 3.50 | 3.00 | 2.00 | 0.70 | 0.33 | 0.30 |
| Planks, chest (axe) | 2.00 | 3.00 | 2.00 | 0.70 | 0.33 | 0.30 |
| Leaves (hand, sword) | 0.40 | | | 0.17 | | |

- **Pause between blocks** while holding the button: about a fifth of the dig time, never more than 0.3 s. Steel pick in stone: 0.40 dig + 0.08 pause. Diamond pick: 0.17 + 0.04, about 4.7 blocks a second.
- **Swing**: one cycle every 0.293 s, the same for a bare hand on a trunk and a steel pick on obsidian (from a 60 fps recording). With a diamond pick a block breaks faster than the arm can swing.
- **Wrong tool**: a pick on dirt or wood works exactly as a bare hand. A block the tool cannot break just never breaks; the button was held for 14 s on stone.
- **An oddity**: a wooden axe cuts planks slower (3.0) than a bare hand (2.0).
- **Reach**: a block face 3.5 away could be dug, one 4.5 away could not. Ours is 5.
- Ours today: every block breaks at once, 0.22 s apart [R: `Main.java`, `GameServer.java`]. No material feels different from another.

## Falling sand and gravel
**What sets it off** [M]
| Falls | Stays floating |
|---|---|
| block underneath dug by a player | left alone for 10 s |
| block dug beside it, when it was already unsupported | block placed diagonally below it |
| block placed right beside or on top of it, when already unsupported | block placed two away |
| punched | support removed by a script instead of a player |
| placed in the air | |

Sand and gravel behave the same. The snow block does not fall at all.

**The fall** [M]
| Drop | 1 | 2 | 5 | 10 | 20 | 40 |
|---|---|---|---|---|---|---|
| Last seen in the air at | 0.40 | 0.49 | 0.89 | 1.29 | 1.90 | 2.80 |
| Speed then | 3.9 | 4.9 | 8.8 | 12.7 | 18.6 | 27.4 |

- The fall starts in the first server step after the dig: already 0.1 lower and moving at 1.0 after 0.09 to 0.12 s. No wobble, no warning, no dust.
- Even at 40 blocks there is no top speed.
- **Columns**: every block turns into its own falling thing, and each is held up by the one below until that has moved away. Ten blocks with a one-block gap: the top one starts after about 0.9 s and is still moving at 1.7 s. With a six-block gap the last is in the air at 3.0 s. All ten arrive and stack correctly.
- **Sheets**: under a 7x7 sheet of sand, three deep, digging one support drops only that column of three. The other 144 stay. Nothing slides sideways.

**Landing on odd blocks** [M]
| Below | Result |
|---|---|
| slab, stair, fence, chest, glass, leaves, cactus, trapdoor, pane, wall, bed, closed door, lamp post, tilled soil | sand rests in the next cell up; on a low slab this leaves a visible half-block gap |
| torch, floor ladder, floor sign, rail, bottle, sapling, papyrus | that thing pops off as an item, sand takes the cell |
| grass, flower, thin snow, fire | destroyed, nothing dropped, sand takes the cell |
| water, river water, lava | liquid replaced by sand |

**On the player**: sand passed into the player, who then stood inside it. No damage from a 5 or 12 block drop, none after more than 3 s of being buried, and three blocks deep changed nothing [M]. No weight at all.

## What pops off without support [M]
| Pops off at once, as an item | Stays hanging in the air |
|---|---|
| torch (floor and wall), wall sign, rail, flowers, grass, sapling, dry shrub, crops, bottle, cactus seedling | ladder (floor and wall), door, trapdoor, bed, chest, fence, wall, pane, lamp post, slab, tree trunk, cactus |

- Thin snow vanishes without an item. Everything that pops does so in the same moment as the dig.
- Papyrus: cutting the bottom piece brings the whole stalk down. Cactus and tree trunks: only the piece you cut goes.
- A torch holds on leaves, glass, fences, chests and even on a low slab, where it floats half a block up. It does not hold on a ladder, plant, torch or water.
- The rule is only "is the neighbour something you can stand on", not "is there a surface here" [R: installed `builtin/game/falling.lua`; upstream home <https://github.com/luanti-org/luanti>, not opened].

## Leaf decay [M]
- Cutting only the lowest log: trunk and all leaves still there after 14 s. Floating trees are normal.
- After the last log is gone, each leaf picks its own random moment. Seven trees of five kinds (39 to 96 leaves): first leaf gone after 1.9 to 2.9 s, half gone after 6.3 to 7.4 s, last one after 11.7 to 12.2 s.
- The rule as written is a random wait of 2 to 12 s, and a leaf stays if a log is still near [R: installed `minetest_game/mods/default/functions.lua`; upstream home <https://github.com/luanti-org/minetest_game>, not opened].
- Leaves placed by a player never decay. One tree returned 0 to 7 saplings; apples also drop.
- The steady, scattered thinning looks natural. It is quick enough that nobody has to clean up [J].

## Placing slabs, stairs and logs [M]
| Click | Result |
|---|---|
| Top of a floor | low slab; stair climbs away from you, right in all four directions |
| Wall, lower half / upper half | low / upside-down, for slabs and stairs |
| Ceiling | upside-down |
| Slab on the side of a low / high slab | same height as its neighbour |
| **Slab on top of a low slab** | **goes into the next cell and floats half a block up; the two never join into a full block** |
| Stair on top of a low slab | same half-block gap |
| Log on a wall / on a floor | lies pointing at the wall / stands up |

- Holding the button places a block every 0.26 s. Walking backwards at 4 blocks/s this leaves no gaps.
- You cannot place a block into yourself while standing. While jumping you can, and the game lifts you out: holding jump and place built 15 blocks in 4 s.
- Corner stairs are separate items to craft and pick by hand [R: installed `minetest_game/mods/stairs/init.lua`].

## What feels heavy, what feels weightless, what annoys builders [J, from the numbers above]
**Heavy**: gravity of 19.6 with a short 0.66 s jump; the dip after a long fall; tool tiers a player can feel (1.6, 1.0, 0.4); the short pause between two dug blocks.

**Weightless**: half-gravity sand; columns that unzip; sand that neither hurts nor pushes you; stopping dead in mid-air; silent small landings; floating down stairs; a swing that ignores the material; trunks and cactus that hang in the air.

**Annoying for builders**
1. Two slabs do not make a full block.
2. Things resting on a slab float half a block above it.
3. Corner stairs must be made and chosen by hand.
4. Sand beside a new block falls although it looked stable, because it was already unsupported.
5. Doors, ladders and beds stay in the air while torches fall: no rule a player can learn.

## Ranked recommendations for our game
Numbers marked * are my starting values to try, not measurements.

| # | Do this | Numbers | Why |
|---|---|---|---|
| 1 | Make the jump independent of frame rate | move by the average of old and new vertical speed, or run physics at a fixed 60 steps/s; aim for 1.25* high: jump speed 8.1* at gravity 26 | today 1.44 to 1.71 depending on fps; must never reach a 1.5 ledge |
| 2 | Let sand fall as fast as the player | gravity 26, top speed 55; keep the two-tick (0.1 s) wait; add a 0.1 s shake and a little dust* | half gravity is what makes Luanti's sand feel like foam |
| 3 | Let a column fall as one | all blocks above start in the same tick and do not hold each other up; ten blocks over a six-block drop should land by about 0.8 s, wait included | Luanti needs 3 s |
| 4 | Answer every landing | dip = 0.012* x (landing speed - 6), at most 0.3; 0.08* down, 0.15* back; thud and dust from 9 blocks/s*. A jump gives about 0.03, three blocks 0.07, ten 0.20 | Luanti shows nothing under six blocks |
| 5 | Stick to stairs going down | if on the ground last frame and not jumping, snap down up to 0.55; ease the camera down as on the way up | 80 % airborne is the floatiest thing measured |
| 6 | Ease the camera on step-up | close the gap with a 0.05 s time constant (90 % in 0.11 s), by time and not per frame; try 0.07* on stairs | proven for single steps; slower smooths the rattle |
| 7 | Give materials time, and land the break on a blow | swing 0.30*; dig times in whole swings. Right tool, wood / stone / iron: stone 1.5 / 0.9 / 0.45*; dirt 0.6 / 0.45 / 0.3*; trunk 1.8 / 1.2 / 0.6*. Bare hand: dirt 0.75, trunk 3.0* | ours breaks everything at once; Luanti's swing never fits. The 0.45 and 0.75 values need a hit at mid-swing |
| 8 | Pause after a break | a fifth of the dig time, 0.05 to 0.3 | gives each block an ending and prevents digging one too many |
| 9 | Keep our momentum in the air | leave it as it is: 2.4 blocks/s left at landing | already better than Luanti |
| 10 | Join slabs | low slab + slab on its top = full block in the same cell; otherwise copy the neighbour's height; upper half of a wall = high slab | the most obvious building fault found |
| 11 | Turn corner stairs by themselves | from the neighbouring stairs, with a key to override | saves two extra items per material |
| 12 | Give sand consequences | half a heart per block fallen beyond 2*, push the player out sideways, or slow and hurt when buried | sand on the head did nothing |
| 13 | One rule for support | whatever hangs or stands on a block pops off with it, at once and as an item: torches, ladders, signs, doors, beds, plants. Cactus and papyrus come down whole. Full blocks stay | a rule players can learn |
| 14 | Settle odd landings | sand breaks and drops small plants and torches, replaces liquid, and on a slab becomes an item instead of floating | no half-block gaps, nothing lost silently |
| 15 | Leaf decay | random 2 to 12 s per leaf after the last log; never for placed leaves; falling trees should take their leaves along | timing felt right in numbers and needs no change |
| 16 | View bob | 0.03 to 0.04* deep, one dip per 1.65 blocks, gone 0.1 s after stopping, with an off switch | marks the steps without making people ill |
| 17 | Fall damage, if wanted | free up to 5 blocks, then about 1 of 20 per block; deadly near 25* | close to Luanti's curve |

Do 1 to 5 first: they are small changes, and each removes something measured as weightless.

## Not covered
VoxeLibre, sound, network delay, sprinting, swimming, climbing, digging under water, and how any of this feels to a real person: no human played these tests.
