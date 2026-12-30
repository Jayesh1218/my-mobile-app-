import importlib
import os
from datetime import datetime, timedelta, timezone

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine, text
from sqlalchemy.pool import StaticPool

import main as api


@pytest.fixture()
def client(monkeypatch):
    engine = create_engine(
        "sqlite://",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )
    with engine.begin() as conn:
        conn.execute(text("""CREATE TABLE engagements (
            id TEXT PRIMARY KEY, name TEXT NOT NULL, owner TEXT NOT NULL,
            scope TEXT NOT NULL, rules TEXT NOT NULL, expires_at TEXT NOT NULL,
            approved INTEGER NOT NULL DEFAULT 0, created_at TEXT NOT NULL
        )"""))
        conn.execute(text("""CREATE TABLE audit_events (
            id TEXT PRIMARY KEY, event TEXT NOT NULL, actor TEXT NOT NULL,
            detail TEXT NOT NULL, created_at TEXT NOT NULL
        )"""))
        conn.execute(text("""CREATE TABLE findings (
            id TEXT PRIMARY KEY, engagement_id TEXT NOT NULL, title TEXT NOT NULL,
            severity TEXT NOT NULL, status TEXT NOT NULL, evidence TEXT NOT NULL,
            created_at TEXT NOT NULL
        )"""))
        conn.execute(text("""CREATE TABLE operation_plans (
            id TEXT PRIMARY KEY, engagement_id TEXT NOT NULL, objective TEXT NOT NULL,
            steps TEXT NOT NULL, status TEXT NOT NULL, created_at TEXT NOT NULL
        )"""))
    monkeypatch.setattr(api, "engine", engine)
    monkeypatch.setattr(api, "API_TOKEN", "test-secret")
    with TestClient(api.app) as test_client:
        yield test_client
    engine.dispose()


def auth():
    return {"Authorization": "Bearer test-secret"}


def create_engagement(client, expiry=None):
    return client.post(
        "/v1/engagements",
        headers=auth(),
        json={
            "name": "Authorized review",
            "owner": "System Owner",
            "scope": "https://example.test",
            "rules": "Read-only checks only",
            "expires_at": expiry or (datetime.now(timezone.utc) + timedelta(days=2)).isoformat(),
        },
    )


def approve(client, engagement_id):
    return client.post(
        f"/v1/engagements/{engagement_id}/approve",
        headers=auth(),
        json={"owner_confirmation": "I AM THE SYSTEM OWNER"},
    )


def test_health_is_public_and_database_is_reachable(client):
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_protected_workspace_rejects_missing_or_wrong_token(client):
    assert client.get("/v1/workspace").status_code == 401
    assert client.get("/v1/workspace", headers={"Authorization": "Bearer wrong"}).status_code == 401
    assert client.get("/v1/workspace", headers=auth()).status_code == 200


def test_engagement_requires_owner_confirmation_and_timezone(client):
    created = create_engagement(client)
    assert created.status_code == 200
    ident = created.json()["id"]
    bad = client.post(
        f"/v1/engagements/{ident}/approve",
        headers=auth(),
        json={"owner_confirmation": "I approve"},
    )
    assert bad.status_code == 400
    assert approve(client, ident).status_code == 200

    naive = create_engagement(client, "2030-01-01T00:00:00")
    assert naive.status_code == 200
    assert approve(client, naive.json()["id"]).status_code == 422


def test_expired_engagement_cannot_be_approved(client):
    expired = (datetime.now(timezone.utc) - timedelta(days=1)).isoformat()
    created = create_engagement(client, expired)
    assert created.status_code == 200
    assert approve(client, created.json()["id"]).status_code == 400


def test_findings_require_approved_unexpired_engagement(client):
    created = create_engagement(client)
    ident = created.json()["id"]
    payload = {"title": "Missing security header", "severity": "low", "evidence": "Observed response header absence."}
    assert client.post(f"/v1/engagements/{ident}/findings", headers=auth(), json=payload).status_code == 403
    assert approve(client, ident).status_code == 200
    assert client.post(f"/v1/engagements/{ident}/findings", headers=auth(), json=payload).status_code == 200
    assert len(client.get("/v1/findings", headers=auth()).json()) == 1


def test_operation_plan_is_draft_only_and_requires_approval(client):
    ident = create_engagement(client).json()["id"]
    payload = {"objective": "Review TLS configuration", "steps": "1. Inspect certificate. 2. Record evidence."}
    assert client.post(f"/v1/engagements/{ident}/plans", headers=auth(), json=payload).status_code == 403
    assert approve(client, ident).status_code == 200
    response = client.post(f"/v1/engagements/{ident}/plans", headers=auth(), json=payload)
    assert response.status_code == 200
    assert response.json()["status"] == "draft"
    assert response.json()["execution_enabled"] is False


def test_roster_reports_static_non_autonomous_roles(client):
    response = client.get("/v1/agents", headers=auth())
    assert response.status_code == 200
    assert len(response.json()) == 17
    assert all(item["status"] == "standby" and item["requires_approval"] for item in response.json())


def test_audit_and_report_summary_reflect_recorded_evidence_only(client):
    ident = create_engagement(client).json()["id"]
    assert approve(client, ident).status_code == 200
    finding = {"title": "Observed issue", "severity": "medium", "evidence": "Verified by captured response."}
    assert client.post(f"/v1/engagements/{ident}/findings", headers=auth(), json=finding).status_code == 200
    summary = client.get("/v1/reports/summary", headers=auth())
    assert summary.status_code == 200
    assert summary.json()["findings_total"] == 1
    assert summary.json()["findings_open"] == 1
    assert "no synthetic findings" in summary.json()["note"].lower()
    events = client.get("/v1/audit", headers=auth())
    assert events.status_code == 200
    assert len(events.json()) >= 3
