# Glass FX — UX & signature design proposal (v1)

Status: **IN PROGRESS — design review, not Android implementation**.

Open [preview.html](preview.html) locally in a modern browser to explore the proposed layout and eight wallpaper styles. The prototype has no network dependencies, includes procedural sample artwork, and can display a photo selected from the device for preview. It is a design aid only; the shipped UI will be native Compose/Material 3, never an HTML view or PNG screenshot. The browser board arranges the three steps side by side on a wide display and vertically on a phone so the owner can compare them.

## Screen designs

| Screen | Main design | Action and required result |
|---|---|---|
| Welcome & gallery | Dark ink surface, clear Choose Photo button; Android system picker | Select one photo; show its oriented preview. Cancel returns without changing the project. |
| Selected photo | Large photo centered, discreet change-photo action, one strong Next button | Next opens Prepare Photo, not the editor. Next is disabled until there is a valid imported photo. |
| Prepare Photo popup | Material 3 modal sheet/dialog; image above, compact mutually exclusive Off/On segmented control, Apply below | Off preserves the background. On immediately starts on-device segmentation and previews the true cutout if successful. Show processing, retry, and optional refine. Apply commits the confirmed photo/mask only when ready and enters the editor. |
| Main editor | Full-size device-ratio live canvas; top Back, Undo, Redo, Compare, Export; horizontal template/tool rail; compact lower controls | Choose a template to rearrange actual regions of the photo. Opacity slider is always easy to reach beneath the preview. Other tool panels expose glass, shard gap, glow, lighting, background, crop and positioning. |
| Export | Edge-to-edge final preview; width × height and aspect ratio; quality warning if needed | Save, Share, Set Home/Lock/Both where supported. Report actual OS outcome. |

## Prepare Photo: essential states

- Default **Off / Keep** shows the full original; toggling Off restores original pixels even after a successful cutout.
- **On / Remove** must begin segmentation immediately after the tap, without waiting for Apply. If the correct verified offline model is installed, no internet is required.
- While segmentation runs: show the photo, a progress indicator and accessible status; prevent Apply from committing an unfinished result; offer cancellation. Repeated taps, changed URI, or leaving the popup must cancel or invalidate stale results.
- Success: show the actual alpha-masked subject on a checkerboard; let the user compare original and cutout. Enable Apply.
- Failure / model missing: keep the original visible, show a helpful reason and Retry/Keep Background. If model installation needs internet, ask before download and accurately report availability. Do not silently switch On to a person-only model for arbitrary objects.
- Apply Off opens the editor with the original; Apply On opens it with the verified cutout. The source URI/pixels remain immutable. An alpha mask in original-image coordinates is part of the non-destructive edit recipe.
- The browser demonstration does **not** run AI segmentation. Its On state explicitly identifies that limitation; the Apply action demonstrates navigation, not actual removal.

## Wallpaper template catalog

Every signature composition uses the same photo; shapes are vector paths. All shards use stable source-region coordinates and transforms, rather than unrelated cropped repetitions or pre-rendered sticker assets.

| Design | Composition | Editable properties |
|---|---|---|
| Broken Apple | Apple silhouette split by a jagged seam; separate lobes and optional glass fragments | Gap, lobe placement/rotation, leaf, highlight, depth |
| Photo Heart | Complete glass heart filled with the selected photo | Shape size, focal point, facet intensity, edge glow |
| Broken Heart | Two independently movable broken photo halves | Gap, crack angle, half rotation, detached shards |
| Shattered Moon | Crescent/full-moon styles with displaced segments and floating lunar shards | Crescent width, shard count, spread, tilt, rim illumination |
| Crystal Tears | Main teardrop-shaped photo crystal and optional smaller tear fragments | Drop proportions, number of drops, depth, icy highlights |
| Shattered Glass | Real irregular polygon cuts with photo pixels moved with each piece | Seed, count, size, spread, tilt, rotation, bevel, shadow |
| Crystal Portrait | Polygonal gemstone cutout; layered beveled planes, edge reflections | Facet intensity, prism color, zoom, lighting, transparency |
| Freeform Shards | Select and arrange free-floating source fragments; alternate backgrounds | Piece movement, scale, rotation, layer order, shadow |

The prototype depicts a subset/simplified versions of these artistic effects, not final geometry, physically accurate refraction or the production 3D rendering engine. Native production templates must meet existing M4/M5 requirements and should be improved through real-phone visual QA.

## Visual direction (proposed, owner review)

- Premium dark glass studio: ink #080C16, panels #151C2A, text #F5F8FF, secondary text #A4B0C4.
- Ice cyan #8FE5FB and soft lilac #BCA4FF accents. Strong readable primary actions; use gradients only as restrained accents.
- Large uncluttered preview; controls below it with clear names/value readouts. Use 48dp minimum touch targets in native UI; TalkBack labels, focus order, dynamic type, and contrast checks.
- Keep photo recognizable. Realistic depth comes from glass rim highlights, layered shadows, specular reflections, prism tint, and perspective-like transforms. Do not promise a physical 3D simulation or real refraction before GPU/CPU prototypes are evaluated.
- Photo opacity 0–100% is independent from the background and glass intensity. Additional independent adjustment: shard spread, depth/tilt, rotation, glow, particles, blur, scale, focal point, and background colors.
- Retain before/after, Undo/Redo, and Reset. Store the segmentation decision, template and deterministic seed, source region, transforms, opacity, glass properties and background in the edit recipe.

## Native acceptance tests to add

1. Pick a portrait and an object; Next opens the popup rather than directly opening editor.
2. Off → Apply preserves the complete photo. On starts processing immediately; check transparency on a successful model result; Apply transfers the same alpha-masked subject.
3. Toggle On → Off mid-operation, cancel, repeat, switch image, simulate missing/corrupt model and failure: no stale result, no false success, no unrequested upload.
4. Check the same source grid at 0 and nonzero shard separation to prove each piece carries its own photo coordinates. Broken Apple, Broken Heart, and Moon pieces can be edited and restored.
5. At opacity 0/50/100%, glass, background and photo have the intended independent behavior. Verify undo and deterministic redraw/export.
6. Verify safe areas, aspect ratio, portrait/landscape, high-resolution export, accessible controls, low-memory mode and GPU failure fallback on Android.

## Approval gate

Owner should review navigation, templates and dark studio style first. No applicationId has been chosen and no native project scaffolding or release work is included in this design session. Existing MASTER_COMMAND requirements and milestones remain authoritative.
