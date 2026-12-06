# NexaCut AI — PixelFire Studio

Native Android video editing starter, version 0.4.0. Source code, not a tested or signed APK. Build and device verification pending.

## Implemented in source
- Import one local video or up to 20 clips through Android's system file picker.
- Video Maker: reorder selected clips, preview the playlist and concatenate to one HD MP4 using a shared 9:16, 16:9 or 1:1 canvas. Multi-clip device export not yet verified.
- ExoPlayer playback, trim range controls and selected segment preview.
- Original, 9:16, 16:9 or 1:1 framing with center crop on export.
- Remove original audio; H.264/AAC MP4 rendering via Media3 Transformer.
- Gallery save to Movies/NexaCut, then Android share sheet.
- Offline processing, dark Compose interface and error states.

- Creative editing: rotation, horizontal mirror, color presets, brightness and contrast applied on export.
- Single-clip speed adjustment 0.5x–2x with playback preview and audio/video export speed effects. Device A/V sync verification pending.
- Visual filters and rotation are export-only; multi-clip speed adjustment not implemented.

- Photo Maker: up to 20 JPEG, PNG or WebP stills, reorder, 2/3/5/8/10 seconds per image, playlist preview and silent 30 fps slideshow MP4 export.
- Fixed canvas export: 480/720/1080/1440/2160 pixels on the short side (square uses equal sides); source resolution for Original. 4K UHD corresponds to 3840x2160 or 2160x3840; hardware limits apply. No AI upscaling.
- Photo playback/export and all resolution presets require device verification.

## Build
JDK 17, Android SDK 35 and Gradle 8.11.1. No Gradle wrapper is bundled. Run gradle :app:assembleDebug :app:lintDebug or the Android debug build workflow in Actions. A successful run uploads a debug APK and unsigned release AAB. Application ID: com.pixelfire.nexacut (provisional). Min Android 10. Review Play requirements before release.

## Manual verification pending
Test portrait and landscape clips, muted audio, all aspect ratios, trim duration, export and share, unsupported files, low storage, large files and interrupted exports. Export is not a foreground service; keep app open. Preview does not show crop framing.

## Roadmap (not implemented)
1. Split, per-clip trimming, undo/redo, saved projects and robust export lifecycle.
2. Music, transitions, overlays, audio tracks and color filters.
3. Shorts maker with captions, smart reframing, highlight suggestions and beat sync.
4. AI enhancement/generative video, templates, 4K on supported hardware, billing and release signing.

No AI calls, ads, subscriptions, accounts or analytics included. No broad storage permission requested. Not Play Store ready.
