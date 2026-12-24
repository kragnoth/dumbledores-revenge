# From an empty bag to bread: main played as a whole

Played main at b610e87 in the real client (seed 42, hidden screen), with a script pressing the keys, the mouse and the buttons in the inventory. It started with an empty bag and empty hotbars. To save time it jumped to the places it needed and the crops were hurried; everything else ran at its own pace.
[M] measured by me, [R] read in the code.

## Worst first

1. **No iron plate can be made, so there are no machines.** [M] A plate comes only from a press, and a press needs a plate. I followed every recipe from everything the land gives (seeds 42 and 7, about 1,580 blocks in every direction). Out of reach: iron plate, press, crafter, belt, both funnels, chain drive, motor, crushing wheels, crushed iron, bucket (and so water, lava and fields away from water), lantern and all iron armour. Repeated on 059d1d4: the same, and the new spring pad joins the list. No chest or machine lies in the generated land, so it cannot be found either.
   One plate is enough to open all of it [M]. Ways out: a press that needs no plate (stone and iron ingots, say), or plates beaten by hand with a hammer, slowly, so that the press stays worth building. The hammer has no recipe use yet.
2. **Only one of four kinds of wood makes planks.** [M] Eight redwood, silverwood or greatwood logs give 0 planks. Planks lead to sticks, tools, chest, door and bed. Between 13 and 21 in 100 chunks of redwood and magic forest have one of the other three but no ordinary log, so someone can stand among huge trees and be unable to make a stick. Those logs do burn in a furnace, but do not become coal [R].
3. **The game starts, and starts again, in "building for free".** [M] A new player has the blocks of the first hotbar without limit and digs with one click. B switches to the bag, but that is forgotten: after quitting and loading it was free again. Nothing on the screen names the key. Number 28 may settle this; I have not reviewed it yet.
4. **`/home` leaves you flying.** [M] I walked, typed `/home`, and hung in the air above the bed until F2. Any travel switches flying on [R, `Main.step`]. For someone playing from the bag it should keep what was there before.
5. **Bread ends the road.** [M] Right click with bread does nothing. The same goes for every other food [R]. Fine for now, but a new player will try it.
6. **Only stone gives cobblestone, and other rock may lie on top of it.** [M] Marble, shale, limestone and the like give themselves, and make neither tools nor a furnace. Digging straight down 35 blocks at the start gave 17 cobblestone. Stone is 4 to 10 blocks down on average; in desert more than 10 in 12 to 17 of 100 places. Nobody gets stuck, but "why can I not make a pickaxe from this rock?" will come up.
7. **Small:** in the shaft at the start one breaks through into a deep cave at about height 20, with lava in sight. "Not everything for that is in your bag" is added to the chat once for each click, seven times in a row in my play.

## What works [M]

- Wood by hand, wooden and stone tools, coal, iron, copper and tin. Around (50, 50) every ore lay at most 7 blocks down; 15 to 40 seconds of digging for each kind.
- Furnace, torch, chest, bronze by hand from lumps, bronze pickaxe, chisel, shaft, bed, door, ladder, field, trellis, bread: all made through the inventory's own buttons.
- **Door:** opens and closes from both sides and by both halves, the halves always agree, open lets you through and closed stops you. The button held for 1.5 s changes it once.
- **Ladder:** a wall 10 high climbed in 3.6 s and a shaft 8 deep left at its top. Shift holds on. Building it while climbing works, but one more than about three above your feet does not go on, because you then look at the ladder itself.
- **Saving in the middle of smelting:** bag the same item for item, furnace went on where it was (5 ore, 5 coal, 2 ingots), door, torch and chest in place. All 7 iron and 12 bronze ingots came out.
- A full furnace and a full chest, broken, give everything back. Half a bed dug gives one bed.
- Wheat on wet soil: sown, cut with the hoe, sown again by itself, three wheat to a bread. Grapes climb a trellis three high and were picked from it.
- Vines for the bed grow about 50 blocks from the start; no tool needed.

## Not checked

Walking the long ways, the real time crops take, sounds, frame rate on a graphics card, two players, and beans, tomatoes and pumpkins in a field.
