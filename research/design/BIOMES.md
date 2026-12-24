# What makes each land worth a visit

Written 2026-12-24. **[C]** in our code or on a branch now. Everything else is a proposal. It ties together `IDEAS.md`, `FARMING_AND_COOKING.md`, `FARM_VILLAGE.md` and `OIL_SEEPS.md`.

## The rule
Every land gets five things, and no more until all nine have them:
1. **A sight** you can tell from 100 blocks away.
2. **A thing to take home** that grows or lies nowhere else.
3. **A sound**, so you know with closed eyes where you are.
4. **A small surprise**, found by perhaps one visitor in three.
5. **A feeling under your feet or in the air.**

The thing to take home is for flavour, colour or comfort. **Nothing needed for basic progress is locked to one land.** That would turn a trip into an errand.

## The table
| Land | Sight | Take home | Sound | Surprise | Feeling |
|---|---|---|---|---|---|
| Plains | gold drifts of wild wheat [C], the empty village | wheat [C], cabbage | wind in waves, larks | the mill that still turns | wind rolls over the grass |
| Forest | great silver trees among oaks [C] | beans, grapes, honey | leaves, a woodpecker far off | a grove with cut trunks, leaves still hanging | light spots move on the ground |
| Swamp | dead trees round a black seep | pumpkins, tar | frogs that stop when you come near | the pig on its lily pad [C] | mist to the knee, slow mud |
| Desert | layered cliffs [C], giant ribs | sandstone, cactus fruit | nothing, then sand hissing | glass where lightning struck | hot air shakes above the ground |
| Snow | crater field [C] | snowberries, sky metal from a falling star | your own steps, ice cracking | a warm hollow with green grass and steam | breath steams, prints stay |
| Redwood | trunks as wide as a house, crowns in the fog | hops, barley [C] | creaking wood high above | a door in a root, a room inside | dim, deep, needles soften steps |
| Jungle | the volcano's glow at night [C] | tomatoes, maize, ember pepper | day and night quite different | steps under the vines [C, layout only] | warm rain, then steam |
| Ocean | black geyser, red pagoda [C] | coral, driftwood | water against wood, a bell buoy | a sunken boat with a chest [C, layout only] | swell under the raft |
| Magic forest | blue-violet shimmer between trunks [C] | silverwood, glowing plants [C] | single notes, never a tune | plants light up under your steps and fade | things fall a little slower |

## What to build first
Ordered by how much it changes per hour of work.

| # | What | Lands | Size | New ids |
|---|---|---|---|---|
| 1 | Sound beds, one by day and one by night for each land | all | M | 0 |
| 2 | Air: knee mist, heat shimmer, breath, light spots, slow leaves, at most 200 particles together | swamp, desert, snow, forest, redwood | M | 0 |
| 3 | Oil seep | swamp | M | 1 OIL_MUD |
| 4 | Village | plains, forest | M | 0 |
| 5 | Wild food plants in the lands of the table | seven lands | S | 0, uses CROP |
| 6 | Glowing steps | magic forest | S | 0 |
| 7 | Warm hollow | snow | S | 0 |
| 8 | Root room | redwood | S | 0 |
| 9 | Ribs, lightning glass | desert | S | 0 |
| 10 | Coral | ocean | M | 1 CORAL, colour and form in the shape number |

## The six that need more words

**Glowing steps (magic forest).** Within 2 blocks of a walking player, tall grass and shimmerleaf brighten over half a second and fade over three. Client only, no block changes: pass up to 8 recent positions with their age to the shader. Friends' steps glow too, so you see somebody coming through the dark. If it feels good, it is the picture people will show others.

**Warm hollow (snow).** A bowl 14 wide and 4 deep, grass instead of snow, a pool one deep in the middle, 3 slow columns of steam seen from 60 blocks. One tree with flowers. Inside, the wind is gone. Later warm water heals.

**Root room (redwood).** One tree in about forty has a door between two roots. Behind it a round room 5 wide with a bed, a lantern and a chest [C, all blocks exist]. The bed is a place to come back to deep in the woods. No owner, no note.

**Ribs (desert).** Seven pairs, up to 9 high, from marble slopes and pillars, half sunk in a dune. You walk through as through a hall. From a cliff you see that it is one animal, and that the tail points at something.

**Lightning glass (desert).** Where lightning strikes sand, one glass block with branches of glass below it, down 3 to 5. Two or three old ones in each desert. After a storm, a new one: worth going out to look.

**Slower falling (magic forest).** Loose items and leaves fall at 60 %. **Not** the player: jumps must be the same everywhere, or building and running go wrong.

## Seams between lands
The best finds are where two lands meet, so give walkers a reason to follow borders: grapes at forest to hills, maize at jungle to plains, driftwood and glass floats on beaches. Sound beds fade over 24 blocks, air effects over 16.

## Frame rate
- Particles: one shared pool of 200, nearest first. None beyond 24 blocks, apart from steam columns.
- Glowing steps: 8 positions in the shader, no redraw of chunks.
- Steam and mist: single cards with holes, no soft layers one behind the other. Overlapping see-through layers are what costs most on weak graphics chips.
- Ribs and roots: ordinary chunk faces.

## Turned down
| | |
|---|---|
| Heat and cold that hurt | a tax on visiting |
| A key item in each land | errands |
| A boss for each land | the dungeon plan has them |
| More lands now | nine with a character beat fifteen without |
| Quicksand | nobody laughs the second time |

## Could go wrong
- *Too much at once.* One surprise for each 300x300 blocks, not one behind each tree.
- *Sound that repeats.* Each bed needs at least 5 single calls with random gaps of 8 to 40 seconds over a quiet loop.
- *The travel book gives it away.* It names what you saw, never what you missed.

**Not checked:** no code was run for this list. The tags [C] come from reading the branches, and some of them are not merged. "One tree in forty" and all distances are guesses.
