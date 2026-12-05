# Changelog

All notable changes to OctoClient. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.0] - 2026-12-02

### Added

- OctoClient for Minecraft 26.2 (Fabric, Java 25): a dark utility client with its
  own module catalog, HUD and cosmetics.
- Settings menu on RSHIFT: the OneConfig window with its navigation, search,
  profiles and keybind page, opening directly on the OctoClient module list;
  left-click a module to toggle it, right-click to unfold its settings.
- HUD editor on INSERT: move, scale, align and dock HUD elements with snapping
  guides, edge hints and saved positions.
- HUD modules for the watermark, keystrokes, FPS, CPS, ping, coordinates, armor,
  potions, session, TPS, scoreboard and players, among others.
- Cosmetics catalog with capes, bandanas, wings, hats, accessories, auras,
  shields and nametags; card previews are rendered from the model or texture.
- Cosmetics page with search, filter chips and a live preview on every card.
- Styles page: every card look as a preview, one click applies it.
- Cosmetics API: the equipped loadout is stored under the player's UUID and
  fetched for other OctoClient users, even on servers without the mod.
- Launcher bridge: cosmetics equipped in the launcher are applied on startup and
  while the game runs.

### Changed

- Menu, HUD frames and the cosmetics page share one glass look with configurable
  card shape, corner radius and color.
- Module settings keep their existing names, defaults, ranges and persistence.

### Fixed

- Cape, bandana and wings previews showed the raw texture instead of the shape.
- The HUD in OneConfig's editor showed empty panels instead of the active
  elements.
