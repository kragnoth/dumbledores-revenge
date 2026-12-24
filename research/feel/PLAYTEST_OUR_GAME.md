# Playtest of our own game

Tested: `d1774a1` (main), then the fixes on `agent/job-A`. Date: 2026-12-24.
Every fact here is [M], measured or seen by the tester, unless marked [G] (general knowledge). Nothing was read elsewhere, so there is no [R].

**In short.** No crash in 9 hidden play runs and more than 80 pictures. The land has the worst problems: some are fixed here, three need a patch
in `Terrain.java` that is ready and tested. After that: the sea floor is black, and `/visit` often shows the wrong thing.

## How to repeat this
    ./gradlew installDist
    play() { xvfb-run -a -s "-screen 0 1280x720x24" client/build/install/client/bin/client --world "t$RANDOM" "$@"; }

All commands below use `play`. Use a new world each time: an old one keeps its first seed. "Before" pictures need a build of `d1774a1`.
Numbers with "per seed" come from a scan of generated land for seeds 1 to 7 and 42: about 300 x 300 blocks round the start, and a
smaller square round the nearest of each landmark and biome. Squares can overlap, so read them as sizes, not exact counts.

## Problems, worst first

### 1. The sea stood upright round snow craters. Fixed here
A crater was always dug dry, even below sea level beside open water, leaving a sheer wall of still water. Seen on 6 of 8 seeds, up to 272 faces.
Now a crater whose edge touches the sea fills up to sea level, and gets no snow rim in the water. After: 0 on all 8 seeds.

    play --seed 42 --view 6 --at -264,52,-483,115,20 --shot crater.png

![before](pictures/crater_before.png) ![after](pictures/crater_after.png)

### 2. Sand hangs in the air over caves. Patch ready
1044 to 3690 sand blocks per seed have air right under them. On three seeds whole slabs hover, touching nothing. Digging beside one makes it
drop in the old code; with real falling sand the ceilings would come down when touched [G]. Check this again on `agent/shapes`.

    play --seed 2 --view 5 --at 358.5,52.5,70,0,-15 --shot slab.png

![slab](pictures/hovering_sand.png)

The patch turns such sand into sandstone. That stops the falling. The few slabs that touch nothing still hover, as rock.

### 3. Caves open into the sea, and the water does not run in. Patch ready
Two of 8 seeds (2 and 6): 12 and 59 faces. Generated water is still until something beside it changes, so it stands like glass.

    play --seed 6 --view 5 --at 336.5,46,-437.5,270,0 --shot cave.png

![cave](pictures/cave_in_the_sea.png)

Also at seed 2: 269,46,-716 and 25,48,-516; seed 6: -823,47,-176.

### 4. The sea floor is black
Light loses a level for each block of water. At 15 blocks nothing is left, so the open sea shows a flat black floor under bright water,
even from 2 blocks below the surface. The lantern glow only reaches 11 blocks.

    play --seed 42 --view 5 --at 60,42,330,0,0 --shot floor.png
    play --seed 42 --view 5 --at 60,46,330,0,50 --shot floor2.png

![floor](pictures/dark_sea_floor.png)

Suggestion: lose one level for every 3 blocks of water (`Mesher`), or fade far unlit things under water to the water colour (`world.frag`).

### 5. `/visit`, F3 and F4 often show the wrong thing
The game puts you above the middle of a biome and turns you north, whatever is there.
- Inside or right against leaves or a hill: REDWOOD on seeds 2, 5, 7 and 42, MAGIC_FOREST on 42. Landmarks too: CRATER_FIELD on 1, OBSIDIAN_ALTAR on 5.
- Looking out of the biome: on every one of the 8 seeds at least one biome. OCEAN shows a swamp shore, JUNGLE on 42 shows sea.

        play --seed 42 --view 10 --visit REDWOOD --shot redwood.png
        play --seed 42 --view 10 --visit OCEAN --shot ocean.png
        play --seed 42 --view 10 --visit JUNGLE --shot jungle.png

![redwood](pictures/visit_redwood.png)

Suggestion for `GameServer.visit`: of the four directions, take the one with the most of that biome in 100 blocks and no solid block in 12.

### 6. Glowing crystals grow in the open. Patch ready
They are meant for cave floors, but 299 to 559 per seed stand under open sky on swamp, beaches and the black shore of the volcano.

    play --seed 42 --view 6 --at -88,54,211,0,25 --shot crystals.png

![crystals](pictures/crystals_in_swamp.png)

### 7. Landmarks cut the hill beside them with a bare wall
The ground is levelled in a circle with no slope at its edge: steps of 6 blocks and more at shrines (4 seeds), crater fields (7 seeds) and an oil pool.

    play --seed 42 --view 6 --at -1088,70,-134,340,15 --shot shrine.png
    play --seed 3 --view 5 --at -492,62,99,90,10 --shot pool.png

