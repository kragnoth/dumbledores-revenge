open
# Steady frames: where this branch stands

Paused for the game modes. Only step 1, measuring, is here; nothing about drawing has changed yet.

One command, always the same path over new land in a throwaway world: `client --flight 50 --view 6 --style n64`.

First numbers, before any change (4 processor cores, no graphics card, so "land" is mostly the processor drawing), in ms:

| | average | 99 of 100 under | worst |
|---|---|---|---|
| whole frame | 35.7 | 60.6 | 76.1 |
| land | 26.4 | 52.0 | 63.0 |
| sending meshes | 0.34 | 4.0 | 6.8 |
| ordering meshes | 0.15 | 0.7 | 7.4 |
| taking in land | 0.04 | 0.2 | 10.5 |
| screen | 0.6 | 1.7 | 12.1 |

1,398 frames in 50 s, 140 of them over 50 ms, 76 chunks with 164,000 faces drawn on average. One run only.
Drawing the land is the biggest part here; sending meshes stays small, at most 8 in a frame. A computer with a graphics card will look different.

Next: a time budget for sending, then leaving out hidden caves.
