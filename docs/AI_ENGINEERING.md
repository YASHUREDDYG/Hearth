# Hearth AI engineering workflow

Hearth uses two separate on-device roles so a generated change is never trusted by the same model that wrote it:

1. **Coding model** — Qwen2.5 Coder 1.5B LiteRT. It proposes a small unified diff and explains the intended change.
2. **Static policy gate** — `AiEngineeringReview` checks file roots, patch size, line length, generated artifacts, credentials, privilege escalation, arbitrary process execution, and unsafe download-to-shell patterns.
3. **Review model** — Qwen2.5 Coder 3B LiteRT. It is loaded on demand and returns JSON findings only. It cannot write files, execute commands, install an APK, or push Git.
4. **Build gate** — a trusted developer/CI runner applies an approved patch in an isolated checkout, runs Gradle compilation and tests, and publishes the fingerprint and test result.
5. **Human approval** — only after static review, independent review, and build/test success can an administrator decide whether to merge or release.

Models are downloaded only into `HEARTH/AI` and are verified against pinned byte counts and SHA-256 hashes. The reviewer is independent from the selected chat model and does not replace the active conversation model.

## Explicitly disabled

- unrestricted shell or arbitrary command text
- automatic root commands
- direct source self-replacement
- silent GitHub pushes
- unsigned or unverified webhook execution
- automatic APK installation

Webhook payloads must be verified with the configured HMAC-SHA256 signature before an external build service may consider them. Webhooks are triggers, not instructions; they never bypass the patch policy.

The `/api/ai/engineering/review` endpoint returns the patch fingerprint, static findings, reviewer result (when the 3B model is installed), and the next safe step. It never applies a patch.
