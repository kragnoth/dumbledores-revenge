open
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
