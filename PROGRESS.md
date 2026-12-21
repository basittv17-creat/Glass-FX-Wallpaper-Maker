# Physical-device feedback and editor fixes · 2026-12-21

Current milestone M0–M7 IN PROGRESS; M9 IN PROGRESS. M8 NOT STARTED. Verified milestones: 0/10 (0%). Native implementation has no reliable percentage estimate. Physical testing has begun and coverage remains incomplete; model/device verification and release readiness are not complete.

## Owner's physical-phone feedback

An owner-supplied screenshot shows an imported image rendered in the Broken Apple editor on a real Android phone. The portrait's head was cropped by the original fill placement, and the horizontally scrolling top toolbar partially obscured Export. This proves an editor screen was reached on a phone, but does not verify background-removal accuracy, saving, wallpaper setting, or the new fixes on a phone. The private test image was not added to the public repository.

## Changes in 4ddd670d703fd70055f57fe6bc16d12bc29826af

- `Geometry.kt` and `GeometryTest.kt`: normalized source framing, inset fit zones, aspect-ratio-preserving placement, fit/fill and focal-point regression tests.
- `Photos.kt`: preserve the segmentation alpha mask and padded source bounds; apply the same mask to the export-resolution source instead of running segmentation again.
- `Renderer.kt`: use one source region and mapping for all fragments; subject-fit placement within the shape, separate particle/shard random seeds, layered rim highlights, reflective gradients and depth-like shadows. GPU rendering is still outstanding.
- `MainActivity.kt`: keep Back, Undo/Redo, Compare and Export within the available width (two-row fallback); direct Opacity/Glass/Zoom, template and tool menus; separate Fit and Fill controls; default to Fit after successful portrait removal; live debounced preview and one undo step per slider gesture. Reset respects the current photo-preparation mode. The export screen shows fixed Save/Share/Home/Lock/Both controls.
- Original Master Command and application ID preserved; versionCode unchanged. All edits are on main.

## Build and test evidence

