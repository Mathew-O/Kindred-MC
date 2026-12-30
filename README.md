[**Download the offline viewer ZIP**](https://github.com/Mathew-O/Kindred-MC/archive/refs/heads/downloads/view-mode-preview-2.zip) · [Single HTML file on GitHub](https://github.com/Mathew-O/Kindred-MC/blob/downloads/view-mode-preview-2/Kindred-View.html)

Extract the ZIP, then open **Kindred-View.html** in a recent desktop browser with WebGL 2. No Minecraft installation, server, sign-in or network connection is required for playback. The file contains two recordings of Kindred, Sol and Echo on seed 101. Each covers 1,200 game ticks, one minute at normal speed.

### Try it

The viewer opens paused at tick 740, where the server recorded Kindred reaching the wooden tools milestone. Scroll to the inventory to see the wooden pickaxe in slot 6. Press **F** for the recorded head direction, **T** to follow, or **M** for the map. Click **Restart** then **Play** to watch from the beginning. Switch players with **1**, **2** or **3**.

### What you are seeing

Minecraft Java Edition 1.21.1 with Fabric ran the game on a headless server. The viewer reconstructs its recorded state with simplified 3D blocks and player models. The standard profile samples player state every 5 ticks and nearby terrain every 20 ticks. Terrain outside the sampled area, exact textures, intermediate movements and client effects are unavailable. The browser camera is read-only. This download contains fixed recordings and a dashboard snapshot. Live monitoring requires the hosted dashboard and a configured relay.

This preview is a standalone viewer for [View Mode #1269](https://github.com/Mathew-O/Kindred-MC/pull/1269). The automatic GitHub archives include the playable file. [Implementation and setup](https://github.com/Mathew-O/Kindred-MC/blob/6dc04431e3575dbe788728d0989de1566a710a27/tools/view/README.md).

SHA-256 of Kindred-View.html

`9bc7704aa9504888eb0c3e16b536443d326f2603e7ab71734e6c0c9977a30b29`
