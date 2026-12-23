# Swiss Grid design system

## Tokens (`ui/theme/Color.kt`)

| Token | Architectural Dark |
|-------|----------------------|
| canvas | `#0B0B0B` |
| surface | `#141414` |
| surfaceAlt | `#1B1B1B` |
| ink | `#F4F4F4` |
| inkSecondary | `#A8A8A8` |
| inkMuted | `#6E6E6E` |
| signal | `#FF3333` |
| lineInner | `#2B2B2B` |
| lineStrong | `#E8E8E8` |

Geometry: `0dp` corner radius throughout the grid UI. The home power control is
an intentional exception: a 160dp Canvas-rendered metal bezel with radial and
sweep gradients plus state-driven neon glow. Other components stay flat.
Rules: `1dp` internal separators, `2dp` structural anchors.

## Typography (`ui/theme/Type.kt`)

| Style | Family | Weight | Size | Tracking |
|-------|--------|--------|------|----------|
| hero | SansSerif | Black | 34sp | -0.02em |
| heroSmall | SansSerif | Black | 24sp | -0.02em |
| sectionTitle | SansSerif | Bold | 13sp | +1.4sp, uppercase |
| body | SansSerif | Normal | 14sp | -0.1sp |
| button | SansSerif | Black | 16sp | +1.2sp, uppercase |
| mono / monoStrong / monoLarge / monoIndex | Monospace | Normal/Bold | 12-20sp | +0.4...1.0sp, uppercase usage |
| navLabel (= `monoIndex`) | SansSerif | Medium | 11sp | +0.4sp |

Home-screen secondary copy (slogan, `ВРЕМЯ ПОДКЛЮЧЕНИЯ`, `КОНФИГУРАЦИИ`,
status pill, subscription rows) uses `navLabel`, so the screen shares one
typographic grid with the bottom bar.

## Grid components (`ui/components`)

* `StructuralRule`, `VerticalRule` - full-width/height hairlines.
* `SectionHeader(index, title)` - `01 // TITLE` with a `2dp` top rule.
* `ModuleLabel`, `MonoValue` - technical captions in monospace.
* `NavChrome` is the single button surface for the whole app: `RoundedCornerShape(14.dp)`,
  `card` container at `0.94` alpha, hairline `Color.White.copy(alpha = 0.14f)`,
  square buttons `44 x 44 dp`, text buttons `44 dp` high, icons `24 dp`
  (compact text-button icons `20 dp`) in `ink`, labels in the bottom-bar
  `navLabel` style. The bottom-bar tabs draw through the same
  `Modifier.navSurface(navContainer(active))`, so a button and a navigation tab
  are the same graphic. Header actions are vector `Icons.Rounded.Add`,
  `MoreVert`, `Refresh`, `ChevronRight`; the servers screen pairs
  `ContentPaste` / `EditNote` / `QrCodeScanner` / `Speed` / `NetworkCheck` /
  `QrCode` / `Edit` / `Delete` at `20 dp` with its labels.
  `SharkoIconButton` builds the square icon button, `NavPlateButton` the text
  one (`SharkoOutlineButton` and `FilterChip` delegate to it), and
  `SharkoPrimaryButton` keeps the inverted `ink` fill on the same shape.
* `Modifier.sharkoPressable` fires a haptic on every press:
  `View.performHapticFeedback(VIRTUAL_KEY, FLAG_IGNORE_GLOBAL_SETTING or
  FLAG_IGNORE_VIEW_SETTING)` first, and when the view reports it was not
  handled (MIUI/HyperOS) a `VibrationEffect.createOneShot(20 ms)` pulse through
  `VibratorManager`/`Vibrator` (requires `VIBRATE`).
* `SharkoMonogram` - centered `S//T` text inside a square frame.
* `BottomGridBar` - two equal `01...02` cells for Connection and Settings,
  separated by a `1dp` rule; nested screens retain their parent tab selection.
* `NeonPowerButton` - centered circular control with a muted disconnected ring,
  pulsing blue connecting ring, and bright blue connected state.
* `SwissDialog`, `GridTextField`, `GridSearchField` - square-cornered inputs
  and dialogs.

## Motion

* Screen changes slide horizontally by a fraction of the width and cross-fade
  (`slideInHorizontally + fadeIn` on push, `slideOutHorizontally + fadeOut` on
  pop, `200-240 ms` with `FastOutSlowInEasing`) so navigation feels native
  without touching the VPN state.
* The power button lights up when the tunnel is up: `drawBehind` paints two
  radial-gradient halos plus two neon ring echoes in `#0099FF / #00B4FF`,
  breathing with `rememberInfiniteTransition` (`2750 ms`,
  `FastOutSlowInEasing`, reverse) and fading through `animateFloatAsState`
  (`650 ms`) on disconnect.
* Inner screens use the same chrome: `SharkoBackButton` (`12 dp`, `ArrowBack`
  20 dp + label), a `ExpandLess/ExpandMore` icon plate per server row,
  vector icons inside settings rows, journal actions and every dialog action.
* The matrix background is a three-pass depth-of-field rain: a dense `7 sp`
  far layer at `alpha 0.12-0.22` and `0.42x` speed, an `11 sp` middle layer and
  a bold `17 sp` front layer at `1.45x`, each with its own `MatrixSimulation`
  (`speedScale` / `trailScale`). Heads are `#E0FFE8` with a `setShadowLayer`
  halo, tails run `#00FF41` to `#00C832` with a `pow(1 - d/trail, 1.8)` fade,
  glyphs mutate every `190 ms`. Words/glitch easter eggs stay on the front layer
  in the same green.
* The matrix background keeps its own clock: frames step every `33 ms`, the
  animation stops below `RESUMED`, and the platform cannot be forced to
  animate anything else.

## Routing surfaces

* Routing destinations use the same numbered section headers and full-width
  grid rows, with square selection markers and a compact `+` action for rules.
* Split-tunneling and geo-resource screens keep package names, file sizes,
  update times, and download state in the monospace telemetry style.

## Accessibility

* Every interactive element exposes `contentDescription` (buttons, chips,
  monogram, rows, scanner).
* Touch targets >= `48dp`; primary trigger is `56dp` high.
* Text never truncates critical telemetry; monospace values wrap to two lines.
* Layout works down to `360dp` width; typography scales with the system font
  scale because only `sp` units and intrinsic layouts are used.
