# How players see, and what that means for our game

**The corrected explanation.** You are right on the main point: people name most things quickly from a few large parts in the right arrangement, so a tree needs a good shape, not many polygons. A steady frame rate helps play more than extra detail does. Three corrections. The mind does not paint in the missing detail: it recognises the thing and does not miss the rest, as long as nothing draws attention to the gap. Shape alone is not always enough: some outlines are unreadable, and sand, water or leaves are probably known by surface and colour. And players do not switch disbelief off up to a limit: made-up worlds are fine, but broken rules *within* the world pull people out. So: clear big shapes, steady frames, one consistent style, and detail where the player looks.

**Marks.** [S] well supported. [P] plausible: few or small studies, or our step from a study to a game. [O] opinion of game makers. [C] read or measured in our code on 2026-12-24. *(a)* = only the abstract or a summary of it was read; for the others the full text was opened and the passages used here were read, not every page.

## 1. What the research says

| The idea | Verdict | What was found |
|---|---|---|
| A good overall shape is enough | mostly right | Objects of six or nine parts, shown briefly with only three or four of them, were named almost 90 % correctly. Line drawings were named about as well as colour photos. [S] [1] With shape and surface in conflict, 97 people chose by shape in 95.9 % of their correct answers. [S] [2] |
| Outline alone is enough | too simple | Identification of outlines and silhouettes of everyday objects ranged from 0 to 100 %. [S] [3a] The joints matter: with 65 % of the lines removed and 0.1 s to look, errors were 54 % if corners were gone and 31 % if the middles of lines were gone. [S] [1] Things without a fixed form (sand, water, snow) are thought to be known by texture and colour. [P] [1] |
| The mind fills in blanks | right word, wrong thing | We see a half-hidden object as whole, and the blind spot is filled from its surroundings. [S] [4] That repairs *gaps*. It is not evidence that people see bark on a plain brown box. The old rule of closure is weaker than often told: with smoothly continuing lines, closed shapes had only a small advantage. [S] [5] |
| We see things that are not there | right, with a condition | 20 people who were told that half of the pure noise pictures held a face reported one in 34 % of them. [S] [6] Expectation did much of that. |
| Only the centre of view is sharp | too simple | Sharpness does fall outwards, but less than often said. The bigger loss is crowding: things closer together than about 0.4-0.5 of their distance from the point of gaze get jumbled. [S] [7] So clutter hurts, also at the edge. |
| Players do not notice changes | only without a signal | Large changes are missed when a blink or cut hides them, or when they are slow. [S] [8] In a counting task 46 % of 192 people missed an unexpected figure walking through. [S] [9] A sudden switch in plain view is the opposite: its flash of motion draws the eye. [8] |
| Players suspend disbelief up to a point | half right | In written stories, objects from the wrong time lowered the sense of realism, which was tied to feeling and presence. [P for games] [10a] Consistency matters more than realism. |
| The uncanny valley | does not apply to trees or blocks as far as we found | For human figures the simple version has no consistent support; mixed levels of realism within one figure do. [S] [11] Two studies found something like it for virtual *animals*; one advises fully natural or clearly stylised. [P] [12a, 13a] For us: never put realistic eyes or fur on a box animal. |
| Few points are enough for life | right, if they move well | About a dozen moving dots show a walking person, sometimes in under 0.1 s; single still frames mostly look like loose dots. Animals work too. [S] [14] Good timing buys more than a finer model. [P] |
| Old low-detail art ages well | not tested | We found no study that shows it. Small pictures do work: scenes were recognised at 32x32 colour pixels, with four to five objects named at 80 % accuracy, partly thanks to context. [S] [15a] That was a whole scene, not one texture. Makers of a well-known team shooter tested characters as bare silhouettes and left out fine detail on purpose. [O] [16] |

