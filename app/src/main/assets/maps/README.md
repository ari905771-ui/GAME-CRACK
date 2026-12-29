# Map assets

The built-in City Fictor world is generated at runtime by the original Kotlin/OpenGL scene code in:
- `game/gl/CityFictorRenderer.kt`
- `game/gl/MeshBuilder.kt`
- `game/WorldBuilderModels.kt`

These procedural meshes are part of this repository; no third-party map pack is redistributed here. Put future map files in this folder only when their author/license and redistribution permission are documented. Prefer CC0 or assets with explicit commercial redistribution permission, and retain attribution for CC-BY assets.


## Full city JSON blueprint

- `full_city_blueprint.json` is a pasteable/importable City Fictor blueprint with 147 placed objects across a larger city layout.
- Import it from the in-game World Builder JSON import/paste action. The existing scene supplies the base roads, sidewalks, terrain, and bridge; the blueprint adds buildings, trees, and street lamps.
- Blueprint codec capacity is 180 placed objects and 256 KB.
- The included Sketchfab map is attributed to Villanueva-Jonatan-32621 and licensed CC-BY-4.0. The JSON is a procedural layout inspired by its city-object categories, not a 1:1 conversion of the GLB geometry.
