# MASTER COMMAND — Glass FX Wallpaper Maker

**Project:** Glass FX Wallpaper Maker  
**Platform:** Native Android  
**Repository:** https://github.com/basittv17-creat/Glass-FX-Wallpaper-Maker  
**Primary goal:** Transform one user-selected photo into a premium, high-resolution wallpaper using creative photo shapes, shattered-glass shards, and device-adaptive composition.

## 1. Product mission

Build a real Android photo-to-wallpaper editor. The user selects a photo, chooses a composition, customizes it, previews it at the correct screen ratio, and then saves, shares, or applies it as the home-screen and/or lock-screen wallpaper.

The app must transform the user's actual photo. It must not merely place a generic sticker or icon over the image. Important templates must clip, split, transform, repeat, and rearrange actual regions of the selected photo.

Signature templates:
- **Photo Apple:** the user's photo is clipped into an apple silhouette, optionally surrounded by floating photo shards.
- **Photo Heart:** the selected photo appears inside a heart shape, with glass facets, highlights, depth, and customizable background.
- **Broken Photo Heart:** a heart made from separate photo pieces, with a visible crack/gap; both halves and loose fragments can be moved and rotated.
- **Shattered Photo:** the original photo is divided into polygonal glass shards that can spread, tilt, rotate, scale, and show edge highlights and shadows.
- **Crystal / Glass Portrait:** a layered glass, crystal, prism, and refraction-inspired composition.
- **Freeform Wallpaper:** combine photo cut-outs, fragments, gradients, particles, glow, and glass overlays.

The result must look polished and intentional. Every template must remain editable after selection.

## 2. Technology decision

Use **native Android with Kotlin, Jetpack Compose, and Material 3** as the default technology stack.

Do not use Flutter solely for familiarity. Native Kotlin is preferred because this app relies on Android's photo picker, image decoding, display/window metrics, storage, wallpaper APIs, and GPU rendering. Flutter may only be selected if a written technical evaluation proves a meaningful advantage without weakening native image performance or Android integration.

Recommended architecture:
- Kotlin for app and image-processing logic.
- Jetpack Compose + Material 3 for screens and editor controls.
- Android Canvas and Path for vector masks, clipping, and geometry.
- A dedicated rendering engine using Android graphics APIs. Evaluate OpenGL ES 3.0 or suitable Android shader/GPU APIs for intensive real-time effects.
- Coroutines for background work and progress reporting.
- Room only if local projects/history are implemented.
- Gradle Kotlin DSL for build configuration.

Keep the rendering engine independent from screen composables. The same composition/rendering code must power the editor preview and the final full-resolution export so the saved wallpaper matches the preview.

Before adding third-party libraries, verify current maintenance, Android compatibility, licence, size impact, offline support, and whether the effect can be implemented efficiently with native code.

## 3. Repository and development rules

1. Work in the existing public repository and the main branch. Do not create extra branches unless the owner asks.
2. Never delete or replace this master command. Preserve its requirements when updating it.
3. Do not guess the final Android applicationId/package name. Confirm it with the owner before scaffolding the Android project. Once approved, keep it unchanged.
4. Mark tasks honestly as NOT STARTED, IN PROGRESS, BLOCKED, or VERIFIED. Never invent completion status.
5. Commit logically grouped, working changes with descriptive messages. Do not commit broken code merely to show progress.
6. Do not add large sample photos, model binaries, or generated assets without measuring APK/AAB size and checking redistribution licences.
7. Do not use screenshots or PNG files as substitutes for application UI. Build the UI with Compose and create masks/effects procedurally where practical.
8. Keep the app lightweight. Lazy-load tools, release temporary bitmaps, reuse buffers safely, and avoid holding multiple full-resolution bitmap copies in memory.
9. Never commit API keys, passwords, GitHub tokens, signing keys, or private user data.
10. Core photo selection, editing, preview, export, save, and wallpaper setting must work offline. Internet must not be required for the core workflow.
11. Do not bump versionCode/versionName for every test build. Change release version values only when preparing a release.
12. Do not claim Play Store readiness until release checks, privacy disclosures, and a signed release build have been verified.

## 4. User journey and screens

### First launch
- Show a short welcome screen and a clear Choose Photo action.
- Use Android's system Photo Picker (or the currently recommended system document picker) so the user grants access only to the photo they choose.
- Do not request broad gallery/storage access when the system picker is sufficient.
- Explain optional permissions in context and request them only when the related feature is used.
- Open the editor after a photo is selected.

### Main editor
- Large central live preview.
- Top actions: Back, Undo, Redo, Preview, Save/Export.
- Main tool categories: Templates, Shape, Glass, Shards, Background, Color, Glow, Particles, Subject, Crop/Position.
- Scrollable bottom tool rail that works on narrow phones.
- Sliders or simple controls for opacity, intensity, blur, shard separation, rotation, scale, glow, and particle density.
- Reset the selected effect and provide a confirmation before Reset All.
- Show progress for long operations and allow safe cancellation where practical.

