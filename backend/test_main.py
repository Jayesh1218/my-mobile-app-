import os
import tempfile
import unittest
from pathlib import Path

db_file = tempfile.NamedTemporaryFile(suffix=".db", delete=False)
db_file.close()
os.environ["DATABASE_URL"] = "sqlite:///" + db_file.name
os.environ["RANDI_API_TOKEN"] = "test-token"

from fastapi.testclient import TestClient
from main import app, engine

client = TestClient(app)
AUTH = {"Authorization": "Bearer test-token"}

class ApiTests(unittest.TestCase):
    def test_health_is_public(self):
        response = client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["status"], "ok")

    def test_workspace_requires_token(self):
        self.assertEqual(client.get("/v1/workspace").status_code, 401)
        self.assertEqual(client.get("/v1/workspace", headers=AUTH).status_code, 200)

    def test_agent_roster_requires_token(self):
        response = client.get("/v1/agents", headers=AUTH)
        self.assertEqual(response.status_code, 200)
        self.assertEqual(len(response.json()), 17)
        self.assertIn("Reverse Engineering Analyst", [agent["name"] for agent in response.json()])

    def test_chat_reports_missing_provider_configuration(self):
        response = client.post("/v1/chat", json={"message": "Explain HTTPS"}, headers=AUTH)
        self.assertEqual(response.status_code, 503)

    def test_engagement_requires_owner_approval(self):
        payload = {
            "name": "Authorized lab",
            "owner": "Test owner",
            "scope": "10.0.0.10/32",
            "rules": "Read-only discovery and safe validation only",
            "expires_at": "2030-01-01T00:00:00+00:00"
        }
        created = client.post("/v1/engagements", json=payload, headers=AUTH)
        self.assertEqual(created.status_code, 200)
        engagement_id = created.json()["id"]
        denied = client.post(
            f"/v1/engagements/{engagement_id}/findings",
            json={"title": "Test", "severity": "low", "evidence": "Verified test evidence"},
            headers=AUTH
        )
        self.assertEqual(denied.status_code, 403)
        approved = client.post(
            f"/v1/engagements/{engagement_id}/approve",
            json={"owner_confirmation": "I AM THE SYSTEM OWNER and authorize this lab"},
            headers=AUTH
        )
        self.assertEqual(approved.status_code, 200)
        allowed = client.post(
            f"/v1/engagements/{engagement_id}/findings",
            json={"title": "Test finding", "severity": "low", "evidence": "Verified test evidence"},
            headers=AUTH
        )
        self.assertEqual(allowed.status_code, 200)

    def test_operation_plan_requires_approved_engagement(self):
        payload = {
            "name": "Pending lab",
            "owner": "Test owner",
            "scope": "192.0.2.10/32",
            "rules": "Read-only validation only",
            "expires_at": "2030-01-01T00:00:00+00:00"
        }
        created = client.post("/v1/engagements", json=payload, headers=AUTH)
        self.assertEqual(created.status_code, 200)
        engagement_id = created.json()["id"]
        response = client.post(
            f"/v1/engagements/{engagement_id}/plans",
            json={"objective": "Review authorized exposure", "steps": "1. Check approved scope only."},
            headers=AUTH
        )
        self.assertEqual(response.status_code, 403)

    def test_operation_plan_rejects_expired_approval(self):
        payload = {
            "name": "Expired lab",
            "owner": "Test owner",
            "scope": "192.0.2.11/32",
            "rules": "Read-only validation only",
            "expires_at": "2020-01-01T00:00:00+00:00"
        }
        created = client.post("/v1/engagements", json=payload, headers=AUTH)
        self.assertEqual(created.status_code, 200)
        engagement_id = created.json()["id"]
        approved = client.post(
            f"/v1/engagements/{engagement_id}/approve",
            json={"owner_confirmation": "I AM THE SYSTEM OWNER and authorize this lab"},
            headers=AUTH
        )
        self.assertEqual(approved.status_code, 400)
        response = client.post(
            f"/v1/engagements/{engagement_id}/plans",
            json={"objective": "Review authorized exposure", "steps": "1. Check approved scope only."},
            headers=AUTH
        )
        self.assertEqual(response.status_code, 403)

    def test_findings_reject_expired_approval(self):
        payload = {
            "name": "Expired findings lab",
            "owner": "Test owner",
            "scope": "192.0.2.12/32",
            "rules": "Read-only validation only",
            "expires_at": "2030-01-01T00:00:00+00:00"
        }
        created = client.post("/v1/engagements", json=payload, headers=AUTH)
        self.assertEqual(created.status_code, 200)
        engagement_id = created.json()["id"]
        approved = client.post(
            f"/v1/engagements/{engagement_id}/approve",
            json={"owner_confirmation": "I AM THE SYSTEM OWNER and authorize this lab"},
            headers=AUTH
        )
        self.assertEqual(approved.status_code, 200)
        with engine.begin() as conn:
            from sqlalchemy import text
            conn.execute(
                text("UPDATE engagements SET expires_at=:expiry WHERE id=:id"),
                {"expiry": "2020-01-01T00:00:00+00:00", "id": engagement_id}
            )
        denied = client.post(
            f"/v1/engagements/{engagement_id}/findings",
            json={"title": "Expired authorization test", "severity": "low",
                  "evidence": "Evidence must not be accepted after expiry"},
            headers=AUTH
        )
        self.assertEqual(denied.status_code, 403)


    def test_approval_rejects_malformed_expiry_without_server_error(self):
        payload = {
            "name": "Malformed expiry lab",
            "owner": "Test owner",
            "scope": "192.0.2.13/32",
            "rules": "Read-only validation only",
            "expires_at": "not-a-date"
        }
        created = client.post("/v1/engagements", json=payload, headers=AUTH)
        self.assertEqual(created.status_code, 200)
        response = client.post(
            f"/v1/engagements/{created.json()['id']}/approve",
            json={"owner_confirmation": "I AM THE SYSTEM OWNER and authorize this lab"},
            headers=AUTH
        )
        self.assertEqual(response.status_code, 422)
        self.assertEqual(response.json()["detail"], "Engagement expiry is invalid")

if __name__ == "__main__":
    unittest.main()
