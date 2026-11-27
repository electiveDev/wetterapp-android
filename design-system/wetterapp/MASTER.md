# Wetterapp UI tokens

## Direction

Radar-first, calm and legible. The map and the current rain timeline lead the experience. Use solid high-contrast cards; use translucency only for map controls where the map remains visible behind them. Avoid remote fonts and decorative emoji.

## Colors

| Token | Light | Dark | Use |
|---|---|---|---|
| Primary | `#087BAA` | `#79D0F5` | Main actions, observed data |
| Secondary | `#F59E0B` | `#F59E0B` | Location marker and forecast accent |
| Background | `#F0F8FC` | `#07141D` | App canvas |
| Surface | `#FFFFFF` | `#10232F` | Cards and controls |
| Surface variant | `#E3F0F6` | `#19313E` | Secondary regions |

## Interaction

- Keep touch targets at least 48 dp and describe icon-only actions for accessibility.
- Keep data refresh in the foreground lifecycle and avoid map recreation when the selected frame or opacity changes.
- Distinguish observed frames from predictions in the timeline and map overlay labels.
- Show missing or stale data explicitly; never substitute sample values.
- Use system typography and support system/light/dark appearance.
