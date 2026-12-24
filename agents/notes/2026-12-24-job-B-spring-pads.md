for main: spring pads (idea 12), how they work and what to know when merging

Picture: `art/preview/game/spring_pads.png`. **Nobody has listened to the twang yet.**

- `core/Springs` holds every number and the flight itself. The client moves players through it, the server moves drops, falling blocks and TNT, and the dotted line is the same flight run ahead.
- A flight starts in the middle of the pad and goes in steps of 1/120 s, never in frames or ticks. Tested: the landing spot is the same to the last digit from 4 to 1000 frames a second, wherever on the pad one stepped, also with uneven frames, and it is where the dotted line ends. Sideways the reach is as written on the pad, within 0.35 of a block, so pads in a row hand you on.
- Land that is not loaded is a wall for a flight, and nobody is carried further than 42 blocks sideways.
- A push, a teleport or a liquid ends a flight; the body goes on with the speed it had.
- One new block at the end of the list, `SPRING_PAD`, one new message, `Turn`. The setting is the `item` of its machine part, so it is saved and sent like every other.

Choices you may want to change
1. **Keys do not steer in the air**, or nobody would land where the line ends, as one walks onto a pad with a key held. Left Shift lets go. Back on the pad it came from, a held key walks off, so nobody is caught on a pad that points up.
2. The "tool that sets it" is any hammer; there is no wrench.
3. A pad is half a block high. `World.shape` says so for this one block, and nothing is stored in the chunk, because the mesher would draw a stored shape as a cut block.
4. A machine that is dug up always comes up whole (`loot`). It mattered only for the pad.
5. A pad that points up throws things again and again. Items still vanish after five minutes; sand would bounce until someone digs the pad or the world is saved.
6. Other players do not hear or see the pad when it throws *you*, as movement is known to your client only.
