# Hearth v4

Hearth v4 improves the on-device AI experience and makes capability status clearer.

## AI

- Added Qwen2.5 1.5B Instruct as an optional local model in `HEARTH/AI`.
- Added conversational context for follow-up questions.
- Added streamed local responses so text appears while the model is working.
- Improved question routing so normal questions, writing requests, and explanations reach the model instead of being mistaken for Hearth commands.
- Web lookup now runs only for explicit current-information or web-search requests and excludes private Hearth context.
- Model downloads now validate HTTP responses, resume safely, enforce the expected size, and report actionable verification errors.

## Root and diagnostics

- Root detection now requires an executable `su` installation.
- Root controls clearly report when the phone is not rooted or access was not granted.
- The diagnostic command allowlist remains active in both standard and root modes.

## Spaces

- Active Spaces now reflects live Hearth server, SSH, Alpine, and tunnel state.
- Server toggles refresh after the Android service finishes starting or stopping.
- Capabilities that require an unavailable runtime are shown as unavailable instead of appearing clickable.
- Space status cards now show the actual port or the reason a runtime cannot start.

## Verification

- Debug APK built successfully.
- Android unit tests passed.
- APK is available in this release as `Hearth-v4-debug.apk`.

Root access still depends on the phone itself having a supported root manager. Hearth cannot root a stock device from inside the app.
