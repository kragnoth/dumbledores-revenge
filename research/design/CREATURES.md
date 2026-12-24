# Creatures: ten for our world and its dungeons
Our own inventions, for a low-polygon PS2 / N64 look. **[M]** measured by me, **[R]** read, with its place, **[G]** general knowledge. Everything unmarked is a proposal.
The numbers live in `core/src/main/java/jaffa/core/creature/Species.java`; if this page and the code differ, the code is right. Nobody has fought these yet: all numbers are first guesses.

## 1. Rules for all of them
1. **Nothing breaks or places blocks.** Not by walking, not by attacking, not by dying. A test checks the blocks for the sand swimmer, the one most likely to be tempted.
2. **Building always works as a defence.** Two blocks high stops walkers. A lip of one block stops climbers. One row of planks stops sand swimmers. A roof stops fliers.
3. **None appear near what players built**: not within 24 blocks of a placed block outside dungeons, and never on placed blocks. This needs the record of placed blocks from the tree work.
4. **Three world switches**: creatures off, peaceful (they live here, none attack), on. The server obeys them.
5. **Every attack is wind-up, strike, recovery.** The wind-up warns; its last third no longer turns, so a step aside always works. The recovery is longer than the wind-up: that is your turn.
6. **You can outrun all of them.** The fastest runs 6.2 blocks a second, a running player 7. [R `Player.java`]
7. **Red means "this will hurt here", white means "this was hit"**, as noted from the Megabonk film. [R `research/notes/devlogs/01.md`] The body does the warning; colour only helps.
8. **Held poses.** Animate at 8 to 12 poses a second, while the body moves smoothly. [R same notes]
9. **No blood.** They fall apart into what they are made of: clods, wax, cogs, shards.

### Why these timings
My feel research gives the player a sword blow every 0.5 s with 120 ms wind-up, and an axe blow every 0.7 s. [R `research/feel/MODDED_FEEL_RESEARCH.md`] There the strike is always quick and weight sits before and after it.
Creatures follow the same shape with a longer warning, since the player must see it and react; people need about a quarter of a second for that. [G]
So the quickest gives 400 ms, the heaviest 1.2 s, and no strike lasts longer than 200 ms. One sword blow or two always fit into a recovery.

## 2. Numbers
Speeds are blocks per second, strolling / running. Reach is from middle to middle. Damage is meant for a player with 20 health, which the game does not have yet.

| Creature | Body | Health | Damage | Speed | Wind-up | Strike | Recovery | Reach | Sight |
|---|---|---|---|---|---|---|---|---|---|
| Clodling | 0.8 x 0.8 | 8 | 2 | 2 / 3.5 | 600 ms | 100 ms | 800 ms | 1.6 | 10 |
| Mossback | 1.9 x 1.6 | 40 | 5 | 1.2 / 4.2 | 1000 ms | 200 ms | 2000 ms | 2.6 | 12 |
| Siltjaw | 1.4 x 0.7 | 18 | 5 | 2.5 / 6 | 700 ms | 200 ms | 1700 ms | 2.6 | 10 |
| Rattlepot | 0.7 x 1.1 | 6 | 0 | 1.5 / 5.6 | - | - | - | - | 9 |
| Wick | 0.5 x 0.7 | 6 | 2 | 1.5 / 3 | 800 ms | 100 ms | 1500 ms | 7 | 12 |
| Cogback | 0.9 x 0.7 | 14 | 3 | 2 / 4.4 | 600 ms | 150 ms | 1100 ms | 2 | 12 |
| Drip | 0.8 x 0.6 | 10 | 3 | 1.2 / 3 | 800 ms | 150 ms | 1200 ms | 1.8 | 7 |
| Hush | 0.7 x 2.4 | 24 | 6 | 1.2 / 6.2 | 600 ms | 150 ms | 1500 ms | 2.2 | blind |
| Shardmite | 0.4 x 0.4 | 3 | 1 | 3 / 5.4 | 400 ms | 150 ms | 700 ms | 1.6 | 12 |
| Plinth | 1.8 x 2.8 | 60 | 9 | 1.4 / 3.2 | 1200 ms | 150 ms | 2500 ms | 3.2 | 10 |

All fit through a dungeon door, two wide and three high. [M, test] With an iron sword at 6 damage: one blow for a Shardmite, three for a Cogback, ten for a Plinth.

