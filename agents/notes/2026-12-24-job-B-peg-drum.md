for main: the peg drum (idea 9), what was built and what is left

Picture: `art/preview/game/peg_drum.png`. **Nobody has listened to it yet**: notes were checked by their pitch numbers, by tests, and by recording the running game.

- `core/Tune` holds the pegs, `client/Music` plays and finds the hole that is pointed at. The server stores pegs only (`drums.bin`); every client works out the music from the clock and the speed of the shaft, so nothing is sent while it plays.
- New blocks at the end of the list: `PEG_DRUM`, `CHIME`. New messages: `Peg`, `Crank` to the server, `Drum` to the client. 25 notes: C D E G A in five voices, which fit together in any order.
- **Fixed on the way:** the motor could not reach 16 rpm. 0 stood twice in `MOTOR_SPEEDS`, so clicking went round after the second one. Now each speed is there once, and -16 is new.
- Each player hears their own clock: two people beside one drum may hear it a moment apart.

Left out of the smallest version
1. The bell, and the tap that lets a song run a funnel or gate.
2. Ready-pegged drums as dungeon treasure: `Tune` can be filled from 16 bytes.
3. Pegs are free, also when building from the bag.

When merging with `agent/herds`: both add a file of their own to `Storage` and a case to `GameServerTest.Fake`; keep both.
