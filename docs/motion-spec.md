# Hearth Motion Specification

## 1. Morphing Blob Nav Indicator
An active state indicator in the bottom navigation that morphs fluidly between shapes (e.g., from a pill to a rounded rectangle) when transitioning between tabs, using spring physics.

## 2. Liquid-fill Gauges
Used for metrics like battery or storage. A Canvas-drawn animated sine wave that fills up a circle or pill boundary based on a percentage, undulating to simulate liquid.

## 3. Shared-element Transitions
When tapping a card (e.g., a device detail), the card expands into the full screen detail view, seamlessly transferring the image and title.

## 4. Spring Physics
All layout animations, expansions, and state changes utilize Compose's `spring` animation spec (e.g., `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)`) rather than linear or cubic-bezier easing, creating a physical, grounded feel.

## 5. Droplet Ripple
A subtle, fluid ripple effect applied to interactive elements. It uses the Accent/Primary color and moves slightly slower than the default Material ripple, resembling a droplet hitting a surface.

## 6. Skeleton Shimmer
A warm, inviting loading state that animates a gradient from `#E6E3D8` to `#FAF9F5`. It avoids stark grey tones, keeping the app feeling alive even while loading.

## 7. Haptic Ticks
Micro-interactions (like completing a liquid fill, snapping a slider, or pressing a primary button) are accompanied by subtle haptic feedback, grounding the digital UI with a physical sensation.
