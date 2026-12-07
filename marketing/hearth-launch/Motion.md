# Hearth Launch — Motion Specification

## Campaign

**Title:** Give your old phone a new home

**Format set:** 30s 16:9, 30s 9:16, 15s 9:16, 6s logo bumper, poster frame.

**Narrative:** Unused device → Hearth transformation → real proof → trust boundary → download CTA.

## Shot order

| ID | Time | Beat | Real source | Motion intent |
|---|---:|---|---|---|
| S01 | 0:00–0:03 | Quiet unused Android phone | Emulator/device capture | Slow push-in; generous paper negative space |
| S02 | 0:03–0:06 | Hearth mark appears | `docs/hearth-logo.svg` | Pillars and core assemble with restrained easing |
| S03 | 0:06–0:10 | Home screen becomes a local server | `app/src/main/java/app/hearth/ui/screens/home/` | Phone parallax; server status resolves |
| S04 | 0:10–0:14 | Dashboard unlock | `app/src/main/assets/dashboard/index.html` | PIN field focus; short UI zoom |
| S05 | 0:14–0:18 | Live device status | Dashboard capture | Cards reveal one at a time; no fake values |
| S06 | 0:18–0:22 | Local data and service controls | Dashboard/app capture | Horizontal camera move across verified controls |
| S07 | 0:22–0:26 | Local AI in `HEARTH/AI` | AI screen + dashboard | Model folder and AI screen crossfade |
| S08 | 0:26–0:30 | Trust boundary and CTA | Logo + real Pages URL | Calm lockup; hold CTA for 2.5s |

## Sound

Warm low-volume pulse, subtle interface confirmations, voice above music, duck music beneath narration, and normalize final output for social platforms. Do not use copyrighted music.

## Review gates

1. Verify every UI frame against the repository.
2. Approve storyboard before rendering.
3. Review contact sheets at 16:9 and 9:16.
4. Check captions, safe areas, logo transparency, claims, and final CTA.