**Frame rate, with conditions**
- 44 people, a purpose-built shooter, 7 to 500 frames per second (fps): score rose steeply to about 60, then hardly at all; perceived smoothness rose steeply to about 90 and slightly beyond. [S] [17]
- About 100 people, an older shooter, up to 60 fps: 3 and 7 fps were almost unplayable; aiming suffered far more than walking. [S] [18]
- **One long frame:** 31 people, a 2D jumping game, single hitches of 0, 75, 150 and 225 ms. 75 ms did not clearly cost success and was rated just under 4 of 5; 150 ms cost success; 225 ms was not acceptable. The authors advise staying under about 50 ms. [P for 3D] [19]
- Over 130 people, 11 games: the *size* of interruptions predicted the rating, their number did not. [S] [20]
- 21 people, a shooter at 120 fps: better graphics were noticed and liked, but did not change score; hitches of 225 and 675 ms lowered score, accuracy and smoothness. [P] [21] So "frame rate matters more" is right for *play*. It does not mean that looks do not matter.
- **Input delay:** skilled players, 25 to 125 ms in total: 100 ms less delay in the computer itself gave about 6 points more accuracy, and three times the gain from the same cut in the network. [S] [22]
- **Comfort:** with a headset, 120 fps was the point from which sickness symptoms were lower (60 to 180 tested). [P] [23] We found nothing equally clear for a normal screen.

**Shimmer and popping.** Whether flicker is seen best at the centre or towards the side is still debated; larger and brighter areas are seen better. [S] [24] In the side view, contrast of detail predicts better than its size whether a change is noticed. [P] [25] Hard switches between models are disturbing even far off, according to graphics researchers. [O] [26] So low-contrast far detail is a safer saving than smaller detail.

## 2. Where we stand [C]

Average faces (quads) per 16x16 chunk, from our mesher over 3 seeds, 282 chunks that lie in one biome:

| | All | Leaves | Plants, vines | Below y 40, mostly caves | Largest chunk |
|---|---|---|---|---|---|
| Plains | 1,725 | 121 | 178 | 862 | 3,470 |
| Forest | 2,955 | 1,121 | 76 | 1,119 | 5,211 |
| Jungle | 4,070 | 1,551 | 600 | 1,064 | 7,641 |
| Magic forest | 5,296 | 3,329 | 129 | 952 | 9,789 |
| Redwood | 7,510 | 5,427 | 79 | 899 | 14,380 |

- **Caves nobody can see cost as much as the forest's leaves.** A chunk is one mesh, so they are sent to the graphics card whenever the chunk is in view. Tufts cost almost nothing in a forest.
- One block at distance d covers 320/d lines in the PS2 look (448 lines) and 171/d in the N64 and 3DS looks (240 lines), at our view angle of 70 degrees. One texel is one line high at 10 and 5 blocks.
- See-through pictures change in their smaller copies (mipmaps). Leaves go from 83 % solid to 100 %. Vines go from 36 % to 0, tall grass from 21 % to 0: they thin out and vanish. (Worked out by halving the pictures; not looked at in the game.)
- The picture is enlarged to the window without smoothing. 448 lines on 720 makes some lines twice as thick as others, which can crawl when the view moves.
- The title bar shows only average fps, so hitches are invisible to us. Up to 24 chunk meshes may be sent to the graphics card in one frame: a likely source of hitches, not measured.

## 3. Rules

Numbers marked * are our choice to start from, not research results.

