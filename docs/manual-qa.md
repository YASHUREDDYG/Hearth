# Hearth Manual QA Checklist

Use a physical Android device for device-specific checks. Hearth reports unavailable telemetry or service state when Android cannot provide it or the required runtime is absent.

## Android app

1. Install the debug APK, launch Hearth, and confirm the Home screen loads without a crash. Verify unavailable battery, temperature, memory, or storage values appear as `Unavailable` rather than fabricated numbers.
2. Start the Hearth server from the app. Confirm the app shows its current endpoint and temporary six-digit PIN. Stop the server and confirm the status changes to offline.
3. Open the endpoint from a second device on the same local network. Confirm the dashboard requests the PIN, accepts the current PIN, and opens after login. Reload `/api/status` without a token and confirm the server returns an authorization error without exposing the PIN.
4. In the dashboard diagnostic terminal, run `uptime` and confirm it returns device output. Try a shell operator such as `uptime; id` and confirm the request is rejected.
5. In the dashboard database view, create a collection and JSON document, reload the view, update the document, then delete it. Confirm the collection and document state match each action. Try a collection name containing `../` and confirm it is rejected.
6. In the app's Vault, create a local snapshot after adding a database record. Change or delete the record, restore the snapshot, and confirm the original record returns. Delete the snapshot and confirm it disappears from the list.
7. Check Spaces, AI, SSH, tunnel, Linux, and deployment views. They should show unavailable or empty state until a real runtime or provider is installed; no action should report a simulated successful start or install.
8. Enable battery protection only on a rooted test device. Confirm Hearth does not claim charging stopped unless a device-specific root command succeeds. Verify notification history labels locally recorded events as not delivered when no provider is configured.

## GitHub Pages site

1. Open `docs/index.html` at desktop width and a narrow mobile width. Confirm navigation, feature cards, FAQ controls, and links remain inside the viewport and are usable by keyboard and touch.
2. Follow the release link and confirm it opens the Hearth releases page. The site must not link to a missing APK file.
3. Review the feature list and FAQ. They should describe only current Hearth behavior and identify the services that are unavailable in this build.

## Automated checks

- `:app:testDebugUnitTest`
- `:app:assembleDebug`
- `:app:lintDebug`
- `node --check app/src/main/assets/dashboard/app.js`
- `python scripts/ui-diff-check.py`
