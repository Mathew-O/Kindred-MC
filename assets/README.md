# 🎨 Art

[Signal B design pack, current README banner and in-game implementation handoff](signal-b/README.md)

| File | What it is |
| --- | --- |
| `kindred-title.png` | Original title with the mint K cube and pixel Creeper face, generated with OpenAI ImageGen. |
| `kindred-valley.png` | Alternate panoramic illustration generated with OpenAI ImageGen. |
| `kindred.svg` | Cube logo from the [dashboard header](../dashboard/src/main.tsx). |
| `banner.png` | Original stone lettering banner. |
| `faces/` | Head icons of the three starter players, cut from their skins. |
| `skins/` | The starter skins of Kindred, Sol and Echo (standard 64×64 Minecraft skins). |
| `make_banner.py` | The script that draws `banner.png` and `faces/`. |

To regenerate only the original stone banner and starter faces, run the script from the repository root (needs Python 3 and Pillow, `pip install pillow`):

```bash
python3 assets/make_banner.py
```

To dress a player in another skin in game, put the PNG in the server's `config/kindred/skins` folder and use `/aiplayer skin <skin> [player]` or the K menu. The [operator guide](../docs/operator-guide.md) has the details.
