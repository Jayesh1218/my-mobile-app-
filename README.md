# रंडी — Android Security Workspace

An Android-native security operations client inspired by the Decepticon workspace concepts supplied by the project owner. This is an independent client/backend project, not an official Decepticon mobile app.

## Android modules
- Workspace dashboard and Master AI chat
- OPPLAN draft creation and retrieval
- Engagement creation, listing and owner-approval gate
- Specialist roster
- Findings and audit log
- Executive/technical report data views
- Isolated engine health check
- HTTPS API settings with Android Keystore-encrypted access token

## Backend
FastAPI service in `backend/` with PostgreSQL support:
- Token-protected workspace, engagement, plan, findings, agent, report and audit APIs
- Explicit engagement expiry and approval checks
- Master AI chat through an OpenAI-compatible endpoint; provider credentials stay on the server
- Optional Decepticon health endpoint probe

## Required deployment configuration
Set `RANDI_API_TOKEN`, `DATABASE_URL`, and `OPENAI_API_KEY` as backend secrets. Optional model settings: `OPENAI_BASE_URL` and `OPENAI_MODEL`. Do not place provider keys in the Android app.

The committed Render Blueprint currently provisions paid compute and PostgreSQL resources. Review current prices and approve costs before applying it. No cloud services have been provisioned by this repository.

## Build
GitHub Actions builds a debug APK and uploads it as the `randi-debug-apk` artifact after a successful run. Open the Actions tab to see the build and download the artifact.

## Important limitations
The Decepticon OSS release is a Docker Compose CLI stack and has no released mobile app. This repository does not yet deploy or execute the Decepticon engine. Real specialist orchestration, sandboxed command execution, asset discovery, PDF export, push notifications, voice input, and physical-device testing remain future integration work.

Only assess assets with explicit written authorization. Draft plans do not execute commands. Findings must be evidence-backed.
