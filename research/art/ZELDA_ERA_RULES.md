# Landscape rules from an N64-era adventure game

Rules and numbers for our own drawings and world generator. Nothing from the source may be copied, traced, scaled down or recoloured into `art/`.

## 1. Source and licence
- **Studied:** https://github.com/GhostlyDark/MM-Reloaded-2S2H, an HD repaint of the textures of *Majora's Mask* for a PC port. Archived; work moved to GhostlyDark/MM-Reloaded.
- **Licence: none.** No licence file, none in the README, and GitHub reports none, so no permission to reuse is given. The art also derives from Nintendo's. Reference only.
- **Local copy:** `sourcecode repos/mm-reloaded/` (git-ignored). Only outdoor scenes, landscape objects and skies: 1,144 PNGs of about 10,000 files.
- **What the files show:** textures, plus each original's size and storage format (`manifest.json`).
- **What they do not show:** models, vertex colours, fog, scroll speed, texture repeat. Notes on those are marked **[GK]** (general knowledge, not checked here).
- **Accuracy:** I shrank each HD texture to its original size before measuring. The colours are therefore the repainter's version, before the game multiplies in its own light.

Terms: **L** = CIE lightness, 0-100. **Spread** = standard deviation of L in one tile. **Feature** = typical width of a light or dark patch, in texels. "Ours" = our current tile measured the same way.

## 2. Main findings
1. **32x32 is their normal size too.** 39% of the 690 distinct scene textures are exactly 32x32; 83% have 2,048 texels or fewer (32x64); none exceed 8,192.
2. **Shape survives 32x32, photo grain does not.** At native size, cobbles, planks, masonry, ice and ridged bark still read. Fine grass, ivy and gravel turn to noise. Our flat, drawn style is the right answer; do not add grain.
3. **Ground is quiet, walls are loud.** Median spread: dirt and paths 4.4, grass 6.3, bark 9.6, rock 10.4, poison water 17.
4. **Each region has few materials.** Most scenes hold 10-55 textures including buildings and props; 86% of textures appear in only one of the scenes fetched. Three or four ground materials make a place.
5. **Grey textures get their colour later.** 22% of scene textures are greyscale (snow, rock, tree cards, foam, masonry), so one drawing serves several regions. Our biome tint does the same; extend it to rock and masonry.
6. **Borders between materials get their own art** (section 4). This is the biggest thing we lack.

## 3. Rules by material

| Material | L (5%-95%) | Spread | Feature | Ours: L / spread | What to do |
|---|---|---|---|---|---|
| Grass | 42-67 | 6.3 | 2.8 | 41 / 3.1 | Keep ours calm. Add 2-3 variants with soft patches 8-12 px wide, L +/-4 |
| Dirt, path | 48-64 | 4.4 | 4.0 | 34 / 9.6 | Keep our clods for dug dirt; add a separate pale, flat **path** tile |
| Sand | 67-87 rippled, 87-93 flat | 6.2 / 1.9 | 3.3 | 88 / 3.1 | Good. Add a flat variant so ripples do not cover everything |
| Rock, cliff | 35-67 | 10.4 | 3.7 | 58 / 5.4 | Stone is too quiet for tall cliffs; add a banded cliff face |
| Snow | 77-90 | 2.6-3.5 | 2.6 | 98 / 1.6 | Lower to L 90-94 so highlights and sky stay brighter than the ground |
| Ice | 48-92 | 10-11 | 6-7 | none | Big soft patches, few lines |
| Fresh water | 26-57 | 9.4 | 2.7 | 43 / 5.8 | Dark base with a thin pale net |
| Bark | 19-54 | 9.6 | 3.3 | 36 / 14 | Good. Vertical detail about twice as strong as horizontal |
| Leaf mass | 12-44 | 8.8 | 2-4 | 31 / 11.7 | Darkest thing in daylight; keep below the grass |
| Masonry | 23-61 | 9.4 | 4.2 | 50 / 13 | Courses of uneven width, 4-6 per tile, dark joints |
| Planks | 28-61 | 10.4 | 3.6 | 52 / 11.5 | Good. Give each board its own lightness |

- **Tone count:** 4-6 lightness steps (4 L each) on ground and 9 on rock and bark. Our 5-step ramp covers this.
- **Hue shift, foliage:** shadows are bluer green, lights yellower, by 10-25 degrees (for example hue 97 to 74, 94 to 79).
- **Hue shift, earth and rock:** almost none, 0-5 degrees. Shading is by lightness. Saturation is low: 11-30%.
- **Hue shift, water:** highlights are greener by about 7 degrees and less saturated (24% to 18%), so sparkle reads pale, not bright blue.

**Rock and cliffs.** Ground detail has no direction (vertical against horizontal change 1.0). Cliffs do: 2.0-4.1 for layered faces, 0.6-0.7 for faces with vertical runnels. Pick one per region. Use 4-5 bands per 32 px, uneven in thickness, dark undersides. Large light and dark areas are allowed on cliffs (up to 47% of contrast) but not on ground (7-19%), because cliffs repeat less.

