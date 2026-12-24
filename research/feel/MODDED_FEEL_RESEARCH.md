# Weight and feel of modded combat, tools and trees

**This is reading, not playing.** Nobody ran Minecraft or a mod for this, and no sound was heard. Nothing here is marked [M].

**How it was read, and why that matters.** The mod sites, wikis and forums could not be opened from the work machine: its network blocks them. Everything came from
a web search tool that returns summaries and short extracts of those pages. So [R] here means "read in a search extract of the linked page", not "read the whole page".
Check a number at its link before relying on it. Player opinion is thin: a few forum threads and bug reports, no counts, so no share of players is claimed.

- **[R]** read, with link. **[G]** general knowledge, not checked. **Sum** is arithmetic on an [R] number.
- **Pick** is our own proposal, not a fact about any mod. Every pick needs trying in the game.

## The findings that matter most
1. **Short wind-up wins.** Better Combat halved its own, from 50% to 25% of the attack cooldown, so attacks start sooner. [R] [1.5.1 notes][bc151]
2. **A weapon must never take over a tool.** Its clearest complaint in what we found: axes attacked instead of cutting wood, and people asked how to switch it off for axes and shovels. [R] [#163][bc163], [#566][bc566]
3. **The fall is timed to its sound.** One tree mod sets the length of the fall so the trunk lands exactly on the recorded thud: 3.15 s or 6.30 s. [R] [PeterWolf 1.1.7][pw]
4. **Protect what people placed.** Good tree mods remember placed logs, or need leaves on top before they call it a tree. [R] [Profet's Timber][timber], [FallingTree][ft]
5. **Cave-ins divide people, so they come with switches.** In Vintage Story, forum posters say they are off until a world turns them on. [R] [thread][vsshore]
6. **Camera motion gets turned down first.** Microsoft's guideline: leave out shake and bobbing, or let players turn them off. [R] [XAG 117][xag]
7. **Machines please because the work is visible.** Reviewers praise Create for having every step happen in the open. [R] [CBR][cbr]

## 1. Swings: Better Combat and relatives
**Seen**
- Each weapon has its own combo, range and hit shape, set in data files. [R] [project page][bc]
- A slash covers an arc in front, a stab reaches straight ahead, and one swing can hit several enemies. [R] [mod site](https://bettercombatmod.com/)
- Version 3.1.0 added weapon trails. [R] [changelog][bclog] A mark shows when a creature is inside the hit shape. [R] [9Minecraft](https://www.9minecraft.net/better-combat-mod/)

**Heard**: no useful description found. A whoosh on the swing and a separate thud on contact is the usual pattern. [G]

**Felt and timed**

| Thing | Number | Source |
|---|---|---|
| Wind-up, older / since 1.5.1 | 50% / 25% of cooldown, server setting | [R] [1.5.1][bc151] |
| Vanilla sword, full recharge | 0.625 s (speed 1.6) | [R] [guide][vcombat] |
| Vanilla axes, full recharge | 1.0 s to 1.25 s (speed 1.0 to 0.8) | [R] [guide][vcombat] |
| Vanilla mace, full recharge | 1.67 s (speed 0.6) | [R] [guide][vcombat] |
| Sword wind-up, older / newer | about 0.31 s / 0.16 s | Sum |
| Slow axe wind-up, older / newer | about 0.63 s / 0.31 s | Sum |
| Two weapons at once | 20% faster, hands take turns | [R] [project page][bc] |

- You walk slower while swinging; the server sets how much, and later versions set it per swing. [R] [project page][bc], [changelog][bclog]

**Loved**: guides praise the flashy, Minecraft Dungeons style fights over the plain base game. [R] [Sportskeeda][bcsk] That is a writer's view, not a poll.

**Switched off or changed, and why**
- Axes and shovels as weapons, because the swing got in the way of work. Pickaxes from another mod had the same trouble. [R] [#163][bc163], [#566][bc566], [other mod](https://github.com/tiigerbones/hephaestusexpansion/issues/2)
- An early version dropped the built-in axe support so players could remove it more easily. [R] [1.0.10 notes][bc1010]
- Hold-to-attack and swinging through grass are the player's own settings. [R] [project page][bc]

**The cooldown lesson from Minecraft 1.9.** Critics said waiting stretched fights and broke combos. Others liked the end of spam-clicking but not how it was done.
[R] [Sportskeeda](https://sportskeeda.com/minecraft/top-5-annoying-minecraft-features-2022), [forum][mc19f] Later test versions made attacks faster and let you hold the button. [R] [report][mctest]

**Heavier style: Epic Fight.** Moves lock you in place, and dodging and guarding cost stamina; an empty bar leaves you stuck in the enemy's combo. [R] [comparison](https://minecrafthub.io/articles/epic-fight-vs-better-combat)
One guide says network delay makes that feel punishing. [R] [guide][ef9] For a building game that is too strict. **Pick**: never lock movement.

## 2. Hit pause and camera
- Epic Fight - Impactful adds a freeze and shake per weapon type or per move. [R] [Modrinth](https://modrinth.com/mod/epic-fight-impactful)
- Impact Frames has a "no freeze" mode. [R] [Modrinth](https://modrinth.com/mod/impact-frames-pvp) Whole mods exist only to remove the shake from being hurt. [R] [No Hurt Cam](https://modrinth.com/mod/no_hurt_cam)
- Developer tutorials suggest a freeze of about 60 to 120 ms; longer feels like lag. [R] [Godot tutorial][hitstop] This is habit, not a standard.
- One developer added a switch for it because some players dislike it. [R] [itch.io list, exact post not confirmed](https://itch.io/post/13671079)
- Camera Overhaul leans the view when you strafe or turn and tips it on jumps and falls. Each part can be weakened, turned off or reversed. [R] [guide](https://minecrafthub.io/mods/camera-overhaul)
- Minecraft has sliders for damage tilt, view stretch and distortion; bobbing was missing from its accessibility page until a report was fixed. [R] [MC-270981](https://bugs-legacy.mojang.com/browse/MC-270981)
- Halo Infinite is Microsoft's example: separate 0-100% sliders for shake, blur and speed lines. [R] [XAG 117][xag]
- **Pick**: freeze only the tool and the thing hit, never the world, other players or the view. That also works online, where one player's pause must not stop the server.

## 3. Machines: Create
**Seen**
- The press, the item and the belt are all in the world; nothing hides in a menu. [R] [CBR][cbr]
- A powered saw that cuts a tree's log brings the whole tree down, faster at higher speed. [R] [wiki](https://createmodminecraft.miraheze.org/wiki/Kinetic_Components)
  Another wiki says 2x2 trunks are an exception. [R] [Fandom](https://create.fandom.com/wiki/Mechanical_Saw)
- Too much load stops the **whole** network. Goggles and a gauge show load and speed. [R] [wiki](https://create.fandom.com/wiki/Kinetic_Stress), [guide](https://mintlify.wiki/Creators-of-Create/Create/concepts/stress-system)

**Heard**
- Cogs rumble and machines clatter; players can turn that off or cap its volume, in the game. [R] [settings page](https://create.fandom.com/wiki/Configuration)
- The press was made quieter on wool and belts, and a constant-noise bug when stopped was fixed. [R] [press page](https://createmod.wiki/index.php?title=Mechanical_Press)

**Timed**, from a fan guide for 6.0.8, approximate: [R] [Create France][crfr]

| Speed (turns a minute) | 16 | 32 | 64 | 256 |
|---|---|---|---|---|
| Full press cycle | 6 s | 3 s | 1.5 s | under 0.5 s |

The stamp lands halfway through the cycle. [R] [same guide][crfr] Our `Rules.workRate` says about 2.5 s at 32, close to that. [R] `core/src/main/java/jaffa/core/Rules.java`

**Loved**: visible steps, no black boxes, and a working farm that is also a handsome building. [R] [CBR][cbr]

**Switched off**: machine sound. One report blames it for heavy slowdown near a steam engine, mostly together with an echo mod; muting brought the speed back. [R] [#3538](https://github.com/Creators-of-Create/Create/issues/3538)
**Pick**: one sound per group of machines, not one per cog.

## 4. Trees

| Mod | What you see | Chops and time |
|---|---|---|
| HT's TreeChop | log is cut in stages, then all of it comes down [G] | grows slowly with size (logarithm); a listing says 3-4 for oak, 10-15 for tall spruce [R] [Modrinth][tc], [listing](https://www.minecraftyard.com/hts-treechop-mod/) |
| Dynamic Trees | cut tree topples; can hurt what it hits | fall can be turned off; damage multiplier 1.0 [R] [0.8.2 notes][dt], [settings](https://github.com/Fyreek/MC-Pack/blob/master/config/dynamictrees.cfg) |
| PeterWolf's | animated topple with a synced thud | 3.15 s or 6.30 s [R] [1.1.7][pw] |
| Physics Trees | falling tree can knock down the next | not found [R] [CurseForge](https://www.curseforge.com/minecraft/mc-mods/physics-trees) |
| Enhanced Falling Trees | pretend fall with chips and sound, to stay fast | fall speed and lying time are settings [R] [CurseForge](https://www.curseforge.com/minecraft/mc-mods/enhanced-falling-trees) |
| ChopChopChop | progress, then instant or animated | player's choice [R] [Modrinth](https://modrinth.com/mod/chopchopchop) |

**Heard**: the thud matters enough that PeterWolf's builds the fall around it. Dynamic Trees 0.8.2 listed the *missing* fall sound as a known fault. [R] [notes][dt]

**Felt**: danger with a fair start. PeterWolf's does no damage in the first 35% of the lean and keeps leaves nearly harmless (2 at most; trunk 6). [R] [1.1.7][pw]

**Valheim, for comparison**
- Players love chain reactions and roll logs on purpose to fell harder trees. [R] [thread][vh1]
- They dislike logs that push like feathers and then hit like titanium: weight that does not match the harm. [R] [thread][vh2]
- One player reports that logs do not harm buildings. [R] [Steam, exact thread not confirmed][vh3]

**Switched off or complained about**
- Bits left floating on large trees; neighbours' leaves vanishing. (Comments on Bedrock add-ons, so weak evidence.) [R] [MCPEDL](https://mcpedl.com/tree-capacitor-addon-lumberjack/), [MCPEDL](https://mcpedl.com/vein-miner-tree-capacitor-with-leaf-capacitor/)
- The whole effect, for one log: hold sneak to cut normally. [R] [TreeChop][tc], [FallingTree][ft]

**How they protect houses**
- Placed logs are remembered and left alone, on by default; land claims are checked for every block before the fall. [R] [Profet's Timber][timber]
- A log stack without a leafy top is not a tree. [R] [Profet's Timber][timber], [FallingTree for Bedrock][ftb]
- Size limits: 100 logs on Bedrock. [R] [FallingTree for Bedrock][ftb]
- A command guards 5x5x5 around you. [R] [Timber & VeinMiner](https://modrinth.com/datapack/timber-veinminer)

## 5. Cave-ins and falling blocks

| Game or mod | Starts when | What holds it | Warning |
|---|---|---|---|
| TerraFirmaCraft TNG | raw rock is mined; checks 9x9x5 | beam covers 4 blocks each way, 1 up and down; posts up to 5 apart [R] [wiki][tfc] | not found |
| Vintage Story | rock gets unstable, then is disturbed | full blocks or a floor-to-roof pillar; not fences, walls or slabs [R] [thread][vscave] | instability in percent |
| Collapsing Caves | natural event while mining | rules, and it tells you which one stopped it [R] [Modrinth][cc] | shake, rumble, 3 s with nothing falling (see Doubts) |
| Cave-Instability | chance, with a set delay | floor-to-roof pillar within a radius [R] [Modrinth][ci] | dust and thuds as debris lands [R] [project page][cigh] |
| Simple Block Physics | a block is placed, stepped on or loses a neighbour | support strength setting [R] [CurseForge][sbp] | none found; page warns it can wreck builds |

- In TerraFirmaCraft TNG falling rock breaks beams, which can start the next collapse. [R] [wiki][tfc]
- **Looks only**: Physics Mod turns broken blocks into tumbling pieces and is mostly visual. How long pieces last is the first thing to lower when it runs slowly. [R] [guide][pm], [guide][pm2]

**Loved**: one Vintage Story player finds cave-ins stressful yet calls living underground a fun challenge; another mines faster once they know the rules. [R] [thread][vscave]

**Disliked or switched off**
- Rules that look random: players ask why rock at 100% unstable does not fall. [R] [thread][vsnot]
- Beams that count by distance even when they touch nothing. [R] [#10513][vsbeam]
- Lost ore. TerraFirmaCraft's developer refused to make ore fully safe, as the risk was the point. [R] [old thread][tfcore] Its Plus version has settings for cave-ins, for how often, and for ore loss. [R] [settings][tfcplus]
- One modpack fork turned off all collapses and slides, and had to set the chances to zero because one switch was not obeyed. [R] [change request][tfg]
  **Pick**: one switch that truly stops everything, with a test for it.

## 6. Movement
- **Combat Roll**: key R, 3 blocks, 4 s between rolls. Safety from hits during a roll is off unless the server turns it on. [R] [Modrinth][roll]
- **ParCool**: vault, slide, wall run, cling, roll. Big moves drain stamina; empty means a rest. [R] [guide][pc9]
  - Alt+P turns off single moves, Ctrl+P all of it; servers can ban a single move. [R] [guide][pcg]
  - Camera turns in rolls and vaults have their own settings. [R] [wiki][pcw]
  - Cling and vault sit on the right mouse button by default. [R] [input notes][pcd] In our game that button places blocks, so the same choice would misfire.
- **Footsteps**: Presence Footsteps gives each material its own step, with a separate volume for leaves and a switch for everything. [R] [Modrinth][pf], [1.9.2][pf2]
- **Echo**: Sound Physics Remastered bends and muffles sound through blocks. [R] [Modrinth][spr] See the slowdown report in section 3.
- No thread explaining why people remove movement mods was found. That is a gap, not a sign that nobody does.

## Swing timing for Jaffa (picks)
What others publish: a pixel-art animator times a light weapon at about 400 ms, a middle one at 550 ms and a hammer at 800 ms, of which 250 ms wind-up and
300 ms recovery. [R] [SLYNYRD][sly] A lecture has the light blow landing after 14 frames and the heavy one after 36, [R] [notes][lect] which is 0.23 s and 0.6 s at 60 frames a second (Sum).
Heavy weapons need slower wind-up and follow-through, but the strike itself stays fast; too much wind-up feels like lag, too much recovery like being stuck. [R] [Charios][char]
A Better Combat add-on gives its sword a 120 degree arc. [R] [add-on page][bcars] No published figures for pickaxe or hammer in Better Combat were found.

| Tool | Wind-up | Strike | Recovery | Total | Arc | Hit pause | Shove |
|---|---|---|---|---|---|---|---|
| Pickaxe | 80 ms | 60 ms | 160 ms | 0.30 s | narrow, downward | none on soft ground, 30 ms on the last hit | small |
| Sword | 120 ms | 80 ms | 300 ms | 0.50 s | 120 degrees, flat | 40 ms | medium |
| Axe | 220 ms | 80 ms | 400 ms | 0.70 s | 90 degrees, slanting | 60 ms, 100 ms for the last chop | large |
| Hammer | 280 ms | 80 ms | 540 ms | 0.90 s | narrow, overhead | 80 ms | largest, plus a small ring of dust |

- The strike is equally quick for all; weight sits in the wind-up and, even more, in the recovery. Walking, turning and jumping stay free throughout.
- The last third of the recovery can be cut short by the next click, a block placed or a tool change.

## Ranked list for Jaffa
Most gain for least risk first. Numbers are **picks** to start tuning from. All sound and art is our own.
Already settled, as passed on by the main Jaffa session on 2026-12-24, so not reopened here: only sand and gravel fall; buildings never cave in; logs placed by players
never fall; a cut trunk topples away from the cutter while limbs drop.

**1. Rules that protect builders** (first, because every later item can wreck a build)
- A tree is: natural trunk, natural leaves on top, under a size limit. Anything else breaks one block at a time. This needs a record of placed logs;
  old worlds have none, so there a log without leaves on top counts as placed.
- A falling tree breaks nothing that was placed. Logs that land there turn into items.
- Hold left Shift: always exactly one block. It is already our "build against it" key, so it means "careful" everywhere.
- World switches for tree falls and tree damage, obeyed by the server, each with a test that "off" stops all of it.

**2. Weight through sound**
- Layers: a sharp tick, a body by material, and a low thump that grows with the tool. All start at the same instant. [R] for the layering: [Violet Recording][viol], [Exputer][expu]
- Short whoosh for quick blades, longer for large tools; [R] [Exputer][expu] none for quick digging. No silence at the start of a file: a few milliseconds already feel late. [R] [Violet Recording][viol]
- Vary pitch by about 10%. Separate volumes for tools, machines, steps and surroundings. Limit how many machines sound at once.

**3. Wind-up: short, and never late**
- Use the table above. The swing starts in the same frame as the click, holding the button repeats, and an early click is remembered.
- Digging stays at one block each 0.22 s (`REPEAT` in `Main.java`) until tools exist. The swing decorates digging; it must not slow it.

**4. Swing arcs**
- Trail: a pale jagged crescent for 2 to 4 frames, as in `research/notes/devlogs/01.md`. Wide for sword, slanting for axe, short for pick, none for shovel.
- **Aim decides.** Pointing at a block digs; pointing at a creature hits. An axe never turns wood-cutting into fighting.
- Grass does not stop a swing. Pets, villagers and other players are hit only by direct aim, never by the edge of an arc.

**5. Tree falls**
- Chops grow slowly with size: about 3 for a small tree, 6 for a large one, 12 for a giant. The notch gets deeper each time.
- Last chop: 0.3 s creak and falling leaves, then a topple that starts slowly and speeds up. About 1.5 s for a small tree, 3 s for a large one.
- Set the length so that the trunk lands on the loudest moment of the sound. Then dust ring, leaf burst, logs along the line of the fall. Limbs land a little later.
- No harm in the first third of the lean; after that only the trunk hurts. No domino falls at first.
- The server decides direction and result at once; the client only draws the fall. That keeps online play simple.

**6. Hit pause and shove**
- Freeze only the tool and the thing hit, for the times in the table. Off switch. Not on every small hit: there it reads as lag. [R] [game feel guide][gf]
- Shove away from the hitter with a small hop. In Minecraft a running hit pushes harder and ends the run; [R] [wiki][sprint] take the first half, leave out the second.
- Never shove pets or villagers, and cap repeated shoves so a creature cannot be juggled off a cliff by quick hits.

**7. Camera**
- Shake for explosions and large falls nearby, fading with distance (we have one for blasts). A nudge under 1 degree for axe and hammer hits. None for digging.
- Take the strongest shake, never add them up. A dip of about 0.15 s on hard landings. No lean when turning or strafing.
- One 0-100% slider each for shake, bobbing and view stretch. At 0 the effect is entirely gone; sound and dust carry the message.

**8. Cave-ins: sand and gravel only**
- Dust and a crackle under the exact blocks for about a quarter second before they go; longer for a big slide. Buildings and rock never move.
- Limit the blocks moving at once and let a large slide run in turn. Ore and chests are never destroyed.
- If rock ever joins in, copy the beam-or-pillar rule and a full warning, keep it off by default, and show the state in `/what`.

**Left for later**: rolls, vaults and wall runs. If one is added, start with a slide, on its own key, with no stamina bar.

## What overdoing it looks like
- Basic hits piling up shake until the fight is one long wobble. The cure was a lower cap and faster fade. [R] [one developer's fix][shk]
- Constant shake gives headaches and dizziness, so players ask for a switch. [R] [itch.io list, exact post not confirmed][itch2]
- Pauses that are too long stop reading as impact and look like the game froze. [R] [game feel guide][gf]
- Swings that take over tools, costs in stamina that punish, harm that does not match how light a thing looks, noise that slows the game: sections 1, 3 and 4.

**How to test**: build a log cabin under a tree and fell the tree; dig for ten minutes with every effect on, then off, and ask which ones people keep;
play once with shake at 0 and once muted, and check that every hit and warning is still understood.

## Doubts and gaps
- **Collapsing Caves' warning**: one search quoted the 3 seconds, the shake and the rumble from its page; a second search could not find them again. Check [the page][cc].
- **Trails**: Better Combat's changelog says added, while part of its project page still calls them planned. Probably just an old line.
- **Drill speed in Create**: sources give two different formulas for different versions, so neither is used here.
- **Not found**: Better Combat's own arc angles, shove distances we could trust (one site's figures could not be confirmed), how much Better Combat slows walking, any published hit pause length for a Minecraft mod, what most of these sounds are like.
- **Mostly missing**: Reddit and comment sections. A person with a browser could fill that in, starting with "why I removed Better Combat".
- Numbers belong to the versions named. Fan guides and mod listing sites can be out of date or copied from each other.

[bc]: https://github.com/ZsoltMolnarrr/BetterCombat
[bclog]: https://github.com/ZsoltMolnarrr/BetterCombat/blob/26.2/CHANGELOG.md
[bc151]: https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus/files/4127252
[bc1010]: https://www.curseforge.com/minecraft/mc-mods/better-combat-by-daedelus/files/3921814
[bc163]: https://github.com/ZsoltMolnarrr/BetterCombat/issues/163
[bc566]: https://github.com/ZsoltMolnarrr/BetterCombat/issues/566
[bcsk]: https://www.sportskeeda.com/minecraft/minecraft-better-combat-mod-features-installation-guide
[vcombat]: https://gamertagmythras.com/blog/minecraft/minecraft-combat-guide
[mc19f]: https://www.minecraftforum.net/forums/minecraft-java-edition/discussion/2599869-combat-in-1-9-good-or-bad?page=9
[mctest]: https://www.goodreads.com/author_blog_posts/18597850-minecraft-combat-changes-make-fighting-faster-and-let-you-auto-attack?tab=book
[ef9]: https://weapons.9minecraft.net/guides/best-minecraft-combat-engine-mods-better-combat-vs-epic-fight-guide/
[hitstop]: https://dev.to/saltmire/godot-4-screen-shake-and-hit-stop-in-one-script-11eh
[xag]: https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117
[cbr]: https://www.cbr.com/minecraft-create-best-mod/
[crfr]: https://create-france.com/en/wiki/mechanical-press
[tc]: https://modrinth.com/mod/treechop
[dt]: https://www.curseforge.com/minecraft/mc-mods/dynamictrees/files/2624102
[pw]: https://www.curseforge.com/minecraft/mc-mods/peterwolfs-realistic-tree-felling/files/9351242
[ft]: https://modrinth.com/mod/fallingtree
[ftb]: https://www.curseforge.com/minecraft-bedrock/scripts/fallingtree
[timber]: https://github.com/ProfetGit/timber
[vh1]: https://steamcommunity.com/app/892970/discussions/0/3775742015032082320/
[vh2]: https://steamcommunity.com/app/892970/discussions/0/4939856028583075460/
[vh3]: https://steamcommunity.com/app/892970/discussions/0/3051736373909468623/
[tfc]: https://tng.terrafirmacraft.com/Support_Beams
[tfcore]: https://terrafirmacraft.com/f/topic/8976-config-option-so-falling-blocks-do-not-break-ores/?do=getLastComment
[tfcplus]: https://plus.terrafirmacraft.com/Configuration
[tfg]: https://github.com/UpperMoon0/TFG-Modern-Fork/pull/40
[vsshore]: https://www.vintagestory.at/forums/topic/14859-shoring-for-cave-ins/
[vscave]: https://www.vintagestory.at/forums/topic/14084-how-does-one-cave/
[vsnot]: https://www.vintagestory.at/forums/topic/15163-just-not-getting-cave-ins/
[vsbeam]: https://github.com/anegostudios/VintageStory-Issues/issues/10513
[cc]: https://modrinth.com/mod/collapsing-caves
[ci]: https://modrinth.com/mod/cave-instability
[cigh]: https://github.com/gbpeet/Cave-Instability
[sbp]: https://www.curseforge.com/minecraft/mc-mods/simple-block-physics
[pm]: https://www.g-portal.com/wiki/en/minecraft-physics-mod/
[pm2]: https://www.holy.gg/en/post/minecraft-physics-mod-install-guide
[roll]: https://modrinth.com/mod/combat-roll
[pc9]: https://wiki.9minecraft.net/parcool-mod/guide/
[pcg]: https://www.minecraft-guides.com/mod/parcool/
[pcw]: https://wiki.9minecraft.net/parcool-mod/
[pcd]: https://deepwiki.com/alRex-U/ParCool/2.3-input-and-key-bindings
[pf]: https://modrinth.com/mod/presence-footsteps
[pf2]: https://github.com/Sollace/Presence-Footsteps/releases/tag/1.9.2
[spr]: https://modrinth.com/mod/sound-physics-remastered
[sly]: https://www.slynyrd.com/blog/2025/5/23/pixelblog-56-top-down-character-attack-animation
[lect]: https://coconote.app/notes/3073bd49-f04b-4bf0-bb11-f892ae50ba7c/transcript
[char]: https://charios.com/blog/2d-attack-animation-anatomy
[bcars]: https://github.com/ZSZQbgto/bettercombatarsenal-1.21.1
[viol]: https://violetrecording.com/how-to-design-weapon-sounds/
[expu]: https://exputer.com/features/what-makes-combat-hits-feel-heavy-action-games/
[gf]: https://dev.to/aplusgamesstudio/what-is-game-feel-how-developers-make-games-feel-good-1ahb
[sprint]: https://minecraft.wiki/w/Sprinting
[shk]: https://github.com/bgalvan/gauntlet-roguelike/pull/3
[itch2]: https://itch.io/post/1007358