1. **Frame budget.** On the agreed slowest test computer: average at most 16.7 ms, 99 of 100 frames at most 20 ms*, none above 50 ms in a 5 minute flight over new land. Log the 99th percentile and the worst frame, not just the average.
2. **Work in small bites.** Sending meshes, loading and saving may take at most 2 ms* of a frame; the rest waits. Test: the same flight, with rule 1.
3. **Answer first.** A click or key shows a reaction in the next drawn frame (hand, crumbs), before the server answers. Test by filming or by a frame log.
4. **Hide what cannot be seen.** Split chunks by height and skip the cave part when the eye is above ground and no opening shows it. Target: at least 25 % fewer faces in forest, 40 % in plains*. Do this before any simplifying of trees.
5. **Faces per chunk, average, before rule 4:** plains 2,000, forest 3,400, jungle 4,700, redwood 8,700*. About 15 % above today, as in the plan for branches in `SHAPES_AND_TREES.md`. A test counts them.
6. **Silhouette test.** Fill each tree, creature, tool and landmark black, at 32 pixels high. Five people who do not know it choose from a list of eight; four must be right*. If it fails, change the shape, not the texture.
7. **What makes a tree:** trunk with a wider foot, the first big fork, the crown's outer edge with two or three clear gaps, and a proportion of its own per kind. Two kinds must differ in at least two of these. Joints of trunk and limb must stay visible: they matter more than the middle of a limb.
8. **What may go, by size on screen.** Remove a part when it is under the size given:

   | Part | PS2 look | N64, 3DS look |
   |---|---|---|
   | Tufts, flowers: under 4 lines | beyond 80 blocks | beyond 43 |
   | Thin limb (6/16) inside the crown: under 2 lines | beyond 60 | beyond 32 |
   | Bare limb that shapes the outline: under 1 line | beyond 120 | beyond 64 |
   | Vines in front of a trunk: under 4 lines | beyond 80 | beyond 43 |
   | Vines hanging free below a crown | keep | keep |
   | Trunk and crown edge | keep | keep |

9. **No visible switch.** Change over 0.5 s* in a dot pattern, never at once, and go back only 8 blocks* nearer. Keep the average colour within 5 %*. Test: walk forward and back over the line; five viewers asked to spot it find at most one in five*.
10. **Quiet distance.** Far detail loses contrast before it loses size. See-through textures keep their share of solid pixels within 10 points in every smaller copy. Test: a script like the one used above; today leaves, vines and tall grass fail.
11. **Even pixels.** Enlarge in whole steps where the window allows (240 lines x3 = 720), or smooth only the last enlargement. Test: a slow turn past a fence with no crawling lines.
12. **Detail follows the eye.** Finest models and smoothest motion for hand and held tool, the block being dug, faces and heads of creatures within 8 blocks*, loot, and working machines. At most one such thing per square of 5 x 5 blocks in a dungeon room*, because clutter jumbles.
13. **Creatures from 6 to 9 boxes*,** simple eyes, one level of realism. Work on the walk first: shown as joints only, moving, four of five people name the animal type*. Feet must not slide more than 1/16 block a step*.
14. **Falling trees: timing over parts.** Creak and lean, slow start, fast end, impact together with sound and dust. While it falls, leaves may be a simple closed shape; at most 60 crumbs, as planned. No frame above 50 ms on the last chop, also for the largest tree.
15. **One set of rules for the world.** What looks solid is solid; same wood, same behaviour; a danger always looks like that danger; light, pixel size and style match everywhere. Test: a list of these promises, checked for each new block and dungeon room.

## 4. What should change

**Simpler:** hidden caves (rule 4, largest saving); inner leaves of redwood and magic trees, where 63 to 72 % of the faces are; far tufts, for less shimmer rather than for speed; the redwood's largest chunks, before branches are added.

**More care:** the **hand and held tool**, which we do not draw yet though the player would look at them all the time; the **sky and skyline**, plain today and always in view; the **moment of digging, landing and felling** (motion, sound, dust); **crown edges and forks**; dungeon doors and chests that read at a glance. Too much is also bad: with 3,018 players, both no feedback effects and extreme ones did worse than a middle amount. [S] [27a]

**Order:** measuring (1), hidden caves (4), mesh sending (2), see-through textures (10), then hand and tool. Far versions of trees (8, 9) only if the budget still fails.

**Not checked:** nothing was run in the game. Frame times are unknown, so the hitch cause is a guess. Research on flat screens, block games and falling trees in particular was not found. The steps from laboratory pictures to our game are ours.

## Sources