**Water.**
- Calm fresh water: a net of pale curved lines, cells about 6-10 px, over dark teal.
- Open sea: long horizontal bands (feature 6-8 px, direction 1.7) in light turquoise, L 57-87.
- Separate grey cut-out layers hold foam and wave streaks to lay over the base.
- Falls: narrow 32x128 strips, vertical streaks, soft side edges, plus a foam sheet and ripple rings at the foot.
- **[GK]** Water was often two copies of a tile scrolling in different directions, one with alpha. For us: base at 1 px per 8 ticks, foam overlay at another angle, about half as fast.

**Poison and lava.** Poison uses the same drawing in purple and in green, with near-white sparks and spread 17, the highest measured. Lava here is flat orange (L 53-75) with thin light veins, much calmer than our crust-and-crack tile. Keep ours; use the calm version for large lakes.

**Foliage cards.**
- Coverage grows downwards: tall grass fills 5% of the top quarter, 68% of the second, 99-100% below. Our tuft is thinner; make a dense variant for meadows.
- Trees and bushes: 48-78% filled, ragged top, darkest near the base (mean L about 20-25).
- Conifers and palms are stored as a **half**, mirrored at the trunk. Hanging plants thin out downwards: 66%, 28%, 15%, 8%.
- A single card often holds a small group (3 trees, or 2 kinds of bush) with grass at the foot.

## 4. How edges and repeats are hidden
- **Cliff top:** the cliff tile has grass painted in, 4-8 px at the top with uneven blades, and sometimes a 3-5 px strip at the foot. We have the top fringe; add the **foot fringe** where a wall meets grass.
- **Snow, sand or ice against rock:** one-directional blend tiles. The new material covers 15-35% of the tile with a lumpy edge, no straight line.
- **Loose edge sheets:** grass, snow and path borders with a ragged alpha edge, laid over the neighbour.
- **Paths:** a strip with grass creeping in along both long sides, 3-5 px deep.
- **Dark ends:** tunnel mouths and cave walls fade to black inside the texture. Our light engine already does this.
- **Tree base:** separate bark tile whose lower 40% turns into root folds.
- **Tiling:** ground quarters differ by only 2-3 L, cliffs by 6. Our tiles are within this.
- **[GK]** Vertex colours carried large soft light and dark areas across many tiles. For us: a slow noise (period 24-40 blocks) that shifts grass tint by +/-5% lightness.

## 5. What suits us and what does not

**Use:** quiet floor against loud wall; region-specific rock; edge fringes; root-flare trunks; pale paths; dark teal fresh water and bright turquoise sea; grey tiles with tint; group cards; distant silhouettes.

**Do not carry over:** photo grain; soft alpha edges (our shader discards below 0.5, so draw ragged hard edges); 64x64 and 32x128 one-off sheets; baked light and shadow; textures stretched over large slopes (our faces are always 1x1); carved faces, emblems and mural motifs, which are the game's own designs.

**Framebuffer:** with our 70 degree view a block fills fewer than 32 pixels beyond about 5 blocks at 240 lines, or 10 blocks at 448, so 1 px detail fades there. Put the material's identity in features of 4 px or more. The 31-level N64 mode merges very close tones: keep ramp steps at least 4 L apart.

## 6. Palettes per region, mapped to our biomes

Measured dark-to-light samples:

| Region type | Samples | At a glance |
|---|---|---|
| Open field | grass #788723 #8B9834 #9EAB48; path #7C6F50 #948564 #AC9C79 | yellow-green, pale path, dark tree line behind |
| Swamp | ground #2D2413 #493B24 #6B593D; moss #495F2F #7D8A4B #C8BF6F; water #27403F #42625F #6A9891 | brown and olive, no clean green, dark water |
| Snow mountain | rock #605644 #8F8269 #B3A68C; ice #3B7696 #84B4D0 #B4DEF0 | warm brown rock against cold blue ice |
| Coast | sea #2695A0 #44C9CB #91EBEC; rock #605A4E #898069 #D0C5A7; coral #73AAB6 #BE698A | light turquoise, banded pale cliff |
| Canyon | rock #A28A62 #C6AA79 #E7C78F, shade #684D2C #8C7041; old masonry #5E4F34 #A78F62 #CDB885, blue-green blocks #4A686A | one tan family for ground, wall and building |
| Overgrown ruin | #222612 #2F331A #383E22 | nearly black-green, red or orange accents |
| Dream meadow | #7BCC2D #C4EF57 #F0FC87 | far brighter than anything else |

**Sky:** sky images here are 128x64: a flat upper half, then a pale, warm band over the lowest third. They are recoloured by the game, so their hues mean nothing. Skies and fog below are **our own choices**, not measurements.

**Problem in our set:** PLAINS, FOREST, REDWOOD and OCEAN nearly coincide. Grass differs by only 0-6 (CIE76 distance; about 10 is clear at a glance), and water is identical. Proposed values raise the median distance between biomes from 18 to 24 for grass, 12 to 26 for water, 10 to 22 for high sky.

