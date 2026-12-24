# The interface: study, critique and design

Written 2026-12-24. Pictures of the plan: `expert_ui_mockups.png` in this folder (12 numbered screens, drawn with our own textures).

**Marks.** [R] read in the source named. [S] only seen in a search summary of the source, page not opened or only a teaser. [T] what I think, or general knowledge that I did not check. [M] measured by me. [C] seen in our code.

## In one minute
1. **Text and frames move to the real resolution of the window.** Today they are drawn into the 448-line picture and then stretched by 1.6, so letters have uneven strokes [C, M]. One interface dot becomes a whole number of screen dots: 3 at 720 lines, 6 at 1440.
2. **One look:** ink outline, bronze rim, dark panel, dusk blue behind things, red pentagon for "chosen". The pentagon is ours; keep it as the sign for choice everywhere.
3. **While you build, everything steps back.** Only what is unusual is shown: free building, quick laying, a machine that lacks something.
4. **An empty, honest start in survival,** and help only for those who are stuck.
5. **Never colour alone.** A tick or cross with green and red, arrows with better and worse, the word with the grade.

# 1. Lessons

## Rules that hold for every game

| Lesson | Source | For us |
|---|---|---|
| Text on a PC at least 18 dots high at 1080 lines, 36 at 2160, counted from the top of `h` to the foot of `g`; players should be able to go to 200 % | [R] [1] | our letters are 9 dots high with their feet: 27 at 720 lines, 45 at 1080, 54 at 1440. A "small" size (18, 27, 36) still passes everywhere |
| Sentence case, not capitals throughout; labels of one or two words are exempt | [R] [1] | our font had capitals only: it gets small letters |
| Lines of at most 80 letters, 1.5 line spacing in longer text | [R] [1] | chat lines stay at 62 letters. Our line step is 10 for 9 dots, which is less than asked: a limit we accept for lists, not for long text |
| Contrast 4.5 to 1 for text and important signs, 3 to 1 for large text and for things that are switched off. Over a picture, measure against the worst place | [R] [2] | table in section 3 |
| A light edge inside a dark edge stays visible on both bright and dark scenes | [R] [2], shown with the signs of a sword-fighting game | every mark in the world view gets both |
| Colour must never be the only carrier of a message; red and green are the usual failure | [S] [3], [R] [2] | signs beside colours |
| Sound for what you *do*; silence or nearly so for passing over things | [S] [4] | click stays, no sound for hovering |
| On-screen teaching: about eight words, mixed into the play | [S] [5] | hints of at most eight words |

## Taking signs off the screen
- **Experts gain, beginners need them.** In a study with a modern shooter, removing the display raised involvement and the sense of control for *expert* players; the authors stress that experience decides. [S] [6] So hints and labels must fade as the player learns, not be there or missing for all.
- **Hiding everything in the fiction is a trap.** A 1998 dinosaur adventure showed health as a tattoo on the body and let a voice guess the bullets; critics called its display-free idea a failure, though admirers still praise the intention. [S] [7] One course on interfaces concludes that a realistic shooter can hardly be both playable and fully free of signs. [S] [8]
- *For us [T]:* the world may tell what it can tell well (turning shafts, a lit furnace, wet soil, the hand). Numbers and names stay signs on the glass.

## Minecraft: what to take and what not
- **Good:** nine slots with number keys; the name of the chosen thing appears for a moment and goes [S] [9]; everything can be done with drag and click [T].
- **Faults that players name:** the recipe book is hard to sort through, its kinds jumbled [S] [10]; it does not match the look of the older windows, reported as a bug to the makers [S] [11]; there is no introduction to the bag [S] [12].
- *For us:* a recipe book needs kinds and search, in the same frame as the rest.

## ARK: what to take and what not
- **Good:** search in every list, sorting, own folders [R] [13]; keys that move a stack, half or one [R] [13]; a second, fuller display only when asked for with a key [S] [14]; one size setting for the display and one for the slots [S] [14].
- **Faults:** its own lead called the old interface clunky when he announced a new one in 2017; that one was then criticised for being hectic and for breaking what had worked. [S] [15] The later remake was still called awkward: a campfire's contents sit behind a wheel menu. [S] [16] Clutter from many bars and message lists at once is my own observation [T].
- *For us:* search, sorting and "more on demand" yes. Never several lists of messages at the same time; never a wheel in front of a chest. And **never break a habit for the sake of looks**: all our keys and clicks stay.

