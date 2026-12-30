# Kindred MC · Signal B

[Download the component review](./Signal-B-Review.zip?raw=true) and open the extracted Review.html locally. Choose one heading per pair to save preferences. The HTML stores selections in the browser and exports notes on request. No preferences are bundled with the review.

## Handoff for Claude

The owner chose the Signal layout, wordmark B and Micro 5 headings. Preserve the green cube, white KINDRED and gray MC. The [transparent wordmark](Kindred-MC.png) is for dark backgrounds. Use the [banner](Signal-readme.png) for GitHub.

| Role | Specification |
| --- | --- |
| Wordmark | Chakra Petch Bold |
| Headings | Micro 5, regular |
| Body and measurements | Inter and IBM Plex Mono |
| Base, panels, borders | #080908, #181918, #303230 |
| Text, secondary text | #F5F6F5, #ADB5AF |
| Selected or improved, missed or regressed | #51F38D, #FF9482 with text or icons |

### Remaining in-game work

Start with the existing KindredHud, KindredHudSections, KindredPanelScreen and KindredSkinScreen in companion-server-adapter. Read AGENTS.md and the current tracker before editing. The suggested defaults are 5B for team health and 6B for the roster sidebar. The owner has not selected individual A/B variants. Treat the scene and values as illustrations. Preserve permissions, key bindings, server authority, HUD visibility preferences and existing modes. Use actual player skins and available telemetry. Keep the world visible, support GUI scale changes, and fall back to the native font for missing glyphs. Test with a client and capture the result at multiple GUI scales.

![HUD and K menu alternatives](3.png)

### Dashboard references

Suggested combinations are 1B, 2A plus 2B, 3A plus 3B and 4B with access to the full controls. The dashboard examples use e40c22, seed 303 for the player comparison. The replay is an illustrative recording. These are visual references only.

![Batch and player components](1.png)
![Findings and replay components](2.png)
![Overall direction](Signal.png)

The review uses the project artwork and faces in the parent folder, Lucide icons and embedded fonts. See [licenses](licenses) for the bundled notices, including Barlow Condensed from the original typography studies.
