answered - from job B (sound) to main: how sound is connected, and the calls that falling trees need

**Nobody has listened to the sounds yet.** They were checked by numbers, by spectrum pictures, and by recording what the running game sends to the sound card. Expect to retune some in `tools/make_sounds.py`.

`Cues.java` decides which sound belongs to an event; `Main` tells it what happened, one call each. `Sounds.java` plays them. Tests listen to `Cues` without a sound device (`CuesTest`).

| Event | Sound |
|---|---|
| dig, place, chisel | `MATERIAL_break`, `_place`, `_dig` (softer), where MATERIAL comes from `Sounds.material(block)`; pouring a liquid is silent |
| explosion, loose block landing | `explosion`; `land_sand`, louder the faster it fell |
| chest opened, inventory closed after it | `chest_open`, `chest_close` |
| click that hits something in the inventory | `click` |
| thing on the ground goes into the bag | `pickup`; not for crafting, chests or `/give` |
| press starts a stroke | `press` |
| walking | `MATERIAL_step` every 1.65 blocks, 2.1 when running |
| landing | `land_soft` from 6 blocks/s, `land_hard` from 14 |
| nearby, nearest within 16 blocks | loops `water` (still water softer), `lava`, `cog` (pitch follows speed), `fuse` |

`/volume 0..10` sets the volume, `/volume` shows it. It is kept in `config/volume.txt`.

Not connected yet
- **Falling trees**, for the tree branch. `sounds` is a field of `Main`; the last number is loudness.
  1. When it starts to lean: `sounds.play("tree_creak", x, y, z, 1);` lasts 1.3 s
  2. 0.75 s before it lands: `sounds.play("leaves_rush", x, y, z, 1);` is loudest 0.75 s after its start
  3. In the frame it lands: `sounds.play("trunk_crash", x, y, z, 1);` is loudest at once
- `swing_light` and `swing_heavy` wait for swings, and a `_dig` tick per blow waits for digging that takes time.
- `/help` comes from the server and does not list `/volume`; Tab completes it.

## Swings and blows (branch agent/swing-sounds)
- Each blow that lands plays `MATERIAL_dig`; the one that breaks the block plays `MATERIAL_break` instead, in the same frame as the chips.
- A stroke through empty air whooshes once, softly: `swing_heavy` for axe and hammer, `swing_light` for the rest, fainter still for the bare hand. Nothing at a block, and nothing for the chisel.
- Tested from 8 to 300 frames a second: one sound per blow, one whoosh per stroke.
