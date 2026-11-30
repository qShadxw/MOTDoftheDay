MOTDs have been MOTFs (Message of the Forevers) since well... forever. This mod allows you to change your MOTD in a configurable interval and randomly from a list of strings which you can also configure!

Open-Sourced, Feel free to use any of the code within your own projects if wanted.
You're allowed to use this mod in side of your own modpack, no need to ask.

[Curseforge Page](https://www.curseforge.com/minecraft/mc-mods/motdoftheday)

## Configuration

The config is created on first start at `config/motdoftheday/config.json`. It is reloaded automatically when you save it, there is no need to restart the server.

```json
{
  "Enabled": true,
  "MOTD": {
    "Interval": 86400,
    "AlignToMidnight": true,
    "TimeZone": "Europe/London",
    "Messages": [
      "&6Welcome to my server!",
      "<rainbow>Have a great day!</rainbow>"
    ]
  },
  "Overrides": {}
}
```

| Option | Description |
|---|---|
| `Enabled` | Turns the mod on or off. |
| `Interval` | Seconds between MOTD changes. Default `86400` (one day). |
| `AlignToMidnight` | Default `true`. When `Interval` is a day or longer, the MOTD changes at midnight in the server's timezone instead of `Interval` seconds after startup. `86400` means every midnight, `172800` every second midnight, and so on. Intervals shorter than a day always count from startup. |
| `TimeZone` | The timezone used for midnight, as a [Java timezone ID](https://en.wikipedia.org/wiki/List_of_tz_database_time_zones) such as `Europe/London` or `America/New_York`. Leave it empty to use the server's own timezone. Use a region name rather than `GMT` if you want daylight saving handled for you. If it is invalid, a warning is logged and the server's timezone is used. |
| `Messages` | The list of MOTDs. One is picked at random each change. |
| `Overrides` | Messages shown at a specific time. Each override has a `Message`, a `Timestamp` (Unix time in seconds) and a `Duration` (seconds). They are not remembered across restarts. |

## Colours and formatting

Messages can use `&` codes, hex colours, and gradient or rainbow tags. They can all be mixed in one message.

| Code | Effect |
|---|---|
| `&0` - `&9`, `&a` - `&f` | Vanilla colours. Setting a colour clears any formatting before it, like vanilla. |
| `&l` `&o` `&n` `&m` `&k` | Bold, italic, underline, strikethrough, obfuscated. |
| `&r` | Reset all colour and formatting. |
| `&#RRGGBB` | Any hex colour, e.g. `&#E63946`. |
| `<#RRGGBB>text</#RRGGBB>` | Gradient. Fades from the first colour to the second across the text. |
| `<rainbow>text</rainbow>` | Rainbow across the text. |

Examples:

```
&6&lWelcome &r&7to the server!
&#E63946Hex &6Gold &lBold &r&oItalic &nUnderline &mStrike
<#FF512F>Fire</#F09819> &7and <#00C6FF>Ice</#0072FF>
<rainbow>MOTD of the Day</rainbow>
&l<#FF0000>Bold gradient</#FFFF00> &r&7and plain
<#E63946>Line one</#06D6A0>\n<rainbow>Line two</rainbow>
```

Notes:

- Formatting codes (`&l`, `&o`, ...) work inside gradient and rainbow tags. A colour code inside a tag only clears the formatting, because the tag decides the colour. Tags cannot be nested.
- Anything that is not a valid code or a complete tag (a lone `&`, `&z`, `&#12345`, a tag with no closing tag) is shown as plain text.
- The server list shows two lines and wraps at around 50 characters per line, and anything longer is cut off. Use `\n` in the config for a line break.
- Colours are applied to the server list entry. Tools that read the MOTD as plain text, such as the server query protocol, will show the raw codes.
