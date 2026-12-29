# CIPHERX MASTER Feature Acceptance Matrix

Status reflects the repository at the time of this commit. "Build verified" means the relevant CI build completed; it does not mean the feature was tested on a physical phone or against a live production service.

| Area | Current state | Acceptance status |
|---|---|---|
| Android Compose shell | Implemented | Build verified |
| App branding | CIPHERX MASTER | Build verified |
| Backend HTTPS settings | Implemented; requires deployed URL and token | Code/build only |
| Encrypted API token storage | Android Keystore-backed vault | Code/build only |
| Workspace metrics | Backend endpoint + UI refresh | CI only |
| Master AI chat | OpenAI-compatible backend route; requires server-side API key | Not live-verified |
| Engagement records | Create/list/approve with expiry checks | Backend tests passed |
| Operation plans | Draft-only; approved and unexpired engagement required | Backend tests passed |
| Findings | Evidence-backed records; approved engagement required | Backend tests passed |
| Audit log | Backend event records + UI refresh | CI only |
| Specialist roster | Static list of 17 role names, including Reverse Engineering Analyst | Not autonomous orchestration; reverse-engineering analysis pipeline is not implemented |
| Reports | Evidence summary data endpoint and UI view | PDF export absent |
| Engine health check | Optional external /health probe | Not connected/verified |
| Remote terminal | Disabled | Not implemented |
| CCTV | Absent | Not implemented |
| Wi-Fi/network lab | Absent | Not implemented |
| Voice / Marathi / Hindi | Absent | Not implemented |
| Dynamic agent creation | Absent | Not implemented |
| Multi-provider routing/fallback | Absent | Not implemented |
| Image/document generation and ingestion | Absent | Not implemented |
| Physical-device install test | Not performed | Not verified |
| Live deployed backend E2E test | Not performed | Not verified |
| Production-signed release APK | Not produced | Not implemented |

## Verified CI evidence

- Android Debug APK workflow completed successfully for commit `d1cda8cc470625c326eff05362f27cf11d9a9b39`.
- Backend API Tests workflow completed successfully for the merged authorization-gate changes.
- The APK is a debug artifact. The artifact is not a production release or evidence of physical-device testing.

## Release blockers

A production acceptance release requires implementation and tests for the rows marked "Not implemented", followed by physical-device testing and live backend end-to-end validation. Hardware-backed CCTV validation additionally requires a real camera stream/device and authorized credentials. Do not advertise these capabilities as available until they pass their respective tests.