![shrine](pictures/shrine_cliff.png) ![pool](pictures/oil_pool_cliff.png)

Not fixed: a slope needs a wider reach, which changes how landmarks look. Suggestion: 6 more blocks of radius that blend back to the land.

### 8. Vines hung from nothing. Fixed here
589 to 1773 per seed. A tree's leaves could not grow where a neighbour's vines already hung, and jungle vines started one step outside a ragged crown.
After: 0 on all 8 seeds. Found by the scan; my two pictures of the spot were too dark to show it. The test is `LandTest`.

### 9. Slime island ponds leaked over the edge. Fixed here
On seed 4 at -214,101,-239 and seed 6 at -142,101,368 the pond stood one block above its bank. The pond now lies one block lower on every island.

    play --seed 42 --view 6 --at 86,112,-150,0,40 --shot slime.png

### 10. Chat text
- Fixed: long answers broke in the middle of a word ("189 BLOCKS N / ORTH-EAST").

        play --seed 42 --view 4 --style n64 --say /what --wait 2 --shot what.png
- `/help` prints 10 lines but only 7 are shown, so `/help`, `/what` and `/give` are missing until you open the chat with T.

        play --seed 42 --view 4 --say /help --wait 2 --shot help.png
- `&`, `;`, `[`, `]` and accented letters have no picture and turn into `?`.

        play --seed 42 --view 4 --style n64 --say "12 & 34; [x]" --wait 2 --shot signs.png

### 11. Map and bag text that does not fit
- From 13 signs on, the position runs over the frame of the map: "-1095 79 -106". "MAGIC FOREST" (12) touches both sides. All three styles.

        play --seed 42 --view 10 --visit BLOOD_SHRINE --shot frame.png
- A count of three digits covers most of the item and the edge of its slot in the bag.

        play --seed 42 --view 3 --page -1 --say "/give crushed_iron 128" --screen iron_plate --wait 2 --shot bag.png
- Flowers, grass and vines are a few dark dots in the item list and in the hover box, hard to tell apart.

        play --seed 42 --view 4 --screen crushing_wheel --shot list.png

### 12. Digging the ground from under a flower destroys the flower
No drop appears. Breaking the flower itself does give one. The test is in `agents/notes/job-A-bugs.md`.

### 13. Small things in the distance
- Black specks at the edge of the view: cave walls at the last loaded chunk fade to black, not to the sky colour. Lower left of `slime.png` above.
- A far slime island turns into one flat pale shape on a blue sky, strongest in N64, because fog has the colour of the horizon.

        play --seed 42 --view 10 --style n64 --visit SEA_PAGODA --shot pale.png

### 14. Pictures from `--shot` have a wrong map
Without `--wait` the map is empty or still shows the start, because it only redraws when time passes. In play it is right. Add `--wait 1`.

    play --seed 42 --view 5 --at -29.5,51,343.5,330,0 --shot nomap.png

## Speed
4 processor cores, no graphics card (Mesa llvmpipe), 1280x720, nothing else running. Only compare rows with each other; a real card will differ [G].

| Place, view 10, seed 42 | PS2 | N64 | 3DS |
|---|---|---|---|
| Plains, ms per frame | 100 | 82 | 81 |
| Redwood, ms per frame | 251 | 209 | 195 |

- Dense leaves are the slow spot: about 2.5 times the plains with only 13% more chunks.
- `play --seed 42 --view 10 --smoke 25`: 447 frames, 18 a second.
- Making land: 1.3 to 2.1 ms per chunk, worst 4.8 ms. The fixes made no difference beyond noise.
- Finding a place for `/visit` or `/what`: 5 ms at worst over 8 seeds. No hitch there.

## What was fine
- `--smoke 20 --view 4` on seeds 1, 2, 3, 4, 5, 6, 7 and 42: all "smoke ok", 95 actions each, no error. These ran three at a time, on this branch after the land fixes.
- All 9 biomes and 10 landmarks in all three styles, seed 42, view 10: 57 pictures, all looked at. All 19 places exist on all 8 seeds.
- No plant, cactus or lily pad without its support on any seed. No half-cut landmark or tree found.
  Besides the sand slabs only a few loose bits of 1 to 3 stone or grass blocks float, on 5 of 8 seeds, mostly in caves.
- Pagoda, giant tree, volcano, geyser, altar and slime island are whole and easy to recognise.
- The inventory and the 5x5 recipe fit and can be read in all three styles.
- Volcano lava and the oil column also stand upright. That looks intended, so it is not counted as a fault.

## Not tested
- Walking, jumping, mouse and keys by hand: there is no screen here, and the smoke robot stands on one spot.
- The chest screen and running machines: no command line option gets there. The unit tests for them pass.
- Slabs, stairs, slopes, fences and the new falling sand: that code was not in this checkout.
- Long sessions, saving under load, a real graphics card, sound (there is none yet).
