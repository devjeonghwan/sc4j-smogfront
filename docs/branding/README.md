# Branding

**English** | [한국어](README.ko.md)

The launcher art of the Smogfront mod: an icon and a wide banner.

- [Files](#files)
- [Exporting](#exporting)

## Files

| File | Contents |
|---|---|
| `icon.svg` | launcher icon, source (512 x 512) |
| `icon.png` | launcher icon, 1024 x 1024 pixels |
| `icon-tower.png` | the tower in the launcher icon (1024 x 1024); `icon.svg` holds a JPEG copy of it |
| `banner-wide.png` | wide banner, source of the launcher banner (1920 x 640) |

The mod jar carries exports from the resources:

| File | Exported from |
|---|---|
| `src/main/resources/meta/icon.png` (512 x 512) | `icon.svg` |
| `src/main/resources/meta/banner.png` (1792 x 256) | `banner-wide.png`, the band with the towers |

## Exporting

`python assets/2d/cut.py` writes the launcher banner ([Assets](../assets.md)).

The icon is exported from its SVG. The SVG uses filters: render it with a browser engine, not ImageMagick's built-in SVG renderer.

1. For a size `W x H`, write a page next to the SVG that shows it at that size:

   ```html
   <!doctype html><html><body style="margin:0;background:transparent"><img src="<image>.svg" width="W" height="H" style="display:block"></body></html>
   ```

2. Take a transparent screenshot of it with a Chromium-based browser (Chrome, Chromium or Edge) in headless mode:

   ```text
   <browser> --headless=new --disable-gpu --hide-scrollbars --allow-file-access-from-files --default-background-color=00000000 --window-size=W,H --screenshot=<out>.png <page>.html
   ```