### Export
- Save to device, Share, Set Home Screen, Set Lock Screen, and Set Both where supported.
- Show success only after the operation succeeds; show a useful error otherwise.
- Preserve image quality and correct orientation.
- Always provide a final preview before applying the wallpaper.

## 5. Photo import and safety

- Correct EXIF orientation so photos never appear sideways.
- Support common image formats through platform-supported decoders.
- Handle very large images without decoding unnecessary full-size copies.
- Use a preview-sized working image while retaining a safe route to the original source for full-resolution export.
- Keep editing non-destructive and reversible; never overwrite the original photo.
- Handle unavailable/revoked photo URIs, unsupported files, corrupt images, and decode failures gracefully.
- Never silently upload, transmit, or share selected photos.

## 6. Device-adaptive wallpaper dimensions — mandatory

Never use one fixed canvas size for every phone.

Implement a **Fit to This Device** mode:
1. Read the current device's actual display/window pixel dimensions using appropriate modern Android window/display APIs.
2. Determine active orientation and target aspect ratio.
3. Build the preview at that ratio and include safe visual zones for system bars and the lock-screen clock where practical.
4. Generate export pixels suitable for the device. Do not unnecessarily upscale a low-resolution source photo; warn the user when quality may be limited.
5. Keep important subjects inside a configurable safe area so launcher/lock-screen cropping does not cut them off.
6. Account for launchers that pan, crop, or apply parallax. Use OS-reported desired wallpaper dimensions when available; otherwise use measured screen dimensions and a clear crop preview.
7. Offer Fit, Fill/Crop, Original Ratio, Portrait, Landscape, and Custom modes.
8. Recalculate preview when orientation or window size changes.
9. Show output dimensions and aspect ratio before export.
10. Test tall/narrow, standard, and wide screen ratios.

A larger display does not automatically mean export should be wastefully huge. Apply a sensible resolution/memory cap while preserving visible quality.

## 7. Photo-to-shape and shard engine

This is the signature feature and must receive high priority.

### Vector shape masks
Create editable vector masks for at least:
- Apple silhouette.
- Whole heart.
- Broken heart with two independently editable halves.
- Polygon/geometric crystal.
- Freeform shard cluster.

Use vector paths or procedurally generated geometry, not tiny raster masks stretched to wallpaper size. Keep edges smooth at export resolution.

### Split the user's photo into real pieces
- Divide the source photo into polygonal regions/shards.
- Every shard must display the correct corresponding region of the original photo, not an unrelated repeated crop.
- Use deterministic geometry so Undo/Redo and reopening a project preserve the same composition.
- Let users control shard count, size, spread, rotation, tilt, scale, gap, depth, and shadow.
- Support clipping the shard composition into an apple, heart, or other silhouette.
- For Broken Photo Heart, create a clear split with independently adjustable halves and optional floating fragments.
- Use clipping paths and transforms carefully to avoid seams, stretching, and missing pixels.
- Add optional edge highlights, bevel-like strokes, reflections, and subtle shadows to suggest real glass.
- Provide Regenerate Shards while preserving Undo.

### Composition controls
Shape size/position; photo focal point and zoom; piece separation and rotation; background fill/gradient/image; layer order and opacity; optional outline, glow, and shadow. Every meaningful edit must support Undo/Redo.

## 8. Glass and visual effects

Provide adjustable, combinable effects:
- Shattered/broken glass.
- Clear glass panels and crystal facets.
- Translucent overlays and opacity blending.
- Prism/rainbow refraction-inspired highlights.
- Neon glow and soft bloom.
- Golden, silver, blue, purple, and custom-color particles.
- Light streaks, bokeh, sparkles, and dust.
- Gradient/solid backgrounds.
- Edge highlights, depth, shadows, and subtle blur.

Effects must be switchable and adjustable. Do not obscure the photo so much that it becomes unrecognizable. Add intensity controls and a before/after comparison.

Use GPU acceleration where useful, with a quality CPU fallback for devices with limited GPU support. Shader/resource failures must not crash the editor.

## 9. Background removal and subject handling

- Provide **With Background** and **Remove Background** modes.
- Prefer on-device/offline processing. Never upload user photos to a server.
- Evaluate a maintained, correctly licensed on-device segmentation solution.
- A selfie/person segmentation model is not a universal object-removal model. Distinguish portrait cut-out from general object/background removal and do not promise unsupported accuracy.
- If a model is bundled, measure APK/AAB size impact. If model files are downloaded separately, explain that internet is needed for the first download and provide progress, retry, integrity validation, storage checks, and offline-ready status.
- Never claim offline readiness until all required model files are installed and verified.
- Add manual erase/restore refinement if feasible.
- Keep the original photo recoverable and allow background removal to be disabled.

