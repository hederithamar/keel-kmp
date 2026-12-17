# extras/drawing

The drawing engine. Optional: turned on with `extras=drawing` in `project.properties` ([how](../README.md)). It only depends on
`foundation/designsystem`.

| Piece | What it is |
| --- | --- |
| `Sketch` | The drawing: strokes and shapes, not an image. It weighs a few KB, looks sharp on any screen and is what gets saved or sent |
| `Pad` | What the person chose while drawing (tool, color, thickness, outline or fill). Your ViewModel holds it |
| `SketchCanvas` | The canvas: draws with one finger, zooms and pans with two |
| `PadTools`, `ProDrawing`, `WideDrawing` | The toolbars: vertical (compact), landscape ("PRO mode") and for large screens |
| `Bucket` | The paint bucket: fills the closed area where it was tapped |
| `SketchImage` | The drawing as an image, to save or share it |
| `Guides` | Guides to draw in parts among several people |
| `Landscape` | Turning the screen sideways without depending on auto-rotate (Android and iOS) |

The toolbars sit on a dark background and receive the accent color of whoever uses them. The 12 quick colors are fixed
crayons, not theme colors.

Tests: `./gradlew -Pkeel.extras=drawing :extras:drawing:jvmTest`.

**Not verified on screen inside Keel**: it compiles and passes its tests, but no app in the base shows it.