## 3. The ten
### Clodling: a lump of meadow that hops
- **Lives**: plains and forest. Sits still among the grass; Root Cellar has a brown one with root hairs.
- **Shape**: a squashed cube of turf, grass on top, two pebble eyes, no limbs. About 40 triangles.
- **Moves**: hops; flattens before each hop, stretches in the air. Curious: turns to watch you.
- **Attack**: only if hurt. Sinks flat for 600 ms, then a belly flop.
- **Sound**: soft thud with loose crumbs; a low "mup" when it lands.
- **Drops**: dirt, sometimes a flower that was growing on it.
- **What it teaches**: the wind-up, safely, near home.

### Mossback: a walking hillock
- **Lives**: swamp and redwood forest, in twos and threes.
- **Shape**: a broad low shell of stone with moss and one small sapling on top, four stump legs, a blunt head that hangs. About 180 triangles. The sapling differs, so people can tell theirs apart.
- **Moves**: slow and rolling, grazes; the ground gives a faint thump for each foot nearby.
- **Attack**: only if hurt. Draws its head in for a full second, then a short shove forward with a hard push.
- **Sound**: slow breath, grinding stone; a long groan as warning.
- **Drops**: stone, moss, a sapling. Better alive: give it plants and moss grows back on its shell to shear.

### Siltjaw: something under the sand
- **Lives**: desert, away from the home region.
- **Shape**: from above only a ridge of sand and two dust plumes. When it bites: a flat wedge head with a shovel jaw. About 120 triangles.
- **Moves**: only through sand. Rock, planks or a sandstone path stop it, so a road through the desert is worth building.
- **Attack**: the ridge stops and the sand sinks for 700 ms, then it leaps out.
- **Sound**: hiss of running sand that gets nearer; sudden silence is the warning.
- **Drops**: sand, a jaw plate (a scoop part for tools).
- **While it recovers** it lies on top, belly up, for 1.7 s.

### Rattlepot: a chest that would rather not
- **Lives**: Buried Hall and other dungeons, among ordinary jars.
- **Shape**: a clay jar on two thin legs, lid held on by two hands. About 90 triangles.
- **Moves**: stands still as a jar until you come close, then runs, rattling. Never fights.
- **Sound**: coins and pottery; a hiccup when it gives itself away.
- **Drops**: supplies; one in ten carries a graded piece. Breaking it scatters them.
- **Fairness**: it stays in the dungeon and does not vanish. Corner it, or build a wall in its way.

### Wick: a candle that floats
- **Lives**: dungeons, dark ones most.
- **Shape**: a drooping candle with a cap of wax, a flame, and a ring of drips for a skirt. About 60 triangles. It lights the room, so putting it out has a price.
- **Moves**: drifts with a slow bob, keeps its distance.
- **Attack**: the flame shrinks to a blue point for 800 ms, then spits one slow ember you can step past or hit back.
- **Sound**: small flutter; breath drawn in before the ember.
- **Drops**: wax, from floor 3 on now and then the ember that the altar needs.
- **Trick**: water puts it out; it then floats about harmless and dark until lit.

### Cogback: a beetle that runs on clockwork
- **Lives**: the Forge, old machine rooms.
- **Shape**: brass half-shell, six short legs, one cog turning on its back. The cog's speed shows its mood. About 150 triangles.
- **Moves**: up walls to 12 blocks and over edges. A lip keeps it out.
- **Attack**: the cog spins up with a rising whine for 600 ms, then a short dash.
- **Sound**: ticking you hear before you see it, faster when it hunts.
- **Drops**: cogs, shafts, now and then a working motor.
- **Trick**: a heavy hit during the whine jams it at once.

### Drip: it waits on the ceiling
- **Lives**: Red Cistern, wet caves.
- **Shape**: a red-brown drop that hangs, one highlight; flat puddle after it lands. About 50 triangles.
- **Moves**: hangs until you pass, then creeps on the floor.
- **Attack**: drips land in front of your feet for 800 ms, then it falls. On the floor: rises to a point, tips over.
- **Sound**: single drops, faster and faster.
- **Drops**: slime.
- **Fairness**: the ceiling above a waiting one is always darker and wet.