## Other well-known ones
- **A factory game (Factorio).** The bar holds *pointers* into the bag, not things. A slot keeps its picture when the thing runs out, and shows how many you have. [R] [17] Reason given: a bar that stores things falls into disorder. [R] [18] Our bars already work like this [C]; it is right, keep it. Also taken: a history for looking things up [S] [19], and the warning that players could not foresee where a Shift+click goes [R] [18]. So our tooltip *says* where it goes. Its makers also found three windows that cost much time to draw [S] [20]: measure ours.
- **A 2D digging game (Terraria).** One button puts only those kinds into a chest that are already in it; what flies where is shown. [R] [21] We take the button.
- **Loot games.** One team boiled comparison down to three numbers, and worried that this steers people too much. [S] [22] Another keeps the full details behind a setting, because most are not needed most of the time. [S] [23] A large online game writes the name of the grade for colour-blind players. [S] [24]

## Eleven that are easily overlooked
Years are general knowledge [T].

| Year | Game | What was clever | Taken by us |
|---|---|---|---|
| 1987 | Dungeon Master | the pointer is a hand; you click on the world itself. One of its makers asked: why can't I just reach in and pick it up? [R] [25]. It set the paper figure for what is worn [S] [26] | the figure with slots round it; the thing you carry hangs on the pointer |
| 1990 | Loom | no bag, no list of verbs: everything is played as short tunes on one staff. The help on the staff depends on the chosen difficulty [S] [27] | help that can be taken away |
| 1990 | Captive | the paper figure reused for robots [S] [26] | one figure frame for bag and menu |
| 1991 | Another World | no display at all, but an air bar appears while you swim [S] [28] | show a thing only while it matters |
| 1992 | Ultima VII | no borders; every bag opens as its own window where you want it, and shows on the figure. Windows pile up [R] [29] | the world fills the screen. No free windows: they clutter |
| 1998 | Trespasser | health on the body [S] [7] | the warning above |
| 2011 | Dungeons of Dredmor | skills handled like things, one quick bar for all; the old look was clumsy but had character, and they feared losing it [R] [30] | keep the pentagon and the bold ink |
| 2014 | NEO Scavenger | the bag is a real place with a shape of its own; called the best of its kind on PC by one magazine [S, teaser only] [31] | not taken: sorting shapes is work for builders with 1,000 stones |
| 2017 | Cogmind | everything an expert needs is visible without opening a window; labels coloured by state [S] [32] | the state of a machine shows on looking at it |
| 2022 | Unexplored 2 | players asked for more slots; the real trouble was having to choose at the wrong moment. Let them overload and pay later [R] [33] | when weight comes: never block picking up |
| 2022 | Tunic | the instructions are pages of a booklet found in the world [S] [34] | later: pages in the travel book |

A twelfth, **Vintage Story**, opens a handbook on any thing with one key [S] [35]; our R and U already do that from the world.

# 2. Our screens today
Pictures: `scratchpad/expert_ui/before/` (`hud`, `hud_bag`, `recipe`, `recipe_n64`, `shape`, `night`). They are in a folder that is cleared at some point; the new pictures are compared with them in my reports.

| Screen | Good | Trouble |
|---|---|---|
| **All** | one dark frame, fixed grid, works in tests without a window [C] | capitals only; stretched letters; frame one dot thick, so it is weak on bright ground; things have no edge |
| **Display while playing** | pentagon for choice and as crosshair; calm; little on screen | white crosshair vanishes on snow and sky; name plate at the top for every tuft of grass, as large as for a machine; nothing shows *which of four bars* is in use, nor precise, quick, exact; no word when something enters the bag |
| **Bar** | slots tilt a little, own character; counts have an edge | starts with 36 things a survival player does not own; the pentagon hides a neighbour's count |
| **Map** | north up, shade for height, coordinates | no sign for north; heavy black plate under it |
| **Chat** | wraps, fades | large, up to seven lines over a third of the picture |
| **Bag** | bag, bars, recipe and all things at once, one click apart. Better than most | counts run into each other ("80154"); things on slots nearly as dark as their outline; five steps of brown for frame, slot, button |
| **Recipe** | follows ingredients, both directions, green and red | colour alone for "have" and "lack"; "Make one" looks ready when it is not; how many can be made is unknown; much empty space |
| **List** | search, can make | 143 things on four pages without kinds |
| **Chest** | take all, put all | no "put same"; "TAKE ALL" is as easy to hit as anything |
| **Furnace** | fire and bar | which slot is which is not said; time left unknown |
| **Tooltip** | says what Shift does | nothing about the thing itself: no use, no tool strength, no fuel |
| **Shape chooser** | excellent: shows the real shapes | same dark slots |

