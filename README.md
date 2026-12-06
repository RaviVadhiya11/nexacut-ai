# NexaCut AI — PixelFire Studio

Native Android video editing starter, version 0.1.0. Source code, not a tested or signed APK. Build and device verification pending.

## Implemented in source
- Import one local video through Android's system file picker.
- ExoPlayer playback, trim range controls and selected segment preview.
- Original, 9:16, 16:9 or 1:1 framing with center crop on export.
- Remove original audio; H.264/AAC MP4 rendering via Media3 Transformer.
- Gallery save to Movies/NexaCut, then Android share sheet.
- Offline processing, dark Compose interface and error states.

## Build
JDK 17, Android SDK 35 and Gradle 8.11.1. No Gradle wrapper is bundled. Run gradle :app:assembleDebug :app:lintDebug or the Android debug build workflow in Actions. A successful run uploads a debug APK and unsigned release AAB. Application ID: com.pixelfire.nexacut (provisional). Min Android 10. Review Play requirements before release.

## Manual verification pending
Test portrait and landscape clips, muted audio, all aspect ratios, trim duration, export and share, unsupported files, low storage, large files and interrupted exports. Export is not a foreground service; keep app open. Preview does not show crop framing.

## Roadmap (not implemented)
1. Multiple clips, split/merge, undo/redo, saved projects and robust export lifecycle.
2. Photo/video maker, transitions, overlays, audio tracks and color filters.
3. Shorts maker with captions, smart reframing, highlight suggestions and beat sync.
4. AI enhancement/generative video, templates, 4K on supported hardware, billing and release signing.

No AI calls, ads, subscriptions, accounts or analytics included. No broad storage permission requested. Not Play Store ready.