- [Debug CI run](https://github.com/basittv17-creat/Glass-FX-Wallpaper-Maker/actions/runs/50816366580): Gradle `testDebugUnitTest assembleDebug --stacktrace` and artifact upload succeeded. Workflow completed successfully.
- [APK archive](https://github.com/basittv17-creat/Glass-FX-Wallpaper-Maker/actions/runs/50816366580/artifacts/17444034075) is available; artifact ID 17444034075 is from the code commit above.
- Independent geometric smoke check: sampled the Apple, Broken Apple, Heart, Broken Heart, Moon, Tears and Crystal SVG paths into 1000×1000 test masks; every pixel within each inset subject-fit zone lay inside the respective sampled mask. This is a static geometry check, not an Android screenshot or segmentation-quality test.
- Compilation and unit tests succeeded. No Android device/emulator was available to test the new editor visually from this workspace. An improved build must be retested on the owner's phone with the same photo and physical wallpaper export.

Remaining: actual portrait and general-object model QA, subject fit/zoom through all templates, full-resolution parity, orientation/narrow-screen layout and accessibility, performance and memory profiling, advanced GPU effects, manual segmentation refinement, export/launcher safe areas, privacy audit, Pages and signed release AAB. The debug APK is not a release.

---

# Native Android session · 2026-12-21

Current milestone M0 IN PROGRESS. Owner supplied Com.awasigogera.glassfxwallpapermaker. Native work started on main. Android 10 minimum selected for MediaStore scoped saves. Target and compile SDK 36.

- Native code IN PROGRESS. No reliable code percentage. 0/10 milestones VERIFIED (0%) against the complete acceptance criteria.
- M1–M7 IN PROGRESS. Compose screens, picker, confirmation, person segmentation, recipe history, Canvas masks, seeded Voronoi cells, opacity, lighting, adaptive output, PNG save/share and wallpaper calls implemented.
- Model integration IN PROGRESS. Bundled ML Kit selfie dependency. Offline installation and accuracy checks 0% verified. No general object model.
- M8 NOT STARTED. M9 IN PROGRESS for unit tests only. Physical testing 0%, release readiness 0%. No signed release AAB.
- Local Android build BLOCKED because Android SDK and Gradle are unavailable here. GitHub Actions ran Gradle 8.11.1 with JDK 17. Manifest XML parse passed.
- 65c599d110e23c50d387b5dce92fd7eff767d902 added settings.gradle.kts, gradle.properties, .gitignore, app/build.gradle.kts, AndroidManifest.xml, MainActivity.kt, Photos.kt, Renderer.kt, Geometry.kt, GeometryTest.kt and .github/workflows/android.yml. [First CI](https://github.com/basittv17-creat/Glass-FX-Wallpaper-Maker/actions/runs/50803471689) passed tests and debug assembly.
- 63d5c8d102e1c8141a0a525133b1a31b2d75faed changed MainActivity.kt and Photos.kt for sizing and reset. [Sizing CI](https://github.com/basittv17-creat/Glass-FX-Wallpaper-Maker/actions/runs/50803628250) passed unit tests, debug assembly and artifact upload.
 
Remaining work includes GPU effects, full layer editing and independent fragment placement, safe area and launcher handling, general object segmentation, manual masking, high-resolution preview parity (portrait mask currently recomputed at export), lifecycle and memory tests, accessibility, privacy audit, Pages and signed release. No owner decision blocks debug testing. Owner phone QA and release signing remain outstanding.

Session documentation: README.md and PROGRESS.md.

---

# Development Progress — 2026-12-21

**Current milestone:** M0 — Project definition (IN PROGRESS)  
**Session scope:** Owner-requested design review only; native implementation paused.

| Measure | Status |
|---|---|
| Verified milestones | 0/10 (0% of milestones VERIFIED) |
| Native Android feature implementation | 0% — no Android project yet |
| Physical Android testing | 0% — not performed |
| Model installation/verification | 0% — not started |
| Release readiness | 0% — no APK/AAB or release verification |

These percentages distinguish actual native work from the design concept. Design review is in progress and no milestone has been marked VERIFIED.

| Milestone | Status |
|---|---|
| M0 — Definition and design | IN PROGRESS |
| M1 — Buildable foundation | NOT STARTED |
| M2 — Import and adaptive canvas | NOT STARTED |
| M3 — Editor | NOT STARTED |
| M4 — Templates | NOT STARTED |
| M5 — Glass effects | NOT STARTED |
| M6 — Background remover | NOT STARTED |
| M7 — Export | NOT STARTED |
| M8 — Privacy & Pages | NOT STARTED |
| M9 — Final QA | NOT STARTED |

## Completed this session

- Inspected existing public repository and main branch; pre-session repository contained only MASTER_COMMAND.md.
- Preserved original master command text verbatim and appended §16 (mandatory photo selection, Next, prepare photo popup with Off/On and Apply, expanded photo-based templates and opacity control).
- Wrote UX and acceptance-test design proposal.
- Wrote a standalone local browser design concept with eight template illustrations, photo selection, flow navigation, photo-opacity, glass-intensity and shard-separation previews.
- Confirmed contents of all three changed files on main match the committed design sources. No new branch created.

## Verification and exact limitations

- JavaScript syntax check: PASS.
- Mocked DOM/Canvas smoke test: PASS (eight templates, Off/On status, Apply, template selection, opacity changes). The mock verifies script state transitions, not browser visuals or pixel geometry.
- Browser visual test: BLOCKED in the execution environment. Exact error: `/usr/bin/chromium: 153: exec: /usr/lib/chromium/chromium: not found`.
- Android debug build, emulator tests, actual segmentation, GPU/CPU rendering, export, real-device QA, privacy audit, Pages publishing and signed AAB: NOT STARTED.
- Browser prototype On explicitly does not remove any real background; no falsely implemented AI feature is claimed. Designs use illustrative simplified canvas geometry, not native production algorithms.

## Changed files

- MASTER_COMMAND.md — append-only requirements update
- design/UX_DESIGNS.md — design and native acceptance criteria
- design/preview.html — design-only browser prototype
- PROGRESS.md — this progress report (separate documentation commit)

Design commit SHA: `fe5f3dba3e996fa05028e9a4711e71e31fd0a1cd`  
Base commit SHA: `4604dfc3a98a81bd908d86664722c951dd46e058`  
Branch: `main`

## Remaining and owner decisions

- Owner to approve (or request changes to) the proposed ink/cyan/lilac style, navigation and eight creative template concepts.
- Owner to confirm an Android applicationId/package name before native project scaffolding; none was assumed.
- After design approval, verify current Android/Play requirements, choose SDK compatibility, evaluate appropriate licensed offline segmentation model, then proceed sequentially M0–M9.