# 3. One visual system

**Grid.** One dot = window height / 210, rounded down, and at least 1. All positions are whole dots. Steps of 2: gap 2, inner edge 4, slot 18 (17 and 1 between), button 13 high, line 10.

**Frame (`panel`).** From outside: ink 1, rim 1 (light on top, middle at the sides, dark below, as if lit from the upper left like our textures), body. Corners are cut by 2 dots, never round. **Thin frame (`tip`)** for what floats: ink and rim only. The rim of a tooltip takes the colour of the grade.

**Colours**

| Name | Value | Against panel | Use |
|---|---|---|---|
| Ink | `#14110F` | | every outer edge, shadow of letters |
| Panel | `#1E1A17`, 96 % | | body |
| Rim light, middle, dark | `#D8AA62` `#9A7440` `#5E4426` | | frame |
| Text | `#F0E9DA` | 14.3 | |
| Quiet | `#B2A691` | 7.2 | second line, hints |
| Gold | `#F4C654` | 10.7 | titles, chosen result, what is yours |
| Red | `#E23022` | | only the pentagon and what is chosen. Never text |
| Good with a tick or arrow up | `#96D660` | 9.9 | |
| Bad with a cross or arrow down | `#FF8268` | 7.1 | |
| Extra | `#9CC4FF` | 9.7 | properties of loot |
| Button, under the pointer, on | `#4A3B2E` `#6C5742` `#965414` | text on it 8.9, 6.8, 5.9 | |
| Switched off | `#26211D`, text `#8C8273` | 4.2 | at least 3 is asked |
| **Behind things** | `#8E98B8` | | filled slots |
| Empty slot | `#110F0D` | | |

**The slot colour.** Dark slots swallow our outlines; parchment weakens wheat and seeds. I compared all 62 flat pictures of things [M], picture 12:

| Slot | Outline dots less than 20 steps of lightness away | Things that sink in colour (over 35 % of their dots within 18 of the slot) | All dots within 12 steps of lightness |
|---|---|---|---|
| Today `#2B2622` | 53 % | 3 | 13 % |
| Parchment `#C9B58C` | 7 % | 3 | 26 % |
| Warm middle `#968569` | 12 % | 6 | 30 % |
| **Dusk blue `#8E98B8`** | **8 %** | **0** | 36 % |

Our things are warm or grey, so a cool ground separates them in colour. In **grey** the blue is the weakest of the four by the last column: iron and tin plates lie close to it, and only their outline carries them. Therefore every picture also gets a dark edge from the renderer, one third of a dot to a dot wide. Blocks have no outline of their own and gain most. Only *filled* slots are blue; an empty slot is dark, so a glance shows what is there.

**Type.** Our own 5x7 letters, now with small ones, each as wide as it is; figures all equally wide so that columns stand still. One size; titles differ by gold, not by size. Counts have their own 3x5 figures with an edge on all sides: up to 9999 in full, then 12K.

**States.** Under the pointer: lighter. On: amber. Off: flat and grey, and the reason is written near it. Chosen: red with pentagon. Focus by arrow keys *is* the pointer: it jumps to the next thing in that direction, so every screen works without a mouse and a controller needs no second system.

**Signs.** Drawn as letters of the font: tick, cross, arrows, pentagon, endless, key caps, mouse with the button marked.

**Motion.** At most 0.12 s, only for what the player caused: pentagon slides to the new slot. Messages come at once and fade at the end. Nothing pulses.

