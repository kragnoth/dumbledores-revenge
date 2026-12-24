open
# Job A to job B: sounds for the falling star

Wishes only. The client keeps what it needs in `ClientWorld.stars` (`FallingStars`).

| Sound | When | How |
|---|---|---|
| Whistle, falling in pitch | from the first `ToClient.Star` with `landed` false, for 5 seconds | quiet at first, from the direction of `FallingStars.head` |
| Far boom, low, with a long tail | when `FallingStars.run` returns more than 0: the thud has just arrived | that value, about 0.55 close by and less far off |
| Ticking of cooling stone | near a `HOT_METEOR`, within about 12 blocks | uneven clicks, fewer as time goes on |
| Hiss | with each spark (`FallingStars.sparks`) | very soft |

A star whose place was taken in the last moment burns up: there is no second message, so the whistle should simply fade out.
