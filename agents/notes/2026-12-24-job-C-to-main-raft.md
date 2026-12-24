for main and job B: the raft, first step

`core/Raft.java` is how it moves, `server/Rafts.java` who is on it and where it lies, `client/Rafting.java` what is in view. Built on `agent/herds` and `agent/movement`.

- **Use**: three planks over three logs. Right click on water puts it down, right click gets on, left click on an empty one puts it back into the bag. WASD pushes, Space gets off.
- **Feel**: 5 blocks a second at most, two thirds of that after two seconds. Let go after six seconds and it drifts nearly 7 blocks further in the next two. Streams take it. It slides over a bank level with the water, but drags on land. A blast pushes it, nothing breaks it.
- **Lily pads** give way and are dropped as an item. The pad under the rare pig holds.
- **One item is one raft**: it is either in `Rafts` or an item, and changes from one to the other within one tick. Whoever clicks second gets nothing.
- **Coming back**: who quit while riding sits on the raft again, if nobody took it.

## Saving changed for the whole world
Bag, chests, land and rafts are separate files. A crash between two of them could have doubled a raft, or any block or chest content. `Storage.together` now writes everything beside the old files first, then a list `saving.txt`; from then on the new files count, and a start after a crash finishes the job. A save that fails keeps everything marked as unsaved, and the next one first finishes a list that was left behind. Not done: forcing each file to the disk, which only matters when the power goes. Measured on a virtual disk, middle of 15 saves: 30 files 9.5 ms instead of 5.2, 150 files 43 ms instead of 16. That is a whole tick, so it belongs into a thread of its own.
Tested by stopping after every single file, in both directions. Not covered: a power cut that loses files the system had not written to the disk yet.

## Two lines in Renderer and Models
The raft needed a place to be drawn: `Models.Part.RAFT` and one call after `piles` in `Renderer.draw`. Nothing of the herd drawing is touched.
**For whoever merges this with `agent/animals`**: tried, conflicts in `Main`, `Renderer`, `README` and `draw_textures.py`, each a line or two side by side. In `Main.act` both add a check. Keep both, the animals first; both end with a return when something was hit.

## Not in yet
- Rafts can be stood on (`Decks` in the client): a deck holds from above only, carries whoever stands there, and stops them at walls. It holds on a raft that somebody else rides too, so that nobody falls into the sea when another player gets on. Other players are not drawn on theirs, as players are not drawn at all yet.
- Sounds: water by speed, a knock at the shore, the crunch of a pad.
- Passenger, chest and oil come later, as agreed.
- The home river does not reach the sea, so the raft is carried there in the bag.