### Hush: tall, blind, and listening
- **Lives**: Black Vault. One for each floor from 3 down.
- **Shape**: a narrow grey cloak without a face, two long ears like folded wings. 2.4 blocks tall. About 160 triangles.
- **Moves**: slowly, stopping to listen. Runs to where a noise *was*. Sneak past and it never knows; digging calls it from 14 blocks away.
- **Attack**: both ears open wide for 600 ms, then a long sweep.
- **Sound**: none at all. Room sounds fade near it: that is the warning.
- **Drops**: soft cloth for quiet boots.
- **Trick**: throw something. What lands makes a noise.

### Shardmite: a handful of a fallen star
- **Lives**: crater field, Star Pit; in groups of 5 to 9.
- **Shape**: one glowing eight-sided shard with three splinter legs. About 20 triangles.
- **Moves**: quick, in short runs; all stop together, then all go.
- **Attack**: glows brighter for 400 ms, then a jump. One is nothing, seven are a problem.
- **Sound**: glass beads on stone; a rising ping before the jump.
- **Drops**: meteor crumbs; nine make a meteor block.
- **Limit**: at most 3 may wind up at the same time, so a group stays readable. The server has to count.

### Plinth: the statue at the door
- **Lives**: beside gates and hearts, one theme's stone for each dungeon.
- **Shape**: a square statue with a slab for a head and a block for each fist, runes that light up when it wakes. 2.8 blocks tall. About 200 triangles.
- **Moves**: heavy steps, never more than 14 blocks from its post, then walks home and is a statue again.
- **Attack**: lifts both fists for 1.2 s while a red mark grows on the floor, then slams. Rests for 2.5 s with its fists stuck.
- **Sound**: stone on stone; the slam has a low thump and a ring of dust.
- **Drops**: always scrap, often a graded piece at the danger of its floor.
- **Trick**: it cannot be staggered, but it only drops down one block. Pits and stairs beat it.

## 4. Where they appear
| Place | Often | Seldom |
|---|---|---|
| Plains, forest | Clodling | Rattlepot in ruins |
| Swamp, redwood | Mossback | Clodling |
| Desert | Siltjaw | |
| Crater field, Star Pit | Shardmite | Plinth of meteor |
| Buried Hall | Rattlepot, Wick | Plinth of sandstone |
| Red Cistern | Drip | Wick |
| Black Vault | Wick | Hush, Plinth of obsidian |
| The Forge | Cogback | Plinth of basalt |
| Root Cellar | Clodling, brown | Drip |
| Undercroft | Rattlepot, Drip | Plinth of redwood |

A room holds danger + 2 "points", danger being the whole number from 0 to 8 of the loot design: Shardmite 1, Clodling, Rattlepot, Wick and Drip 2, Cogback 3, Hush and Plinth 5.
Health and damage grow by 10 % for each danger. No creature stands in the room where you arrive.

## 5. What is built
`Paths` finds ways for bodies of any size: steps, drops, climbing, flying, sand only. Liquids and land that is not loaded count as walls. If there is no way it leads to the nearest place.
`Mind` is one creature: rest, wander, chase, wind-up, strike, recovery, flee, return. The server calls `tick` 20 times a second and acts on what it returns; `HIT` comes at most once in a strike.

**Cost** [M, one 4-core cloud machine, a rough test field of 96 x 96, 50 creatures of one kind chasing one player]: half of all ticks took under 0.4 ms.
The worst hundredth took 3 ms for Shardmites, 5 ms for Cogbacks, 19 ms for Wicks and 22 ms for Plinths. A tick has 50 ms. One search that finds nothing costs 1 to 5 ms.
So let at most two or three start a search in the same tick, and keep big bodies rare.

**Not built yet**: Drip on the ceiling, Rattlepot standing still as a jar, the Wick's ember in flight, the common start and stop of Shardmites, pushing each other apart, health, drops, spawning.
**Shapes**: `Paths` reads slabs, stairs and slopes as they are, and `Walker` walks up what `Body` can step on, so creatures jump only at whole blocks. Fences are never a floor: nothing on the ground gets over one, except climbers. Eyes look past the open part of a slope or a slab. `ChaseTest` measures it: 60 hunts each for five kinds, on sloping land and on the same land in steps.

## 6. Which first
Clodling (teaches the fight, needs nothing new), then Cogback and Plinth (a dungeon with one quick and one heavy opponent), then Wick and Rattlepot. Hush last: it needs sound to be fair.