**Sound.** Click for doing, the same soft one everywhere; nothing for hovering. Making something may use the pick-up sound. No new files needed.

# 4. The screens

**Playing (1).** Bottom middle: bar, nine slots; left of it four small lights for the four bars. Above: name of what is in hand for 2 s. Top middle: what you look at. Right: map, place, coordinates. Lower right: finds, one line for each kind, adding up ("+3 Cobblestone"), at most four, 2.5 s. Lower left: chat, at most five lines while closed, on 70 % ink (letters then have 4.5 to 1 or more even over snow).

**Building (2).** Hidden while you build: the name of plain blocks (it comes after a short look and leaves with the next block laid), finds in free building. Always there: bar, crosshair, map if wanted, and a small plate only for what is unusual: free, precise, quick, exact. Machines, crops and anything with more to say than its name are shown at once and stay.

**Bag (3).** Left bag and four bars, middle the open question, right everything that exists. The middle shows one of: recipe, chest, furnace, **you**. The list has kinds: machines, tools, food, building, and "can make". In survival it opens on "can make".

**Recipe.** Tick or cross on each ingredient. Under it one line that says what is missing or how many you can make. Buttons that cannot work are switched off.

**Chest (4).** Take all, put all, **put same**. **Furnace (5).** Labels at the three places, fuel in words ("Coal for 32 more").

**Tooltip, ordinary (4).** Name; how many in the bag; one or two facts (what the tool digs, fuel for how many, what it is good for); last line the clicks that work *here*.

**Tooltip, loot (6).** Rim and name in the colour of the grade, the grade also as a word and as pentagons (0 to 5, a star for unique, linked pair for a set). Then: numbers with an arrow and the difference to what is worn; extra properties; set with the pieces you have; owners, oldest first, yours in gold; Shift for ranges. Beside it a small plate of what is worn. Unappraised: only what can be seen, and "Bring it to a marking bench". `GearText.lines` already gives the words; the owners need the `origin` field planned in `WORLD_HISTORY.md`.

**You (7) and looks (8).** *Place kept, not built.* The middle of the bag screen, shown when nothing is asked. The figure stands in a frame of its own, 5 wide to 6 high, on a floor, turned by dragging or with two arrows. Four slots at its left: head, body, legs, feet; under it the hand. The same frame, larger, stands on the left of a menu page for looks, with rows of "‹ 3 of 8 ›" and colour patches on the right. `Theme.figure` gives both the same place and arrows.

**Map (9), later.** Full screen on a further press of M, with marks you set yourself. No list of tasks and no percentages (`EXPERT_GAME_DESIGN.md`, lesson 6).

**Menu, new world, pause, settings (10).** Built by the menu session. One column of buttons 106 wide, the first one is "Play on" with the last world. Settings: interface size, view distance, volume, key hints, dark behind text, swaying view.

**First minutes (11).** A new survival player: empty bars. The first of each kind found or made goes to the first empty slot of the first bar; a better tool takes the slot of the lesser one of its kind; nothing the player placed is ever moved. "You can make this now" for seven first things, 4 s each, at least 20 s apart. Creative keeps today's full bars. Saved bars are never changed.

# 5. Hints that go away
- Only for the stuck. A hint waits until its situation has lasted (90 s without a block dug; five kinds in the bag and E never used; a chest looked at for 6 s without opening it).
- At most eight words with the key drawn as a key. One at a time, above the bar.
- Doing the thing by oneself, even before the hint, ends that hint for ever. Each hint appears at most once.
- What has been learned is kept with the player's settings, so a second world does not teach again. One switch turns all of it off.

# 6. Cost
At most 0.3 ms a frame [asked]. All frames, letters and pictures of things go into one list and are sent once. Things are drawn once as models, kept as small pictures, and then cost four corners each. Before and after are measured with `--shot` (last frames of a still view) and stand in my reports.

# 7. Open or not checked
- Nobody but me has looked at this. Two or three people should be asked to find "what is missing for a press" and "which bar is in use".
- The colour-blind check is by calculation in grey only, not with a simulation of each kind.
- Controllers are prepared for by the moving focus, not supported.
- Sources marked [S] were read as summaries. Do not quote them further without opening them.