| Biome | Grass | Leaves | Water | Sky high | Sky low | Idea |
|---|---|---|---|---|---|---|
| PLAINS | #4A6A20 (keep) | #38521B (keep) | #2C6A8C | #74A8F1 (keep) | #C3D8EC | the user's chosen greens; water slightly greener |
| FOREST | #38591D | #2B4519 | #2A5F70 | #6C9FDB | #A9C6BC | darker, green haze |
| SWAMP | #5C5A27 | #3B451F | #47684F | #87998A | #B2B28C | brown-olive, sallow haze |
| DESERT | #8A7A38 | #66662A | #2F7F8A | #8DB8E0 | #E8CFA0 | tan horizon joins sky to rock |
| SNOWY | #56705C | #2A4A38 | #3A6CB0 | #5B8FE0 | #DCE8F7 | deepest blue sky, cold shadows |
| REDWOOD | #5A5F2A | #2F4822 | #2B5A66 | #8AA6BE | #CCCBB8 | needle-brown floor, mist |
| JUNGLE | #3E7C1A | #205A24 | #1F7F76 | #5AA6D6 | #BFE2C6 | bluish leaves over bright grass, teal water |
| OCEAN | #4F7024 | #35591C | #1E7C9C | #5FACF2 | #C4E6EE | turquoise, clear air |
| MAGIC_FOREST | #2F7A5E | #2A5866 | #4E5CB4 | #7F8AE2 | #D8BEE8 | the only violet biome |

Not yet seen in the game. Horizon colour is also our fog colour, so check SWAMP and DESERT at N64 fog distance first.

## 7. World features (our own designs and names)
1. **Ribbon Bluffs:** where land drops 4 or more blocks, the face shows bands 1-3 blocks thick, chosen by height plus slow noise, with colours per biome (tan, grey-brown, chalk). Needs 2-3 rock blocks. Blasting exposes the same layers inside.
2. **Trodden Ways:** pale paths 2-4 blocks wide that wander between landmarks, following gentle slopes, with grass creeping in at the edges and a marker stone every 40-60 blocks.
3. **Sour Mere:** swamp basin with a violet pool, dead leaning trunks and raised root walkways. Break the plug at the spring head and the pool slowly turns clear.
4. **Thaw Hollow:** round green dell 20-30 blocks wide in snow land, with a warm pool in the middle. Rings run grass, bare rock, patchy snow, then full snow.
5. **Glass Curtain:** frozen fall on a snow cliff; blue ice 1-3 thick hides a shallow cave. It melts near fire and shatters with TNT.
6. **Painted Shelf:** sea terrace 3-6 blocks deep with coral heads in two or three colours, sand lanes between and a sharp drop beyond. Water is lighter over shallow sand.
7. **Mason's Gulch:** dry canyon in tan rock with stepped walls built from the same stone, half buried, with one odd blue-green course that marks the hidden doorway.
8. **Hollow Elder:** fallen or cut giant trunk 7-9 blocks thick with flared roots; walk through the hollow. Moss on top, vines at the mouths, a pool in the stump.
9. **Greened Court:** small roofless ruin in jungle or forest. Moss covers the lowest third of the walls, leaves hang over the top third, and a few red flower tiles lie in the floor.
10. **Veil Falls:** a stream leaves a cliff in 1-3 strips, with foam at the foot, a round pool and a ledge behind the water.
11. **Far Line (rendering):** a low silhouette at the fog edge, coloured halfway to the fog: rounded trees, conifers, sharp peaks or snowy ridge. The source has a separate strip for each. Choose by the biome in that direction.

Build first: 1, 2 and 6. They change every view and need few new blocks.

## 8. Low-polygon plants and rocks
Seen in the textures:
- **Conifer:** half image, 32x64, mirrored; five or six drooping tiers, widening downwards, 38-48% filled. The snowy one is the same shape with white on the upper sides.
- **Broad palm or fern:** a single long leaf (32x128), or a half fan, repeated round the stem.
- **Bare tree:** a trunk tile plus one flat branch card; no twigs as geometry.
- **Trunk:** three tiles are enough: ridged bark, root flare, cut end with rings.
- **Boulder and cliff** share the same rock tile, so rocks belong to their region.
- **Flower:** 3-6 heads on one 32x64 card with 3-4 broad leaves at the base.

**[GK]**, as starting points:
- Tree: 6-sided trunk (12 triangles) with 3-4 crossed leaf cards or a low cone; 20-60 triangles in all.
- Boulder: 12-24 triangles, flat base sunk 10-20% into the ground.
- Tufts: 2 crossed cards. Bushes: 3. Darken the bottom vertices to about 60% so plants sit on the ground.

## 9. Not checked
Real fog and sky colours, model shapes and water speed (absent from the files); interiors, dungeons and other scenes that were not downloaded; the proposed colours inside the game.
