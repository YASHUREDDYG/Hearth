# Hearth UI Verification Notes

This document is a verification checklist, not a claim of measured performance or formal accessibility certification. No cold-start, memory-footprint, contrast-ratio, or TalkBack audit results are recorded in this repository.

## Layout and interaction checks

- Open each main Compose screen on a narrow phone and a larger device. Confirm text wraps, cards remain inside the viewport, and actions do not overlap system bars or navigation.
- Check light and dark themes, long labels, empty states, unavailable states, loading states, and error messages.
- Navigate with TalkBack and keyboard focus. Confirm buttons have meaningful labels, status changes are announced, and disabled/unavailable actions are clear.
- Use Android's accessibility scanner or equivalent tooling to check touch targets and color contrast before making compliance claims.
- Open the embedded dashboard at desktop and mobile widths. Check login, database CRUD, scrolling, theme changes, and unavailable service states.

## Build checks

Run the Android unit tests, debug APK build, and lint task listed in [Manual QA](manual-qa.md). These checks verify source-level behavior and static Android rules; they do not replace visual testing on physical hardware.