## 10. Project state, performance, and accessibility

- Persist projects/history locally only if the feature is implemented.
- Prefer saving a compact edit recipe (masks, effect values, positions, colors, layer order, and a recoverable source reference) instead of duplicating huge bitmaps.
- Warn when a source photo is no longer accessible.
- Run decoding, segmentation, and export off the main thread.
- Show progress for model setup, segmentation, and export.
- Handle low-memory phones with reduced preview resolution and graceful recovery.
- Release bitmaps, shader programs, and temporary files when no longer needed.
- Use accessible labels/content descriptions and adequate touch targets.
- Add localization structure. Begin with English and Pakistani Urdu only when translations are supplied and verified.

## 11. Privacy policy and GitHub Pages website

- Core editing must run on-device.
- Do not collect analytics, identifiers, contacts, or location unless a separately approved feature genuinely requires them.
- Do not request internet permission without a documented feature that needs it.
- Request only the minimum Android permissions. Prefer Photo Picker and Storage Access Framework.
- Create a truthful privacy-policy.html covering actual app behavior, data handling, third-party SDKs/models, permissions, retention, and a contact method.
- Create an index.html for the GitHub Pages home page.
- Add and validate a GitHub Actions Pages deployment workflow because this repository is configured for workflow-based Pages publishing.
- Website base URL: https://basittv17-creat.github.io/Glass-FX-Wallpaper-Maker/
- Expected privacy policy URL after publication: https://basittv17-creat.github.io/Glass-FX-Wallpaper-Maker/privacy-policy.html
- Verify the live page before giving the link to the owner for Play Console.
- Re-audit and update the policy whenever data practices or included SDKs change.
- Never claim "no data collected" until dependencies and code have actually been audited.

## 12. Testing and quality gates

Create automated tests where practical and maintain a manual phone test checklist.

Required tests:
- Photo selection, cancel, revoked URI, unsupported and invalid files.
- EXIF rotation and different source image dimensions.
- Apple, heart, broken-heart, and shard mask geometry.
- Verify each fragment maps to the correct source-photo region.
- Undo/Redo and reset behavior.
- Preview-to-export visual consistency.
- Tall, standard, and wide screen ratios.
- Portrait/landscape and window-size changes.
- High-resolution export without out-of-memory crashes.
- Save/share/set-wallpaper success and failure handling.
- Offline behavior, first-time model setup, and missing model files.
- GPU failure and CPU fallback.
- Accessibility labels and narrow-screen layout.
- Privacy audit for hidden uploads or unintended image/network transfer.

Do not mark a phase VERIFIED until tests pass on an emulator and, before release, at least one physical Android phone.

## 13. Milestone roadmap

**M0 — Project definition**
- Inspect repository and this master command.
- Confirm applicationId/package name with owner.
- Choose minSdk/targetSdk only after checking current Android and Google Play requirements.
- Create a clean native Kotlin project on main.

**M1 — Buildable foundation**
- Gradle setup, Compose Material 3, navigation, theme, and reproducible debug build.
- Document build commands.

**M2 — Photo import and adaptive canvas**
- System picker, EXIF handling, preview pipeline, device-adaptive canvas, crop/safe-area preview.

**M3 — Core editor**
- Editor layout, layer model, controls, non-destructive state, Undo/Redo.

**M4 — Signature templates**
- Apple, whole heart, broken heart, geometric mask, polygonal photo shards.
- Verify the selected photo itself forms every composition.

**M5 — Glass and finishing effects**
- Facets, reflections, glow, particles, backgrounds, shadows, and GPU fallback.

**M6 — Background removal**
- On-device segmentation evaluation, offline model handling, manual refinement, truthful status and errors.

**M7 — Export and wallpaper**
- Full-resolution renderer, save/share, set home/lock wallpaper, output-size checks.

**M8 — Privacy and Pages**
- Actual privacy audit, privacy-policy.html, index.html, deployment workflow, live URL verification.

**M9 — QA and release candidate**
- Automated/manual testing, performance/memory checks, accessibility, signed AAB, release checklist.

## 14. Definition of done

The app is not complete merely because it compiles or the editor screen looks attractive.

A milestone is complete only when its feature works end-to-end with a real selected photo, exports correctly at full resolution, survives common error cases, performs acceptably on a real phone, has relevant tests/documentation, and is committed to main.

The project is **100% complete** only when M0–M9 are VERIFIED, the release AAB builds successfully, the privacy policy is live and truthful, and the owner has tested the app on their phone.

## 15. Required progress report

After every development session, update README or a dedicated progress file with:
- Current milestone and percentage based only on verified tasks.
- Completed and remaining items.
- Build/test results and exact failures.
- Files changed and commit SHA.
- Owner decisions still required.

