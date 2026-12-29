# Randi Android — feature and integration status

The product target is an Android-only client with an online backend, based on the supplied Decepticon workspace concepts. The public Decepticon release is a Docker Compose CLI stack; it does not ship a mobile client. This repository is an independent Android client and backend adapter, not an official Decepticon mobile release.

## Mobile workspace modules

- Workspace dashboard and navigation
- OPPLAN / operation planning
- Specialist roster
- Engagement records and authorization scope
- Terminal workspace shell
- Findings and evidence
- Executive summary and technical report
- Online API connection settings with Android Keystore token encryption
- Master AI chat API (server-side provider key; no provider key embedded in APK)

## Backend API implemented in this repository

- Health check
- Token-protected workspace metrics
- Engagement creation and listing
- Explicit owner-approval gate with expiry
- Operation plan draft storage
- Specialist roster endpoint
- Evidence-backed findings storage
- Audit event log
- Evidence-backed report summary
- Optional Decepticon health endpoint adapter

## Not yet complete / requires deployment or external credentials

- Hosted production backend and persistent database provisioning
- Secure token provisioning and Android encrypted token storage
- Decepticon runtime deployment and authenticated API integration
- Actual specialist-agent orchestration and streaming
- AI model provider secret must still be configured in the hosted backend
- Interactive remote terminal with strict command allow-list and isolated execution
- Real asset discovery and safe validation adapters
- Report PDF export, evidence attachments and retention controls
- Push notifications, voice input, biometric lock and backup/restore
- End-to-end tests on physical Android devices
- Signed release APK and update channel

## Security model

All assessments must be limited to assets with explicit written authorization. Engagements require a defined owner, scope, rules of engagement and expiry. Draft plans do not execute commands. Findings must be evidence-backed. The Android app must never contain model-provider API keys; provider credentials belong in backend secret storage.

## Deployment note

The Render Blueprint provisions a paid Starter web service and a paid PostgreSQL database. Do not deploy it until the account owner has reviewed the current price and explicitly approved the spend. No cloud resource has been created by committing this file.
