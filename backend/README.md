# CIPHERX MASTER API

## Local verification

From this directory:

```powershell
py -3.12 -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
$env:RANDI_API_TOKEN = "local-development-token"
pytest -q
uvicorn main:app --reload --host 127.0.0.1 --port 8000
```

Set `RANDI_API_TOKEN` and any provider credentials in the deployment platform's secret manager. Never commit real tokens or API keys.

## API behavior

- `GET /health` is a public process/database health check.
- All `/v1/*` endpoints require `Authorization: Bearer <RANDI_API_TOKEN>`.
- Engagement approval is an operator attestation gate, not independent proof of legal authorization.
- Findings and operation-plan drafts require an approved, unexpired engagement.
- Operation plans are records only; this API does not execute commands.
- Chat requires a server-side `OPENAI_API_KEY`.
