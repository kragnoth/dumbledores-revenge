# Modern polygon art: what would improve our shapes and light

24 December 2026. For the single pass over all graphics. Sketches: `expert_polygon_before_after.png` beside this file.

**In short.** The big shapes are good: tree crowns and forks, the pagoda, the shaggy cows, the banded sky. What is weak is mostly *light*, not polygon count. Sides are shaded the same whatever the sun does, shade is only a darker grey, forests merge into one green slab, and water stops at a bare saw-tooth edge. Those can be fixed with **no extra triangles**. After that come the few things a player looks at all day: hand, chest, door, machines.

**Marks.** [R] read in the source given. [R*] only a search summary or a machine summary of the page was seen. [M] measured by me. [C] read in our code. [T] what I think.

**Basis.** Pictures come from the built client `game-4b49ac6`, which has no clock, clouds or new firelight; for those I looked at the preview pictures on `agent/sky` and `agent/fire-light`. Code was read in the worktree at `55a95a8`. The sketches use our real textures, our real mesher and world seed 42, drawn by my own small software renderer that imitates `world.frag`. They are not pictures of the running game.

---

## 1. What I learned

| # | Lesson | Source | For us [T] |
|---|---|---|---|
| 1 | **Large, medium, small.** Build an outline from one large shape, a medium one and small ones, and test it filled black. | [World of Level Design](https://worldofleveldesign.com/categories/game_environments_design/silhouette-design-game-environments.php) [R*] | Most of our machines have only the large shape: a cube. Add one medium shape each. |
| 2 | A team shooter tested its characters as bare silhouettes, and left out high-frequency detail where possible. | [Mitchell and others 2007](https://www.cs.princeton.edu/courses/archive/fall07/cos597B/papers/mitchell-team-fortress.pdf) [R] | Same rule as in `HOW_PLAYERS_SEE.md`. Spend on edges, not on surfaces. |
| 3 | **"Shadows go to cool, not black."** The same paper keeps repetition and visual noise in the world low. | same [R] | Our shade multiplies all three colours alike. That is the greyness. |
| 4 | Lighting matters most in low-poly scenes; warm highlights, cool shadows; haze separates the layers. | [Game Developer](https://gamedeveloper.com/design/how-to-make-low-poly-look-good) [R*] | Light first, then models. |
| 5 | **Corner darkening per vertex** costs only mesh-building time. The quad must be split along the right diagonal. | [0fps](https://0fps.net/2013/07/03/ambient-occlusion-for-minecraft-like-worlds/) [R*] | We do both already [C]. The same channel can carry more baked light, such as the inside of crowns. |
| 6 | Tree crowns look like one soft volume when they are shaded as a sphere, not leaf by leaf. | [forum and tutorial summaries](https://devforum.roblox.com/t/trying-to-make-stylized-trees-correctly/1359589) [R*] | Blocks cannot bend their normals, but we can bake "how deep in the crown" into the shade. |
| 7 | *Firewatch* used 23 tree models, placed about 4,600 times, with a shader that simplifies trees with distance. | [PC Gamer](https://www.pcgamer.com/uk/why-less-is-more-when-it-comes-to-firewatchs-beautiful-trees/) [R*] | Few good shapes, used often. Our tree kinds are enough. |
| 8 | Wind: bend the whole plant by height, flutter the leaves; use cheap waves, with weights in vertex colours. | [GPU Gems 3, ch. 16](https://developer.nvidia.com/gpugems/GPUGems3/gpugems3_ch16.html) [R*] | Sway in the vertex shader costs no triangles and no new meshes. |
| 9 | **Fog** can take the sun's colour when you look towards it, and can be thicker low down, very cheaply. | [Quilez](https://iquilezles.org/articles/fog/) [R*] | Fog already takes the colour of the sky behind it [C]. Low mist is the missing part. |
| 10 | *Wind Waker*'s sea is mostly one flat plane; a finer wave sheet fades in round the boat. | [Schreibt](https://simonschreibt.de/gat/zelda-wind-waker-hyrule-travel-guide/) [R*] | Flat water is fine. Put the effort into its edge. |
| 11 | *Journey* changes its palette along a curve that follows the story. | [CGW](https://www.cgw.com/Publications/CGW/2012/Volume-35-Issue-4-June-July-2012/Mysterious-Journey.aspx) [R*] | We have sky colours per kind of land. Shade colour should belong to the same set. |
| 12 | **N64:** 4 KB of texture memory; about 250-750 triangles per character. Artists used vertex colours for hue and shadow. | [Copetti](https://www.copetti.org/writings/consoles/nintendo-64/), [Polycount](https://forums.polycount.com/discussion/226167/retro-3d-art-faq-everything-you-need-to-know-to-create-ps1-n64-dreamcast-etc-3d-art) [R*] | Colour in the vertices *is* the look of that console. All of section 3's first group works that way. |
| 13 | **PS2:** 10,000-125,000 triangles per frame, characters 1,500-10,000; a named hero had 2,700. **3DS:** a named fighter had 3,080. | [Polycount](https://forums.polycount.com/discussion/226167/retro-3d-art-faq-everything-you-need-to-know-to-create-ps1-n64-dreamcast-etc-3d-art), [PS2](https://www.copetti.org/writings/consoles/playstation-2/), [3DS](https://www.copetti.org/writings/consoles/nintendo-3ds/) [R*] | We send about a million per view [M], ten times a PS2. The land eats it. A chest of 114 is nothing. |
| 14 | Very small and thin triangles waste pixel work; see-through layers are the more common cost. | [Unreal art book](https://unrealartoptimization.github.io/book/pipelines/pixel) [R*] | Drop far tufts and far cog teeth. Never stack glow cards. |
| 15 | One draw call per object gets slow in the thousands; instancing drew 100,000 rocks in 2 calls. | [LearnOpenGL](https://learnopengl.com/Advanced-OpenGL/Instancing) [R*] | We make one call per machine part [C]. Fine today, not for a big factory. |
| 16 | **Held poses.** Drawing "on twos" halves the poses. A well-known fighting game shows 3D models without in-between frames. | [Tweening](https://en.wikipedia.org/wiki/Tweening), [TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Videogame/GuiltyGearXrd) [R*] | The animals do this already: 10 poses a second, smooth movement. Use it for the chest lid too. Never for the camera or the player's own swing. |
| 17 | **Trim sheets:** one strip texture of edges and bands, shared by many models. | [GDC talk page](https://gdcvault.com/play/1022323/The-Ultimate-Trim-Texturing-Techniques) [R*] | One 32x32 `trim` picture (iron band, dark band, rivets, light board edge) would serve all new parts. |
| 18 | *A Short Hike* began as a diorama made with as few pixels as possible. | [interview summary](https://nintendoeverything.com/interview-a-short-hike-dev-on-bringing-the-game-to-switch-inspiration-art-style-possibility-of-a-sequel-more/) [R*] | Low resolution is a style by choice. Shapes must then be at least 2 lines wide to survive. |

Not found: a good source on painted glow round torches in old games, and developer statements on vertex painting at Rare. I make no claim about either.

---

## 2. Honest critique of our shapes and light

To see a picture again, run the client from a scratch folder: `client --world look --seed 42 --wait 3 --shot x.png` plus the options in brackets.

**Land and horizon.** *Good:* sloping beaches and plains break the block grid, and the horizon fades cleanly in layers. *Weak:* north and south sides always get .80, east and west .64 [C], so a hill looks the same at dawn and at noon. Terraced mountains become stripes of brown and green [`--visit CRATER_FIELD`]. Snow meets grass in a ruler-straight line (same picture).

**Trees.** *Good:* flared feet, visible forks, flat jungle crowns against the sky; keep them [`--at -470,75,560,340,-8`]. *Weak:* only the shading. From above, the crowns of a dense wood merge into one hedge, because every leaf top has the same tone [`--visit MAGIC_FOREST`]. The underside of a crown is as busy as its top.

**Landmarks.** *Pagoda:* the best outline we have; leave it. *Slime island:* reads at once. *Volcano:* a clean cone with a flat tip; from the ground nothing says "crater", and the black sides show no form [`--visit VOLCANO`]. *Giant tree:* a straight pole of constant width with a ball on top. It is far weaker than our ordinary trees, and its mound is bare brown dirt [`--visit GIANT_TREE_ISLAND`]. *Oil geyser:* three stacked posts; it reads as a tower, not as a jet [`--visit OIL_GEYSER`]. *Blood shrine and altar:* good plan, but the steps blur because every step has the same tone.

**Machines.** Motor, press, crafter, gearbox and chain drive are the same cube with another picture [`--hold motor`, `press`, `crafter`, `gearbox`]. As black shapes they cannot be told apart. The large cog is recognisable, but its teeth are loose planks that cut through each other. The small cog looks like a bundle of sticks. The water wheel has 504 triangles and still looks tangled in the hand [`--hold water_wheel`].

**Chest and door.** The chest is a full cube, and it looks exactly like a block. For a game about loot this is the most important missing shape. The door is a correct thin board, but its iron and its handle are only painted on.

**Creatures** (`agent/animals`). *Very good.* All four kinds read as silhouettes, and the cow's horns and fringe are the best shape work in the project. They have about 200 to 400 triangles, which is N64 size. Small remarks: the shorn sheep's body is a plain box; the pig's back is flat for its whole length; the head shares the body's brightness, so the face does not stand out. Do not add polygons.

**Hand and tools.** Tools have a thick, clear outline and look right. The hand is a brown box; it reads as a sleeve end or a plank. A held block covers roughly a tenth of the screen and hides ground the player wants to see [any `--visit` without `--hold`].

**Water and lava.** The depth steps in the sea are lovely. The shoreline is a bare saw-tooth cut without foam or shallows [`--at -427,64.6,755,60,12`]. Lava glows, but the basalt beside it stays nearly black, because its texture is so dark that even full light barely shows on it. A slightly lighter basalt would let the glow work.

**Sky, fog, time.** Dawn and dusk bands are strong. The day sky was empty, which `agent/clouds` addresses. Fog in the sky's own colour is right. At night, grass stays rather green and flat, although the light is blue.

**Light and shadow.** Corner darkening and cave darkness are good. `agent/fire-light` gives torches a proper warm pool; I would accept it as it is. Two things are still missing: a **sun side** and a **colour for shade**.

**Cost today** [M]. Triangles in view, mean of 8 directions, 12 chunks of view distance, 70 degrees:

| Place | Solid | Water | Largest single direction, solid |
|---|---|---|---|
| Desert | 776,000 | 46,000 | 1,088,000 |
| Plains | 929,000 | 28,000 | 1,233,000 |
| Start | 1,101,000 | 5,000 | 1,469,000 |
| Volcano | 1,133,000 | 38,000 | 1,866,000 |
| Jungle | 1,290,000 | 29,000 | 1,603,000 |
| Forest | 1,312,000 | 32,000 | 1,932,000 |
| Redwood | 1,395,000 | 40,000 | 1,704,000 |
| Magic forest | 1,483,000 | 22,000 | 1,820,000 |

The built client printed 1.0 to 7.8 ms per frame in the PS2 look on an RX 570. **Those times are too noisy to compare looks:** other jobs were running (load about 17), and one place gave 1.0, 2.9 and 4.3 ms in three runs.

---

## 3. Improvements, ranked

**Frame costs are estimates, not measurements.** They assume at most 0.4 ms per 100,000 triangles (the slowest of the three runs above, about a million triangles). Measure each with the frame log and test flight of `agent/steady-frames` before merging. Effort: S under half a day, M about a day, L several days, for someone at home in the code.

| Rank | Change | Extra triangles | Est. cost | Effect | Effort |
|---|---|---|---|---|---|
| 1 | Sun side and cool shade | 0 | < 0.1 ms | very large, every view | S-M |
| 2 | Crowns with volume | 0 | 0 per frame; a little meshing time | large in woods | S |
| 3 | Surf at the water's edge | 0 | < 0.1 ms | large at every shore | S-M |
| 4 | Chest with a lid, then the door | 100 per chest, 72 per door | none visible | large for loot | M |
| 5 | Fist, smaller held block | 64 | none | large, always in view | S |
| 6 | Machines with their own outline | 40-110 each | see budget | large in factories | M |
| 7 | Sway of leaves, grass, crops | 0 | < 0.1 ms | medium, brings life | S |
| 8 | Volcano rim, giant tree, geyser | about 1,000-3,000 per landmark | none visible | medium, seen from afar | M |
| 9 | Low mist at dawn, in swamps and over water | 0 | < 0.1 ms | medium, mood | S |
| 10 | Far detail left out; machines instanced | negative | saves | keeps room for the rest | M |
| 11 | Flame halo | 2 per flame | small | small to medium at night | S |
| 12 | Softer borders between kinds of land | 0 | 0 | medium | M |

### 1. Sun side and cool shade (sketch 1)
- **`Mesher`**: write only corner darkening into the shade float, and put the face number into the **fourth tint byte**, which nothing reads today [C]: `0x30 + f` for the six faces, `0x36` for plants, vines and glowing blocks. Every value keeps the float a normal number (never NaN). Slopes use the face they mostly look along.
- **`world.vert`**: `uniform float uSide[8]`; shade = `aLight.y * uSide[min(int(aTint.a * 255. + .5) - 0x30, 7)]`, with `uSide[7] = 1`. That last entry catches everything that keeps today's `NO_TINT` byte `0x3F` with its shade baked in: models, cards, icons. For water the byte means something else (item 3), so use 1 there too. No derivatives, so slopes and plants stay clean.
- **`Heaven`**, once per frame: top 1.0, below .50, plants .95. Each side = `.74 + .16 * dot(side, sun direction on the ground)`, so .58 to .90. At night use the moon with .06 instead of .16. Move over smoothly near sunrise and sunset.
- **`world.frag`**, after the final shade `k`: `t = smoothstep(.42, .98, k); c *= mix(vec3(1), mix(vec3(.80,.92,1.20), vec3(1.04,1.00,.94), t), vLight.x)`. Multiplying by sky light keeps caves neutral. Skip it for water.
- `uModel` parts use the same numbers instead of the fixed .64, .5, .8. `MesherTest`, icons and falling trees read or build the old shade and need a look.

### 2. Crowns with volume (sketch 2)
`Mesher.face`, only for `b.leafy()`. Count leaves straight above (0, 1, 2, 3 or more): factor **1.20, 1.00, .85, .74**. Side faces: also `.90` at the lower edge to `1.02` at the upper. Faces looking down: also `.82`. Then a tone per patch of 5x5 blocks: `1 + .10 * hash(x / 5, z / 5)`. A tone per *tree* would be better if the generator can supply it. The neighbourhood is already loaded, so there is no seam at chunk borders. Outlines stay exactly as the user likes them.

### 3. Surf (sketch 3)
- **`Mesher`**: for the top face of water, a corner that touches a solid block at the same height gets fourth byte `0x20`, any other `0x3F`. Turn it into `shore` 1 or 0 in the vertex shader.
- **`world.frag`** with a new `uWater` flag (not `uAlpha < 1`, which the tool blur also uses): snap the position to 1/8 block and add a slow wobble of about .1. `shore > .74`: near white, alpha .95. `.50 to .58`: a pale second line. Otherwise shift towards turquoise by `shore * .35`.
- The 1/8 steps keep it pixel-like. Move it at about 4 steps a second. Use it for water only, not for oil or blood.

### 4. Chest and door (sketch 5)
Sizes in sixteenths, measured from the middle of the cell, front at +z.

| Chest part | Foot x, z | Top x, z | Height | Texture |
|---|---|---|---|---|
| Body | ±6.4, ±5.4 | ±7, ±6 | -8 to 1 | chest_side |
| 4 corner irons | 1.8 square | same, leaning with the body | -8 to 1 | shaft (later `trim`) |
| Lid, lower | ±7.4, ±6.4 | ±7.4, ±5.2 | 1 to 4 | chest_side |
| Lid, upper | ±7.4, ±5.2 | ±7.4, ±2.8 | 4 to 6 | chest_top |
| 2 bands at x ±4.4 | 1.6 wide, .3 proud of the lid | | 1 to 6.3 | shaft |
| Lock | 3 wide, z 6.2 to 7.4 | | -1.6 to 2.4 | shaft |

- 114 triangles closed, 116 open, today 12. The lid turns about y 1, z -6 to 62 degrees in 5 held poses over .25 s.
- **Not only a drawing change.** `CHEST` is a full solid cube. It must become a fitting with a facing (`Fittings`, `Block`), stop hiding its neighbours' faces, let light past, and keep working with funnels, ruins, dungeons and `Placing`. Old chests in saved worlds need a default facing. Keep the *collision* box a full 16x16 footprint so that nobody gets stuck.
- For the first step draw only the closed chest in the chunk mesh; add the moving lid with the open and close messages later.
- **Door** (`FittingModel.door`): 92 triangles for both halves, today 20. Edge posts 1.2 wide and 4 deep, top board 1.4 high, two iron straps 2.6 high standing .7 proud on both sides, one handle 1.8 x 3.4 going through the leaf. Straps lie where the texture paints them, 5.5 and 19.5 above the floor. The sketch's handle stands 1.6 proud; **limit it to 1.0**, because `FittingsTest`'s bounds check in `MesherTest` allows only .07 block outside the cell.

### 5. Fist and held things (sketch 4)
- `Models.Part.ARM`: 88 triangles, today 24. Palm: 5.2 x 4.2 narrowing to 3.4 x 3.2 over 4.6. Four fingers, each about 1.3 wide, 5 deep, 2.1 to 2.9 long with *different* lengths, so there is a notched edge. Thumb 1.6 x 2 x 4.7, tilted 24 degrees. Cuff 4.8 to 6 square, then the sleeve. Turn the whole hand about its own axis by 46 degrees so that the knuckles show.
- `Renderer.grip`: held block size **.26 to .19**, moved by (+.06, -.03, -.06). Tools **.68 to .60**, grip point from -.33 to **-.24**, so that some handle shows below the fist.
- The sketch is a first shape: the knuckles are still a little paw-like. Texture: lighter knuckles, one dark line between fingers.
- Check all eight strokes in `Swing`; contact must still land on the crosshair.

### 6. Machines (sketch 6)
Add one builder beside `Models.box`: a box whose top may be smaller than its foot (`taper`), and a `ring` with n sides. Then:

| Part | Today | New | Shape |
|---|---|---|---|
| Shaft | 12 | 12 | leave it; eight sides only where it is part of a cog |
| Cog | 72 | 176 | eight-sided hub, radius 5.9, 4.4 thick; 8 teeth 3.4 wide at the root, 1.8 at the tip, out to 9.2 |
| Large cog | 336 | 416 | sixteen-sided rim 10.6 to 13.6, 4 thick; 4 spokes; 16 teeth 3.6 to 1.8, out to 16.8 |
| Press | 48 | 152 | two leaning posts, a beam, a hole to look through; round bearing; the head narrows upwards |
| Motor (no sketch) | 24 | about 90 | lying eight-sided drum, radius 7, on a foot 14 x 3; two bands |
| Crafter (no sketch) | 72 | about 100 | table: top plate 16 x 3, four legs, grid open to view |
| Gearbox (no sketch) | 60 | about 110 | cube 13 wide with 3 thick corner posts to the full 16 |
| Water wheel | 504 | at most 400 | sixteen-sided rims instead of crossing planks, 8 cupped blades |

- Counts of today's press, motor, crafter and gearbox include their turning shafts or gears.
- Tooth count and phase must stay (8 and 16), or cogs no longer mesh.
- The small cog still looks busy in the sketch. Give cogs a calmer picture with a light rim; the plank lines cause it.
- Nothing may stick out further than now, or it will cut through belts and funnels.

### 7. Sway
`world.vert`, for leaves, plants and crops: shift x and z by `.04 * wave(time + x * .7 + z * .4)`, upper corners of plants only, all corners of leaves. Snap time to 10 steps a second to match the animals. Stronger with `Heaven`'s wind and rain. Neighbouring leaf corners share a position, so no cracks open. Trunks do not move. Offer an off switch.

### 8. Landmarks
Changes to generated land need a new world version; existing worlds keep the old shape.
- **Volcano** (`Structures`, `VOLCANO`): keep the cone, and break the tip. Rim height `RIM + 5 * sin(a + seed)`, so one side stands about 10 blocks higher, with a notch 6 wide where the main lava stream leaves. Add 5 ribs 2 blocks high between the streams, so that the black sides show form.
- **Giant tree** (`giantTree`): trunk radius 4.5 at the ground to 2.3 at two thirds, plus 5 roots 8 long. Three visible limbs from y 14 to the four side crowns. Lift one crown by 5 and drop another by 4, so that sky shows between them. Grass on the mound with bare patches.
- **Geyser:** widen the *top* instead of the foot: a crown of falling drops, 5 blocks wide.

### 9. Low mist
In `world.frag`, thicken fog below a height set per kind of land: `fog += uMist * exp(-(height - uMistY) * .25) * (1. - exp(-dist * .03))`, clamped to 1, only where `vLight.x > .5`. Dawn .35, swamp .30, noon 0. It must stay subtle, because it hides the distance.

### 10. Room for all this
- Finish hidden caves on `agent/steady-frames` first. It is the largest saving by far.
- Beyond 48 blocks draw machines still and without teeth: large cog as a ring of about 130 triangles. Beyond 96 blocks only the case.
- From about 300 machines in view: one instance buffer per `Models.Part` with place, turn and light. Until then plain calls are fine.
- Leave out tufts beyond the distances in `HOW_PLAYERS_SEE.md`, rule 8.

### 11. Flame halo
One soft, stepped square, .9 wide, facing the eye, added to the picture (`GL_ONE, GL_ONE`), strength .25 at night and 0 at noon. At most 32, the nearest ones. Only after `agent/fire-light` is merged.

### 12. Borders between kinds of land
Shift the *lookup* of the top block by 0 to 5 blocks of noise, so that snow and grass interlock. Needs a new world version, so do it together with 8.

**Do not do:** real shadow maps, outlines round everything, smooth round models, more polygons on animals or ordinary trees, bevelled blocks in the terrain. They cost much or break the style.

**Order for the single pass:** measure; 1, 2 and 3 together, since they share the fourth byte and `world.frag`; repaint textures *after* that, because colours change with the light; then 5, 4, 6; then the rest.

---

## 4. Budget

Triangles. "Now" is counted by building our own meshes [M] unless marked. Targets are my choice [T].

| Kind of thing | Now | Target | Limit |
|---|---|---|---|
| Whole block, all sides | 12 | 12 | 12 |
| Torch / lantern / ladder | 8 / 16 / 4 | same | 40 |
| Door, both halves | 20 | 92 | 100 |
| Chest | 12 | 114 | 130 |
| Hand and sleeve | 24 | 88 | 150 |
| Tool in the hand | 260-340 | same | 400 |
| Simple machine (shaft, funnel, belt, case) | 12-36 | 12-110 | 150 |
| Showpiece machine (large cog, wheel, press) | 48-504 | 150-416 | 450 |
| Animal | about 200-400 (estimated from its boxes) | same | 500 |
| Future big guardian or boss | - | 800 | 1,500 |

| Per view, 12 chunks | Now | Target | Limit |
|---|---|---|---|
| Land, plains | 929,000 | 600,000 after caves are hidden | 900,000 |
| Land, dense woods | 1,300,000-1,480,000 | 1,000,000 | 1,300,000 |
| Water | 5,000-46,000 | same | 60,000 |
| Machines | varies | 60,000 | 100,000 |
| Animals, 40 in view | about 12,000 | same | 20,000 |
| Hand and tool | up to 364 | up to 430 | 550 |
| Glow, crumbs, rain | not counted | 5,000 | 10,000 |
| Draw calls for machine parts | one per part | under 500 | 1,000, then instancing |

**What the six sketches add in a normal scene:** items 1 to 3 add none. A room with 10 chests, 4 doors and the hand adds about 1,400. A factory with 100 cogs, 20 large cogs and 20 presses adds about 14,000. That is under 2 % of a view, or roughly 0.06 ms by the estimate above.

---

## 5. The sheet

`/home/kragnoth/projects/Jaffa/research/art/expert_polygon_before_after.png`, left before, right after:
1 sun side and cool shade (blood shrine) · 2 crowns with volume (magic forest) · 3 surf (beach) · 4 fist and held block · 5 chest and door · 6 cogs and press.

- Each sketch shows only its own change. Rows 1 to 4 are drawn at 212 lines, coarser than our PS2 look (448).
- The sun in row 1 stands at a fixed place, chosen to show the effect.
- Lights and fog follow the older shader of the built client.
- Source with all exact corner positions: `/home/kragnoth/tmp/claude-1000/s/700981784233/scratchpad/expert_polygon/rig/jaffa/client/Rig.java` (methods `chest`, `door`, `arm`, `cog`, `large`, `press`, `crowns`, `shore`, `shade`). That is a scratch folder and may be cleared; copy the file if it is wanted. The game pictures are in the folder above it.

## 6. Not checked
- Nothing here has run in the game itself. Frame costs are estimates.
- Night, clouds and new firelight were seen only as other people's preview pictures.
- Machines were seen in the hand and in my renderer, not standing in a world.
- Most web sources were read through a summary, as marked. The Team Fortress paper was read as text.
- Motor, crafter, gearbox and wheel are described but not drawn. Their triangle counts are guesses.
- Whether players recognise the new shapes: try the silhouette test, rule 6 in `HOW_PLAYERS_SEE.md`.
