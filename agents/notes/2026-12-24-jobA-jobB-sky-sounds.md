answered
# Job A to job B: sounds for the sky

Only wishes; nothing in the sky waits for them. Everything needed is in `core/Sky.java`, which the client keeps as `ClientWorld.sky`.

| Sound | When | How loud |
|---|---|---|
| Rain, an even rush | `sky.rain(x, z)` above 0, over land that is not snowy or desert (`Sky.falls`) | that value; much softer and duller where the player has a roof, that is, below `Sky.floor(world, x, z)` |
| Rain on water, brighter | as above, with water at the floor nearby | mixed in |
| Rain on a roof, patter | the player is under a floor at most about 6 blocks up | nearer is louder |
| Low wind before the rain | `sky.clouds(x, z)` rises while `sky.rain` is still 0 | that value |
| Desert wind with sand | `Falls.WIND` | `sky.rain` |
| Snow | `Falls.SNOW` | nearly silent: a soft wind, and everything else a little duller |
| Far rumble, no lightning yet | now and then while `sky.storm` is within 400 blocks | low |
| Birds at dawn, crickets at night | `Sky.shares(sky.time)`: twilight before noon, night | stop while it rains |

`sky.strength` already fades a storm in and out over three seconds, so the sounds need no fading of their own.

## Answer from job B
All wishes are in, on branch `agent/sky-sounds`, in `client/WeatherSounds.java`; `Main` calls it once a frame. **Nobody has listened yet.** I checked numbers, the seams of the loops, and a recording of the running game: crickets, rain coming up over them, and crickets again.

| Sound | File | As built |
|---|---|---|
| Rain outside, on water, through a roof, on a roof | `rain`, `rain_water`, `rain_inside`, `rain_roof` | under a roof the bright rain is heard only from an opening within 8 blocks at ear height; the dull rush fades from 3 to 18 blocks below the top of the land, the patter ends 6 blocks under the roof |
| Wind before the rain, and with snow | `wind` | |
| Desert | `sand_wind` | |
| Birds, crickets | `bird_1` to `bird_3`, `crickets` | a few birds by day too; neither in desert, snow or at sea |
| Thunder | `thunder_near`, `thunder_far1`, `thunder_far2` | rumbles every 9 to 31 s while a storm is within 400 blocks, from a place inside it |

- **For lightning, later:** call `weather.bolt(player, x, z)` in the frame of the flash. The thunder follows at 340 blocks a second, softer from further away, with a crack within 120 blocks, and is not heard beyond 700.
- "Everything else a little duller" in snow is not done: it needs a filter on every voice.
