# Branding

**English** | [한국어](README.ko.md)

The launcher art of the Smogfront mod: an icon and a wide banner.

- [Files](#files)
- [Exporting](#exporting)

## Files

| File | Contents |
|---|---|
| `icon.png` | launcher icon, source (1024 x 1024) |
| `banner-wide.png` | wide banner, source of the launcher banner (1920 x 640) |

The mod jar carries exports from the resources:

| File | Exported from |
|---|---|
| `src/main/resources/meta/icon.png` (256 x 256) | `icon.png` |
| `src/main/resources/meta/banner.png` (1792 x 256) | `banner-wide.png`, the band with the towers |

## Exporting

`python assets/2d/cut.py` writes both exports ([Assets](../assets.md)).
