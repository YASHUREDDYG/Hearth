# Hearth Launch Creative Brief

## Repository audit

The Hearth source of truth is the current checkout at `C:\Users\gudib\AndroidStudioProjects\Hearth`. The approved public site is `https://yashureddyg.github.io/Hearth/`; the current download CTA points to the v3 release APK.

Implemented surfaces used by this campaign:

- Android Home, AI, settings, terminal, services, and telemetry screens under `app/src/main/java/`.
- Embedded dashboard, login, service status, database, diagnostics, and AI sections under `app/src/main/assets/dashboard/`.
- Public Pages landing page and light visual system under `docs/`.
- Transparent logo assets at `docs/hearth-logo.svg`, dashboard assets, and Android drawable resources.

## Recommended hook

**“That old Android phone still has a job.”**

This is specific, human, and truthful. It creates curiosity without claiming that Hearth replaces a full cloud platform.

## Three hook options

1. That old Android phone still has a job.
2. Give your old phone a new home.
3. Your local server can start with the phone you already own.

## Audience

Developers, privacy-conscious users, homelab beginners, Android power users, and families with a spare phone.

## Visual direction

Warm paper background, soft graphite UI, coral and amber accents, editorial type, real Hearth screens, transparent symbol reveal, and quiet camera movement. No dark theme, black logo tile, fake screens, or neon hacker imagery.

## Audio direction

Calm modern pulse, subtle tactile interface sounds, concise English narration, accurate captions, and a clean two-second end-card hold.

## Selected production stack

- `usago007/smart-storyboard`: structured ad brief and shot planning.
- `nexu-io/openmotion`: Brand Kit, Motion.md, references, and editable project.
- `legostin/smashcut`: storyboard-first scene production and review gates.
- `ashrafchowdury/programatic-demo`: real browser/dashboard flow capture.
- `getopenscreen/openscreen`: polished manual/emulator capture when needed.
- `remotion-dev/remotion`: deterministic multi-format rendering.
- `givemotion/givemotion`: code-driven title cards, logo reveal, and poster frame.

## Approval checkpoint

Do not render until `storyboard.md` is approved. Every scene must list a real repository source or an explicitly supplied capture.
