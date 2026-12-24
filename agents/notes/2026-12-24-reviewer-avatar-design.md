# Players make and see their own figure: a design

The user asked for it: letting players customise and see their avatar is a big part of popular games.
Three studies went into this: what players like, how to build it in our code, how it looks. Nobody has written code yet.
[R] read (web facts from search summaries of the linked page, not the whole page), [C] read in our code, [G] general knowledge, [P] proposal, not tried on screen. Nothing here is measured.

## The short version [P]

1. The figure must be SEEN: on the title page, in the stopped game, in the bag, from behind with F5, and always as your own sleeve and glove.
2. Who you are is free from the start and can be changed at any time: skin, hair, face, clothes, colours. Nothing asks for a gender, everything fits everyone.
3. Armour never hides the face, and can be shown, small or hidden. Hiding it changes only the look.
4. A few things are earned by playing (ash cloak from a volcano), never paid, never by luck, never for a limited time.
5. The first figure is random and good, so nobody has to go through the editor to play.

## Why

- Choosing a look made players identify more with the figure and play longer, in an experiment with a small game. [R] https://arxiv.org/abs/2202.05315
- A first person game hides what the player made; Cyberpunk 2077 was criticised for that. [R] https://techradar.com/news/sorry-sci-fi-fashionistas-cyberpunk-2077-wont-let-you-see-yourself-in-cutscenes
- Players ask to be able to hide armour that covers their look. [R] https://feedback.minecraft.net/hc/en-us/community/posts/10183309347341-There-should-be-a-way-to-hide-your-armor and Terraria has separate slots for looks. [R] https://terraria.wiki.gg/wiki/Social_Slot
- 70 % of 1,000 young players asked by Roblox (its own survey) call a full range of skin tones important. [R] https://about.roblox.com/newsroom/2022/11/insights-from-our-2022-metaverse-fashion-trends-report
- Taking away free colours made Halo players angry. [R] https://www.windowscentral.com/halo-infinite-customization-shallow-and-restrictive
- No good numbers were found on which options are used most. Expected: hair, skin, clothes, colours; least: fine face sliders. [G]

## The figure: "the Workshopper" [P]

Our own outline: big boots, big mitts, thin limbs, thick collar, a head that narrows at the jaw. Units are 1/16 block, feet at y 0, front +z; "2x" is mirrored.

| Box | Size w h d | x | y | z |
|---|---|---|---|---|
| Boot 2x | 5 5 7 | .25..5.25 | 0..5 | -3..4 |
| Leg 2x | 3 5 3 | 1.25..4.25 | 4.5..9.5 | -1.5..1.5 |
| Hips | 8 3 5 | -4..4 | 9..12 | -2.5..2.5 |
| Chest | 10 7 6 | -5..5 | 12..19 | -3..3 |
| Collar | 8 2 7 | -4..4 | 18.2..20.2 | -3.5..3.5 |
| Arm 2x | 3 6 3 | 5.1..8.1 | 13..19 | -1.5..1.5 |
| Mitt 2x | 4 5 4 | 4.6..8.6 | 8.5..13.5 | -2..2 |
| Jaw | 8 3 7 | -4..4 | 19.8..22.8 | -3.5..3.5 |
| Skull | 10 6 8 | -5..5 | 22..28 | -4..4 |
| Nose | 2 2 1 | -1..1 | 22..24 | 4..5 |
| Bag on the back | 7 8 4 | -3.5..3.5 | 10.5..18.5 | -7..-3 |

Eyes 2x2 at x 1.5..3.5 and mirrored, y 24..26, where the camera is. Joints: hip (2.75, 9.5, 0), shoulder (6.6, 18, 0), neck (0, 20, 0). Hats end at y 32, below a two block ceiling.

