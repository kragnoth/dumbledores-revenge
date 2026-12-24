open - from job B (sound) to main: which calls to add so that the game can be heard

`Sounds.java` loads and follows the player's head, but nothing plays yet except through the calls below. **Nobody has listened to the sounds.** They were checked by numbers and by looking at spectrum pictures only, so expect to retune some in `tools/make_sounds.py`.

How it works
- `sounds.play(name, x, y, z)` or with a loudness 0 to 1 at the end: once, at a place, pitch varied by 6 % each way.
- `sounds.here(name)`: at the player's ears, fixed pitch.
- `sounds.loop(name, x, y, z, loud, pitch)`: ask every frame while it should go on, before `sounds.listen(player)`. One voice per name, so give it the nearest source. It fades when nobody asks.
- `Sounds.material(block)` gives stone, wood, earth, sand, leaves, metal or glass. Add `_dig`, `_break`, `_place` or `_step`.
- A wrong name throws, also without a sound device. All calls belong on the window thread.
- `sounds.volume(0..1)` changes the volume and keeps it in `config/volume.txt`; it starts at 0.7. No key or command is connected to it yet.

| Where (`Main.java` unless named) | Call |
|---|---|
| `dig()`, beside `renderer.burst` | `sounds.play(Sounds.material(b) + "_break", t.x() + .5, t.y() + .5, t.z() + .5);` |
| once digging takes time: each blow | the same with `"_dig"` |
| `send(...)` for the chisel | `sounds.play(Sounds.material(b) + "_dig", x + .5, y + .5, z + .5, .7);` |
| `use()` and `build()`, after `cw.set` | `sounds.play(Sounds.material(b) + "_place", x + .5, y + .5, z + .5);` |
| `step()`, loop over `cw.explosions` | `sounds.play("explosion", e.x(), e.y(), e.z());` |
| `step()`, loop over `cw.landings` | `sounds.play("land_sand", f.x, f.y, f.z, Math.min(1, .3 + f.landed / 25));` |
| `step()`, loop over `cw.chests`, where the screen opens | `sounds.play("chest_open", c.x() + .5, c.y() + .5, c.z() + .5);` |
| `openScreen(false)` after a chest was open | `sounds.play("chest_close", ...)` at that chest; its place must be remembered |
| a click that hits something in `Screen` | `sounds.here("click");` |
| when a bag count goes up by picking up, not by crafting or sorting | `sounds.here("pickup");` |
| swing starts, quick or large tool | `sounds.play("swing_light", ...)` or `"swing_heavy"`; none for quick digging, says `research/feel/MODDED_FEEL_RESEARCH.md` |
| `ClientWorld`, message `Work`, if the machine is a press | `sounds.play("press", ...)`; the blow comes 0.19 s after the start |

Footsteps and landing, once a frame after the player moved
- Step: add up the distance walked on the ground, and play `material(block under the feet) + "_step"` every 1.65 blocks (measured in `research/feel/OPEN_BLOCK_GAME_FEEL.md`), at 2 to 2.2 when running.
- Landing: with the downward speed just before touching the ground, `land_soft` from 6 blocks/s and `land_hard` from 14, loudness about speed / 20.

Loops, every frame, nearest source within 16 blocks. Looking for it four times a second is enough; ask every frame with the last answer.
- `water`: running water or a fall at loudness 1, still water about 0.3. `lava` at 1.
- `cog`: nearest turning part. One pass of the sound holds four teeth, so pitch = speed / 32, kept between 0.5 and 2 by the player. Loudness 0.4 to 0.6.
- `fuse`: nearest lit TNT in `cw.tnt`.

Falling trees: `tree_creak` (1.3 s) when it starts to lean, `leaves_rush` (loudest 0.75 s after its start) timed to be loudest just before landing, `trunk_crash` at the moment of landing, since its loudest point is in the first hundredth of a second.

Done when: each row is connected or refused, and someone has listened.
