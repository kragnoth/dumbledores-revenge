# Check of the skyline (pull request 34), by job A

Checked: `agent/skyline` at 68ffca8 with main (35c68c9, so with the first look of #32) merged in on my side only. View distance 10, PS2 look.
Compared with my own unfinished shapes on `agent/far-landmarks`, called "mine" below. [M] measured or seen by me, [R] read in the code.

## Second look, at ad96772

Same places, same hours [M]; `art/preview/skyline_check/second_look.png` (its first two pictures belong to something else: sleeping).
- **Better:** point 1, the shapes are now darker than the sky at night, at every distance. Point 5, seen from 600 blocks. The storm covers them more.
- **Still there:** point 3, the foot of the volcano is a box from 460 to 230 blocks and a straight line at 170 and 150. Point 4, trees in front of it are seen through it at 170 and 150.
- **Not measured again:** point 6, the cost. The corners are still built anew in every frame, now also with the hills [R].

## First look: worst first

1. **At night the shapes glow** [M]. They are lighter than the sky behind them: (44, 55, 77) against (23, 31, 55) at 23:30. Walking to the geyser at night, the column is light from 200 to 140 blocks, gone at 120 and dark at 100.
   Cause [R]: `Horizon.draw` gets `fog`, which is the colour of a *day* sky over this land. Job D's note warns of this for the time after agent/sky, and that time has come. The colour has to come from the sky as it is now: `Heaven.light` hands any shader `uBand`, and `sky.glsl` has `bands()` and `rainColour()`. In mine, `far.frag` does it like this, and the shape stays darker than the sky at every hour: (17, 23, 42) at night.
2. **From the start nobody sees the geyser** [M]. In seeds 42 and 7 the player looks straight at it, but trees hide it. What shows above them are slime islands and the tops of the pagoda or the giant tree. This is about the choice of the starting place (#32), not about #34, but it is the goal of both. Only two worlds were looked at.
3. **The foot of the volcano is a box** [M]. From 460 to 230 blocks it has an upright edge at each side; at 170 and 150 there is a straight line across the picture. The lowest band is 50 blocks wide to each side and goes 24 blocks straight down. Letting it fade in *above* the ground, over about 14 blocks, hides this.
4. **Close up it covers what stands before it** [M]. At 170 and 150 blocks the trees in front of the volcano are seen through it. Cause [R]: it is drawn at its near edge (radius + 8 blocks closer), so everything on the slope lies behind it. 7 % closer was enough in mine.
5. **It shows from 500 blocks, not 600** [M, R]: nothing at 580, faint at 460. `RANGE` is 500 and the last 60 blocks fade.
6. **Cost: about 0.2 to 0.3 ms a frame on the processor, not under 0.1** [M]. Middle of 60 frames, only `Horizon.draw`, on a computer without a graphics card; 0.55 to 0.7 ms with the drawing itself, which a graphics card would do much faster. It builds and sends all corners anew in every frame. A fixed buffer, filled when the list changes, would save that. I have not timed mine this way.
   Whole frames say nothing here: 80 to 95 ms with it and 77 to 100 without, six runs each.

## Good

- By day the change to the real thing is smooth, for the geyser and for the outline of the volcano [M].
- The outline is better than mine: smooth slopes, where mine are steps that stick out of the real volcano at 120 blocks.
- In a full storm the shapes grow paler with the sky [M]. At dusk the colour is a little too blue, which goes with point 1.
- Hills and trees between player and shape hide it [M], except for point 4. Hills beyond the loaded land cannot; that holds for mine too.
- The server decides [R]: each player gets a list of their own, and it checks place, distance and direction before it writes into the book. Looking around takes it 1.5 to 2.4 ms, once every 48 blocks for each player [M].
- With #32 there is one small conflict in `GameServer` (`Visit` beside `Spot`); both lines stay.

## Best of both

Job D's outlines with the colour and the foot of `far.frag`. My branch is not meant to be merged: its volcano misses its own test (69 % the same outline, 72 % wanted).

## Pictures

- `art/preview/skyline_check/start_jobD.png`: the start of seeds 42 (left) and 7, at noon, dusk, night and as rain begins.
- `art/preview/skyline_check/walk.png`: the geyser from 200, 175, 158, 140, 120 and 100 blocks; rows: job D and mine at noon, job D and mine at night.
- `art/preview/skyline_check/volcano.png`: 580 to 120 blocks and a full storm; job D above (D), mine below (M).

Not checked: how spyglass and book feel in the hand, the N64 and 3DS looks, several players at once in the real game.