First parts: 10 skins; hair 10 (none, cropped, side sweep, curls, puffs, long, braid, topknot, locs, wild); eyes 6; mouth 5; extra 6 (freckles, beard, soot ...); top 8 (work shirt, dungarees, welder's coat, jumper, waistcoat, poncho, rain jacket, tunic); legs 5; boots 4; gloves 4; hat 8 (with headscarf); goggles 5; back 5. Later: slim, broad and short bodies, artificial arm or leg, hearing aid, own emblem.

- Skin: F7DCC4 F0C7A2 E0AC7E CC9060 B57748 99603A 7D4A2D 633823 4A291C 351D17
- Hair: 1E1A1C 3A2720 5E3A24 8A5530 B87A3A DDB25C EDE0B0 B3452A 9A9A9A E8E6E0 3E7C78 8C4A7E
- Cloth, main and trim: 2B2D33 5B5F66 A7A59B EFE6D0 7A4B2A B5793C E3A52E D96B27 B5352E 7E2740 D98BA0 5E3F78 2F4F86 4C97B8 3B7A45 8FA23A
- Three flat shades of each colour, no noise. Mouth and nose darker than the skin, lighter on the three darkest. Look at every skin by day, in a cave and by torch light.

Poses: idle (breathing, a blink), walk (legs 32 degrees), run (48, leaning 10), dig (with the timing of the tools), jump, swim, ride. The head follows the view up to 55 degrees, then the body turns.

Earned at first: ash cloak (visit a volcano), cog hat (run a crushing wheel), leaf crown (fell 25 trees), harvest hat (reap 100 crops). Locked ones are shown with how to get them.

## What the bag and the menu should leave room for [P]

- Figure in the bag: **72 x 100** interface units (three per model unit, so hats, arms and turning fit); 48 x 68 at two per unit is the least that is still readable. Drag to turn; a click opens the editor.
- Beside it **four armour places of 18 x 18** in one column: head, body, legs, feet; and one small button for armour SHOWN / SMALL / HIDDEN. A place for the back can come later. Clothes are chosen in the editor and take no places in the bag.
- Title page and stopped game: the figure right of the buttons, about 84 wide, with YOUR LOOK below it.
- The editor needs its own page: figure 112 x 146 on the left, eight tabs (skin, hair, face, top, legs, hands, head, back), 5 x 2 tiles that show the real part, 8 x 2 colours, and a row RANDOM ALL, MIX THIS, UNDO, REDO, CANCEL, DONE. It fits 380 x 210.

## How to build it

What is there [C]: no body of any player is drawn and no message carries other players; the hand is `Renderer.hand`; the camera sits in the eye and aiming is its own ray; animals (branch agent/animals) are boxes with poses held ten times a second; the server's `savePlayer` drops keys it does not know; iron armour can be made but not put on.

Design [P]:
- A core record `Avatar` of small numbers, only ever added to at the end, with `clean()` for wrong ones. Kept in `config/avatar.txt`: it belongs to the person, not to a world, and must work before one is open. Sent to the server on joining, which cleans it and limits how often it may change.
- Boxes shared with the animals. Cache meshes per part, not per whole figure and pose, or every look multiplies them.
- Grey patterns coloured when loaded, in a texture array of their own: OpenGL 3.3 promises only 256 layers and the blocks and animals already use many.
- `Ui.avatar(look, x, y, w, h, turn)`: a clipped little view with its own depth, needing no world.
- F5: first person, behind, front. The camera moves back up to 4 blocks and stops before walls (`Body.collides`; `World.raycast` also stops at plants). Reach and aiming stay at the eye.

Steps, each good on its own:
1. `Avatar` and its file. Tests: there and back, damaged file, wrong numbers.
2. Shared boxes, model and patterns. Tests: feet at 0, no taller than the body, every part has its pattern. After agent/animals is in, or the boxes get written twice.
3. The figure in the menu and the editor. **First thing players see.** After the menu and agent/ui are in.
4. F5, and own sleeve, skin and glove on the first person arm. Tests: camera never inside a block, same target as before.
5. Tools in the figure's hand, with their swings.
6. Putting on armour, which needs its own rules first.
7. Other players: messages like those of the animals. Only useful once there is a network link; today everybody is called `player`.

Leave out: shops, face sliders, own skin pictures (rights, and somebody must check them), real mirrors, clothes that make you stronger, stretching cloth.

## For the user to decide

1. Is the outline right: big boots and mitts, thin limbs?
2. May others see that your armour is hidden, if players ever fight each other? Proposal: they then always see at least the small armour.
