# Glass FX Wallpaper Maker

Native Android work in progress. Application ID `Com.awasigogera.glassfxwallpapermaker` preserves the owner's capitalization.

## Build

Install JDK 17, Android SDK platform 36 and Gradle 8.11.1. Set ANDROID_HOME or sdk.dir in local.properties. From the repository root run:

```sh
gradle testDebugUnitTest assembleDebug
```

The debug APK output path is app/build/outputs/apk/debug/app-debug.apk. Successful Android debug workflow runs upload GlassFX-debug. No release signing keys are stored here.

## Try on Android 10 or newer

Choose a photo, select Next, leave removal Off or choose On for a person, then Apply. Try Broken Apple, Moon or Shattered. After background removal, Fit is selected to contain the isolated subject in the shape. Use Fill to crop into the silhouette, or select Zoom and Focus X/Y in Tools to reposition. Select a template and adjustment from the menus. Sliders update the preview after a short delay; release commits one undo step. Save & share writes a PNG to Pictures/GlassFX before opening the chooser. Home, Lock and Both change system wallpaper immediately from the export preview.

## QA before release

- Test picker cancellation, revoked access, malformed images, EXIF and large panoramas.
- Test airplane mode on a fresh install, person detection and no-person errors. Inspect merged permissions and SDK network behavior before making privacy claims.
- Use a numbered grid to verify shard mapping, seed history and before/after. Compare saved pixels against preview including hair boundaries and landscape rotations.
- Check memory and rendering time on a low-memory phone. Confirm wallpaper cropping and failure messages on multiple launchers.
- Test TalkBack, font scaling, narrow screens and rotation during export.

See [progress](PROGRESS.md) for current limitations and [master command](MASTER_COMMAND.md) for the full requirements.