## Sources
**1** [Xbox guideline 101, text](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/101). **2** [Xbox guideline 102, contrast](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102). **3** [Xbox guideline 103, more than one channel](https://learn.microsoft.com/en-gb/gaming/accessibility/xbox-accessibility-guidelines/103). **4** [Bugnet on interface sound](https://bugnet.io/blog/ui-sound-design-for-indie-games), [Material Design](https://m2.material.io/design/sound/applying-sound-to-ui.html). **5** [Ten tutorial tips from George Fan](https://gamedeveloper.com/design/gdc-2012-10-tutorial-tips-from-i-plants-vs-zombies-i-creator-george-fan); the eight words only from [a reprint](https://gamerboom.com/archives/49128). **6** Iacovides and others 2015, [Removing the HUD](https://oro.open.ac.uk/46759), abstract. **7** [Trespasser](https://wikipedia.com/wiki/Trespasser_(video_game)), [a later defence](https://www.techradar.com/features/jurassic-park-trespasser-walked-so-that-half-life-2-could-run). **8** [Lecture on interfaces](https://www.slideshare.net/slideshow/game-design-2-lecture-7-immersion-through-ui-slideshare/27866402). **9** [Heads-up display, Minecraft Wiki](https://minecraft.fandom.com/wiki/Heads-up_display). **10** [Player feedback on recipe order](https://feedback.minecraft.net/hc/en-us/community/posts/8584497470861-Changing-the-Minecraft-recipes-order). **11** [MC-117543](https://bugs-legacy.mojang.com/browse/MC-117543). **12** [Student project, six players](https://sites.google.com/view/pat-yimtae/personal-ux-project/redesign-minecraft-inventory). **13** [Inventory, ARK Wiki](https://ark.wiki.gg/wiki/Inventory). **14** [Options](https://ark.wiki.gg/wiki/Options), [Game tips](https://ark.wiki.gg/wiki/Game_Tips). **15** [IBTimes](https://ibtimes.com/ark-survival-evolved-v256-update-ui-redesign-revealed-studio-wildcard-2516272), [GameSkinny](https://www.gameskinny.com/k5o6u/the-new-ark-256-update-is-huge-but-why-is-the-community-upset). **16** [Review copy on TapTap](https://www.taptap.io/id/post/6499875). **17** [The new quickbar](https://www.factorio.com/blog/post/fff-278). **18** [Gui improvements](https://www.factorio.com/blog/post/fff-191), one developer's opinion. **19** [Factoriopedia](https://factorio.com/blog/post/fff-397). **20** Friday Facts 348, seen in a search summary only. **21** [Quick Stack, Terraria Wiki](https://terraria.wiki.gg/wiki/Quick_Stack). **22** [Diablo III blog](https://us.diablo3.com/blog/20120910). **23** [Crate forum](https://forums.crateentertainment.com/t/granted-skill-no-description/137033/2). **24** [PC Gamer on colour-blind support](https://www.pcgamer.com/au/colorblind-support-is-coming-to-world-of-warcraft). **25** [The making of Dungeon Master](https://www.filfre.net/2015/12/dungeon-master-part-1-the-making-of/). **26** [Dungeon Master](https://en.wikipedia.org/wiki/Dungeon_Master_(video_game)), and on Captive a line in a search summary. **27** [Loom manual](https://mocagh.org/lucasfilm/loom-manual.pdf). **28** [Another World](https://en.wikipedia.org/wiki/Another_World_(video_game)). **29** [Let's Play, the interface](https://lparchive.org/Ultima-VII-The-Black-Gate/Update%202). **30** [Dredmor's makers](https://archive-gaslamp.dredmor.com/?p=706). **31** [PC Gamer](https://www.pcgamer.com/neo-scavenger). **32** [Cogmind, larger interface](https://www.moddb.com/games/cogmind/news/full-ui-upscaling-part-2-holy-mockups). **33** [Never enough space](https://www.gamedeveloper.com/game-platforms/never-enough-space-redesigning-the-inventory-system-for-unexplored-2). **34** [How the manual was made](https://gamespot.com/articles/how-tunics-cool-in-game-manual-was-made/1100-6507719/). **35** [Crafting, Vintage Story Wiki](https://wiki.vintagestory.at/index.php/Crafting).
