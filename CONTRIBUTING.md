# Contributing to Hearth

Thank you for your interest in contributing to **Hearth**! We welcome contributions from developers of all skill levels.

## Code of Conduct

Please treat all community members with respect, kindness, and professionalism.

## Getting Started

1. **Request access**: Forks, mirrors, and public copies are not permitted under the Hearth Private Source License. Contact the copyright holder for written contribution permission.
2. **Clone Locally** (only after permission):
   ```bash
   git clone https://github.com/yashwanth4545/Hearth.git
   cd Hearth
   ```
3. **Open in Android Studio**: Open the root directory in Android Studio (Ladybug or newer recommended).
4. **Build the Project**:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```

## Development Guidelines

### 1. Architectural Standards
Hearth follows **Clean Architecture** and a **7-module Android Gradle Plugin (AGP)** layout:
- `:app`: Entry point, navigation, and dependency injection root (Hilt).
- `:ui`: Design system, Material 3 Expressive components, custom AGSL liquid shaders.
- `:dashboard-api`: Widget data contracts, state interfaces, and domain providers.
- `:server`: Ktor embedded web server engine and web dashboard endpoints.
- `:cluster`: P2P node discovery (NSD) and inter-device synchronization engine.
- `:ai`: Local rule execution engine, thermal & ambient sensor automation.
- `:core`: Shared utilities, Room database, and DataStore preferences.

### 2. UI & Design Guidelines
- **100% Jetpack Compose**: No XML layouts allowed in `res/layout`. All UI must be written in declarative Jetpack Compose.
- **Material 3 Expressive**: Dynamic color, expressive motion transitions, and high-contrast accessibility.
- **Touch Targets & Accessibility**: Ensure interactive controls have a minimum touch target size of **48dp** and proper `contentDescription` for TalkBack.

### 3. Compliance Verification
Before submitting a Pull Request, run the local compliance verification script:
```bash
python scripts/ui-diff-check.py
```
This ensures no legacy layout XMLs remain and all naming policies are respected.

### 4. Submitting a Pull Request
- Create a clear, descriptive feature branch: `feature/liquid-card-effect` or `fix/ktor-port-conflict`.
- Ensure all unit tests pass: `./gradlew testDebugUnitTest`.
- Do not push to a fork or mirror. Submit a Pull Request only from an authorized branch in the official repository.

Thank you for helping give old Android phones a new home!