Never inflate percentages. Distinguish code completion from physical-device testing, model installation, and release readiness.

---

**Final instruction to the coding agent:** Build a real, offline-first Android photo-to-wallpaper editor whose signature compositions transform the user's own photo into apple, heart, broken-heart, and shattered-glass artwork. Prioritize correct photo geometry, adaptive device wallpaper dimensions, export fidelity, privacy, and stable performance over superficial UI polish. Preserve this master command and execute milestone by milestone on the main branch.


## 16. Owner-approved workflow clarification and design expansion — 2026-12-21

This addendum refines the screen-flow requirements in §4 and the roadmap without removing or relaxing earlier privacy, rendering, testing, repository, or release gates. In particular, the old instruction to open the editor directly after photo selection is superseded by the mandatory sequence below. Design proposals are staged for owner review before native implementation.

### Mandatory import → preparation → editor sequence

1. Open Android's system Photo Picker; allow selection of one gallery image without unnecessary broad storage permissions. Show the selected, correctly oriented photo in the app with Change Photo and **Next**. Do not enter the editor directly.
2. When Next is tapped, present a **Prepare Photo** modal popup/sheet with a prominent image preview above two mutually exclusive small, labelled buttons: **Background Removal Off (Keep)** and **Background Removal On (Remove)**. Show **Apply** below.
3. Off preserves the full original photo. Tapping On immediately starts real, local automatic segmentation when the appropriate verified model is available; do not defer segmentation until Apply. Show live processing state, keep actions responsive, and display the genuinely removed background on success (checkerboard transparency preview). Never pretend instantaneous completion on slow devices or promise universal object-removal accuracy.
4. Keep On/Off reversible. Cancel invalidates the pending operation, and switching Off restores the complete original without requiring another import. A missing model, insufficient storage, invalid URI or processing failure must have an understandable message and retry/keep-background option. Never display a fake cutout or false success.
5. Apply commits the selected valid full-photo or alpha-masked-photo state and opens the editor. Disable Apply while a requested removal is pending or failed, unless the user explicitly switches to Keep. Store the alpha mask in original photo coordinates; preserve the original and support non-destructive editing. If a verified model requires an initial download, obtain user consent and retain the installation requirements of §9.

### Expanded signature templates and 3D-look art direction

In addition to all existing templates, implement **Broken Apple**, **Shattered Moon** (crescent/full-moon photo shapes and independently movable fragments), and **Crystal Tears** (teardrop-shaped photo crystals and optional floating tear pieces). Expose a catalog with complete Photo Heart, Broken Photo Heart, Shattered Glass, Crystal Portrait, and Freeform Shards. Use deterministic paths, alpha masking, source-photo mapping, and per-piece transforms. Do not use generic stickers to replace these designs.

Create realistic 3D-look depth with beveled glass edges, reflections, highlights, controlled perspective/tilt, layered shadows, transparent facets, prism color, glow and particles; evaluate actual GPU implementation and CPU fallback. Every relevant property should remain adjustable. Keep the photo recognizable, and never claim physically accurate glass simulation until verified.

Keep a visibly accessible **Photo Opacity** slider (0–100%) below the wallpaper preview; it changes photo visibility independently of wallpaper background and glass intensity. Add controls for glass intensity, shard spread, piece positioning/rotation/scale, depth, glow, colors and particles. Preserve Undo/Redo and Compare. For native preview/export, use device-specific dimensions and safe areas per §6; a fixed aspect ratio is acceptable only for a labelled visual design mockup.

### Design-first gate and roadmap refinement

- M0 now requires owner review of the photo-selection/Next, preparation popup, editor and signature template designs before native scaffolding; confirm applicationId and SDK requirements separately before scaffolding.
- M2 includes the selected-photo confirmation and Next action plus navigation to the preparation popup.
- M3 includes the popup's Off/On/Apply interface, pending/error states, and persistent opacity control; actual tested segmentation belongs to M6 and must not be represented as implemented before it is ready.
- M4 includes Broken Apple, Shattered Moon, Crystal Tears in addition to the original templates and correct original-photo mapping.
- M5 includes adjustable 3D-look glass treatments and GPU/CPU parity checks. M6 must integrate genuine auto removal on On, restored original on Off, model readiness, cancellation and validated Apply.
- Validate portrait and general-object imports, both photo-preparation routes, model error races, each new template's source mapping, and the independent photo-opacity behavior along with all earlier QA tests.

Design materials: [UX and template specification](design/UX_DESIGNS.md) and [interactive browser design concept](design/preview.html). The concept is a reference only, not a native Android app, production rendering engine, export feature, or background-removal implementation. The native UI remains Compose + Material 3. Continue on main only; do not mark milestones VERIFIED based on a design prototype.