**1** Biederman 1987, [Recognition-by-components](https://psu-psychology.github.io/psy-525-vision-spring-2017/slides/pdf/biederman-1987.pdf). Theory plus experiments; the numbers used here are from the experiments. **2** Geirhos and others 2019, [Texture or shape bias](https://arxiv.org/pdf/1811.12231). **3** (a) Wagemans and others 2008, [Silhouette and outline versions](https://dare.uva.nl/id/1558904d-e2e9-41a4-b8e5-ddcfa82ffcc1). **4** Weil and Rees 2011, [A new taxonomy for perceptual filling-in](https://pmc.ncbi.nlm.nih.gov/articles/PMC3119792/). First half read, through a machine summary. **5** Wagemans and others 2012, [A century of Gestalt psychology I](https://ruccs.sas.rutgers.edu/images/archive/personal-manish-singh/papers/Wagemans_etal_2012_I.pdf). **6** Liu and others 2014, [Seeing Jesus in toast](https://pmc.ncbi.nlm.nih.gov/articles/PMC3980010/). **7** Rosenholtz 2016, [Capabilities and limitations of peripheral vision](https://cshl-comp-neuro-vision.github.io/website/_static/pdfs/rosenholtz/rosenholtz-2016-annurev-vision.pdf). **8** Simons and Rensink 2005, [Change blindness](https://www.cs.ubc.ca/~rensink/publications/download/S&R-TICS-05a.pdf). **9** Simons and Chabris 1999, [Gorillas in our midst](http://www.chabris.com/Simons1999.pdf). **10** (a) Busselle and Vierrether 2022, [Story-world inconsistency](https://doi.org/10.1080/15213269.2022.2032180). **11** Kätsyri and others 2015, [Review of uncanny valley evidence](https://pmc.ncbi.nlm.nih.gov/articles/PMC4392592/). **12** (a) Schwind and others 2018, [Uncanny valley of virtual animals?](https://eld.bl.uk/catalog/100096668772_0x000001) **13** (a) Sierra Rativa and others 2022, [Uncanny valley of a virtual animal](https://doi.org/10.1002/cav.2043). **14** Blake and Shiffrar 2007, [Perception of human motion](https://www.cs.princeton.edu/courses/archive/spring08/cos598B/Readings/BlakeShiffrar_2007.pdf). **15** (a) Torralba 2009, [How many pixels make an image?](https://www.cambridge.org/core/journals/visual-neuroscience/article/how-many-pixels-make-an-image/2BB39816DCE8EC151C68AC3242A71C48) **16** Mitchell and others 2007, [Illustrative rendering](https://www.cs.princeton.edu/courses/archive/fall07/cos597B/papers/mitchell-team-fortress.pdf). **17** Tokey and others 2025, [Frame rates to 500](https://web.cs.wpi.edu/~claypool/papers/fps-500-25/paper.pdf). **18** Claypool and Claypool 2007, [Frame rate and player performance](https://web.cs.wpi.edu/~claypool/papers/fr/fulltext.pdf). **19** Tokey and others 2026, [Frametime spikes in platformers](https://web.cs.wpi.edu/~claypool/papers/spikes-fdg-26/paper.pdf). **20** Xu and Claypool 2024, [Frame display time variation](https://web.cs.wpi.edu/~claypool/papers/frame-variation-mmsys-24/paper.pdf). **21** Tokey and others 2026, [Graphics and stutter](https://web.cs.wpi.edu/~claypool/papers/frame-stutter-graphics-i3d-26/paper.pdf). **22** Liu and others 2021, [Network and local latency](https://web.cs.wpi.edu/~claypool/papers/csgo-net-local-21/paper.pdf). **23** Wang and others 2023, [Frame rate in virtual reality](https://gwern.net/doc/technology/virtual-reality/2023-wang-6.pdf). Abstract and introduction read. **24** Cai and others 2024, [Flicker model](https://arxiv.org/html/2503.16759v1). Through a machine summary. **25** Watson and others 2004 (arXiv copy 2025), [Control of peripheral level of detail](https://arxiv.org/pdf/2506.22583). **26** Giegl and Wimmer 2007, [Unpopping](https://www.cg.tuwien.ac.at/research/publications/2007/GIEGL-2007-UNP/GIEGL-2007-UNP-Preprint.pdf). **27** (a) Kao 2020, [Juiciness in an action role-playing game](https://doi.org/10.1016/j.entcom.2020.100359).
