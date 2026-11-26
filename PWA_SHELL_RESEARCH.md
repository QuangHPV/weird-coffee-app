# Android PWA launch screen and bottom gap

Research: 22 October 2026. Application code unchanged during this investigation.

## Findings in Another Cup

- `mobile/public/manifest.webmanifest` uses `display: standalone`, correct relative
  start/scope URLs, and 192/512 PNG icons. `viewport-fit=cover` is already present
  in `mobile/index.html`; adding it again would not address the problem.
- There is no dedicated maskable icon. Both PNG icons are opaque RGB images;
  the logo is baked onto a square cream background. `public/icon.svg` explicitly
  paints `#EFE7DA`, whereas the manifest's launch background is `#f7f3ed`.
  The colors do not blend. The manifest's default theme color is dark `#17120f`;
  HTML already declares separate light and dark theme-color metadata.
- The bottom navigation uses dynamic `padding-bottom: calc(5px +
  env(safe-area-inset-bottom))` on a fixed element. Chrome explicitly documents
  this padding pattern as causing layout work during inset changes and preventing
  the browser's bottom chin from retracting. This is a concrete candidate, not a
  confirmed diagnosis of the user's installed-device gap.
- `main` also reserves a fixed 110px bottom padding, while the zero-inset mobile
  navigation is about 67px tall. That can leave trailing space above the app nav;
  it does not explain a native strip below the app. `body` still uses `100vh`.

## Launch splash: what can be controlled

Android 12+ shows a system splash when the process starts or an Activity must be
created. A warm Activity launch can therefore show it even when the browser
process is already running. A true hot resume does not show this splash.
There is no standard PWA manifest member that disables the system launch window.
Web code cannot remove an OS-owned window with CSS or JavaScript.

Android generates PWA branding from manifest icons and colors. Provide a separate,
properly padded maskable icon with an opaque background and the important artwork
inside the central safe circle (radius 40% of the canvas). Merely labelling the
current artwork maskable risks cropping it. Align the icon background, launch
background and first painted surface to reduce the visible square and transition.
Do not introduce another timed web splash over the native one.

A Chrome-logo splash could mean the Chrome host Activity or a browser shortcut is
being launched. It does not prove the app's assets or account data are loading
slowly. Check the installed package in `about://webapks` and Android App Info before
claiming that this is a WebAPK branding failure.

## Bottom gap: recommended investigation and implementation

1. Identify the region: Android system navigation/gesture bar, Chrome's chin, or
   trailing document padding. Record phone, Android, Chrome, display mode,
   viewport dimensions, safe-area values and nav bounding rectangle. A desktop
   mobile viewport does not reproduce these native regions.
2. Keep standalone mode and the existing cover opt-in. Use Chrome's recommended
   maximum-safe-inset plus bottom-offset approach for a fixed navigation bar,
   rather than changing its padding with the dynamic inset. Support older browsers
   with a carefully tested fallback and extend the background under the gesture
   area while keeping controls above it. Never reserve the same inset twice.
3. Derive content clearance from the real navigation dimensions and safe area,
   rather than maintaining a separate hard-coded 110px reserve. Evaluate `100dvh`
   for minimum page height, with `100vh` fallback, after measuring the actual gap.
4. Check light/dark mode, three-button/gesture navigation, portrait/landscape,
   scrolling and keyboard open/close, in both an ordinary tab and an installed app.
   Fullscreen mode is a different product behavior, not a reliable gap workaround.

## Deployment and installed metadata

Website releases and installed Android metadata have separate update lifecycles.
Our ten-second release checks cannot force Chrome to rebuild an installed WebAPK.
Keep the manifest URL and identity stable. An explicit ID should resolve to the
current start URL if added, to preserve existing identity. Avoid per-build query
strings in start_url, dynamically personalized manifests and undocumented splash
metadata.

Chrome documents roughly daily manifest checks and additional conditions for
WebAPK replacement. Developers should inspect/force a check through
`about://webapks` when validating icon/color changes, then compare a fresh install
with an existing install. Do not require users to clear their data as a routine
update mechanism. Review service-worker handling of `manifest.webmanifest`
separately from immutable application bundles, so stale metadata is not pinned
unnecessarily. Keep immutable icon filenames versioned when artwork changes.

No Android device/emulator was connected during the investigation. A screenshot
and device versions were requested; the exact native gap remains unconfirmed.

## Primary sources

- Android system launch lifecycle and splash mechanics:
  https://developer.android.com/develop/ui/views/launch/splash-screen
- PWA metadata and generated Android splash:
  https://web.dev/learn/pwa/web-app-manifest
- Maskable icon safe area and separate icon purposes:
  https://web.dev/articles/maskable-icon
- Chrome edge-to-edge, bottom chin and fixed-element inset guidance:
  https://developer.chrome.com/docs/css-ui/edge-to-edge
- Installed WebAPK identity and storage:
  https://web.dev/articles/webapks
- Manifest/WebAPK update lifecycle and developer diagnostics:
  https://web.dev/articles/manifest-updates


## Implemented after the supplied screenshot

The screenshot shows Android's gesture handle inside the light native strip.
The user explicitly required removing the reserved space, so the implementation
now requests fullscreen (including removal of the top status bar), rather than
retaining standalone mode. Existing standalone Android installs get a deliberate
fullscreen action until their installed metadata updates. Native API verification
on an Android 15 emulator expanded the viewport and nav bottom from 828px to the
full 960px screen height and removed the system gesture strip. The fixture used
fake local account data; a newly minted WebAPK and the physical user phone were
not part of this measurement.

Commit `ba414d1` also applies constant/max-inset nav geometry, derived content
clearance, dynamic viewport height, keyboard resize behavior, adaptive/general
icons, fresh manifest delivery and removal of the extra timed mobile intro.
See `mobile/TESTING.md` for coverage and metadata rollout details.
