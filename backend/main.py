import os
import secrets
from datetime import datetime, timezone
from typing import Optional
from uuid import uuid4

import httpx
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy import create_engine, text

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./randi.db")
if DATABASE_URL.startswith("postgres://"):
    DATABASE_URL = DATABASE_URL.replace("postgres://", "postgresql+psycopg://", 1)
elif DATABASE_URL.startswith("postgresql://"):
    DATABASE_URL = DATABASE_URL.replace("postgresql://", "postgresql+psycopg://", 1)
connect_args = {"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {}
engine = create_engine(DATABASE_URL, connect_args=connect_args, pool_pre_ping=True)
API_TOKEN = os.getenv("RANDI_API_TOKEN", "")
DECEPTICON_API_URL = os.getenv("DECEPTICON_API_URL", "").rstrip("/")
DECEPTICON_API_TOKEN = os.getenv("DECEPTICON_API_TOKEN", "")

app = FastAPI(title="Randi Security Workspace API", version="0.1.0")

with engine.begin() as conn:
    conn.execute(text("""
      CREATE TABLE IF NOT EXISTS engagements (
        id TEXT PRIMARY KEY, name TEXT NOT NULL, owner TEXT NOT NULL,
        scope TEXT NOT NULL, rules TEXT NOT NULL, expires_at TEXT NOT NULL,
        approved INTEGER NOT NULL DEFAULT 0, created_at TEXT NOT NULL
      )
    """))
    conn.execute(text("""
      CREATE TABLE IF NOT EXISTS audit_events (
        id TEXT PRIMARY KEY, event TEXT NOT NULL, actor TEXT NOT NULL,
        detail TEXT NOT NULL, created_at TEXT NOT NULL
      )
    """))
    conn.execute(text("""
      CREATE TABLE IF NOT EXISTS findings (
        id TEXT PRIMARY KEY, engagement_id TEXT NOT NULL, title TEXT NOT NULL,
        severity TEXT NOT NULL, status TEXT NOT NULL, evidence TEXT NOT NULL,
        created_at TEXT NOT NULL
      )
    """))
    conn.execute(text("""
      CREATE TABLE IF NOT EXISTS operation_plans (
        id TEXT PRIMARY KEY, engagement_id TEXT NOT NULL, objective TEXT NOT NULL,
        steps TEXT NOT NULL, status TEXT NOT NULL, created_at TEXT NOT NULL
      )
    """))

def now():
    return datetime.now(timezone.utc).isoformat()

def authorize(authorization: Optional[str]):
    if not API_TOKEN:
        raise HTTPException(503, "Backend is not configured: set RANDI_API_TOKEN.")
    expected = "Bearer " + API_TOKEN
    if not authorization or not secrets.compare_digest(authorization, expected):
        raise HTTPException(401, "Unauthorized")

def audit(conn, event, actor, detail):
    conn.execute(text("INSERT INTO audit_events VALUES (:id,:event,:actor,:detail,:created)"),
                 {"id": str(uuid4()), "event": event, "actor": actor, "detail": detail, "created": now()})

class EngagementIn(BaseModel):
    name: str = Field(min_length=2, max_length=120)
    owner: str = Field(min_length=2, max_length=160)
    scope: str = Field(min_length=3, max_length=4000)
    rules: str = Field(min_length=5, max_length=4000)
    expires_at: str

class ApprovalIn(BaseModel):
    owner_confirmation: str = Field(min_length=10, max_length=1000)

class FindingIn(BaseModel):
    title: str = Field(min_length=3, max_length=240)
    severity: str = Field(pattern="^(info|low|medium|high|critical)$")
    evidence: str = Field(min_length=5, max_length=12000)

class PlanIn(BaseModel):
    objective: str = Field(min_length=5, max_length=1000)
    steps: str = Field(min_length=10, max_length=12000)

@app.get("/health")
def health():
    with engine.connect() as conn:
        conn.execute(text("SELECT 1"))
    return {"status": "ok", "service": "randi-api", "time": now(),
            "engine_configured": bool(DECEPTICON_API_URL)}

@app.get("/v1/workspace")
def workspace(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        engagements = conn.execute(text("SELECT COUNT(*) FROM engagements")).scalar_one()
        approved = conn.execute(text("SELECT COUNT(*) FROM engagements WHERE approved=1")).scalar_one()
        findings = conn.execute(text("SELECT COUNT(*) FROM findings")).scalar_one()
        events = conn.execute(text("SELECT COUNT(*) FROM audit_events")).scalar_one()
    return {"engagements": engagements, "approved_engagements": approved,
            "findings": findings, "audit_events": events, "agent_count": 17,
            "engine_configured": bool(DECEPTICON_API_URL)}

@app.post("/v1/engagements")
def create_engagement(data: EngagementIn, authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    ident = str(uuid4())
    with engine.begin() as conn:
        conn.execute(text("""INSERT INTO engagements
          (id,name,owner,scope,rules,expires_at,approved,created_at)
          VALUES (:id,:name,:owner,:scope,:rules,:expires,0,:created)"""),
          {"id": ident, "name": data.name, "owner": data.owner, "scope": data.scope,
           "rules": data.rules, "expires": data.expires_at, "created": now()})
        audit(conn, "engagement.created", data.owner, ident)
    return {"id": ident, "status": "pending_approval"}

@app.get("/v1/engagements")
def list_engagements(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        rows = conn.execute(text("SELECT id,name,owner,scope,rules,expires_at,approved,created_at FROM engagements ORDER BY created_at DESC")).mappings().all()
    return [dict(row) for row in rows]

@app.post("/v1/engagements/{engagement_id}/approve")
def approve_engagement(engagement_id: str, data: ApprovalIn,
                      authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.begin() as conn:
        row = conn.execute(text("SELECT id,owner,expires_at FROM engagements WHERE id=:id"),
                           {"id": engagement_id}).mappings().first()
        if not row:
            raise HTTPException(404, "Engagement not found")
        try:
            expiry = datetime.fromisoformat(row["expires_at"].replace("Z", "+00:00"))
        except (TypeError, ValueError):
            raise HTTPException(422, "Engagement expiry is invalid")
        if expiry.tzinfo is None:
            raise HTTPException(422, "Engagement expiry must include a timezone offset")
        if expiry <= datetime.now(timezone.utc):
            raise HTTPException(400, "Engagement authorization has expired")
        if "I AM THE SYSTEM OWNER" not in data.owner_confirmation:
            raise HTTPException(400, "Type I AM THE SYSTEM OWNER to confirm written authorization")
        conn.execute(text("UPDATE engagements SET approved=1 WHERE id=:id"), {"id": engagement_id})
        audit(conn, "engagement.approved", row["owner"], engagement_id)
    return {"id": engagement_id, "status": "approved"}

@app.post("/v1/engagements/{engagement_id}/findings")
def add_finding(engagement_id: str, data: FindingIn,
                authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    ident = str(uuid4())
    with engine.begin() as conn:
        row = conn.execute(text("SELECT approved,expires_at FROM engagements WHERE id=:id"),
                           {"id": engagement_id}).mappings().first()
        if not row:
            raise HTTPException(404, "Engagement not found")
        if row["approved"] != 1:
            raise HTTPException(403, "Findings require an approved engagement")
        try:
            expiry = datetime.fromisoformat(row["expires_at"].replace("Z", "+00:00"))
        except (TypeError, ValueError):
            raise HTTPException(422, "Engagement expiry is invalid")
        if expiry.tzinfo is None:
            raise HTTPException(422, "Engagement expiry must include a timezone offset")
        if expiry <= datetime.now(timezone.utc):
            raise HTTPException(403, "Engagement authorization has expired")
        conn.execute(text("INSERT INTO findings VALUES (:id,:eng,:title,:severity,'open',:evidence,:created)"),
                     {"id": ident, "eng": engagement_id, "title": data.title,
                      "severity": data.severity, "evidence": data.evidence, "created": now()})
        audit(conn, "finding.created", "operator", ident)
    return {"id": ident, "status": "open"}

@app.get("/v1/findings")
def list_findings(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        rows = conn.execute(text("SELECT id,engagement_id,title,severity,status,evidence,created_at FROM findings ORDER BY created_at DESC")).mappings().all()
    return [dict(row) for row in rows]

@app.get("/v1/audit")
def audit_log(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        rows = conn.execute(text("SELECT id,event,actor,detail,created_at FROM audit_events ORDER BY created_at DESC LIMIT 500")).mappings().all()
    return [dict(row) for row in rows]

@app.get("/v1/engine/status")
async def engine_status(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    if not DECEPTICON_API_URL:
        return {"connected": False, "reason": "DECEPTICON_API_URL is not configured"}
    headers = {"Authorization": f"Bearer {DECEPTICON_API_TOKEN}"} if DECEPTICON_API_TOKEN else {}
    try:
        async with httpx.AsyncClient(timeout=8) as client:
            response = await client.get(f"{DECEPTICON_API_URL}/health", headers=headers)
            return {"connected": response.is_success, "http_status": response.status_code}
    except httpx.HTTPError:
        return {"connected": False, "reason": "Engine endpoint is unreachable"}


@app.get("/v1/agents")
def agent_roster(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    names = [
        "Orchestrator", "Reconnaissance", "Asset Inventory", "Web Security Review",
        "API Security Review", "Cloud Configuration Review", "Identity Review",
        "Network Exposure Review", "Vulnerability Research", "Risk Analyst",
        "Evidence Verifier", "Remediation Advisor", "Report Writer",
        "Compliance Reviewer", "Blue Team Analyst", "Session Coordinator", "Reverse Engineering Analyst"
    ]
    return [{"id": i + 1, "name": name, "status": "standby", "requires_approval": True}
            for i, name in enumerate(names)]

@app.post("/v1/engagements/{engagement_id}/plans")
def create_plan(engagement_id: str, data: PlanIn,
                authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    ident = str(uuid4())
    with engine.begin() as conn:
        row = conn.execute(text("SELECT approved,expires_at FROM engagements WHERE id=:id"),
                           {"id": engagement_id}).mappings().first()
        if not row:
            raise HTTPException(404, "Engagement not found")
        if row["approved"] != 1:
            raise HTTPException(403, "Operation plans require an approved engagement")
        try:
            expiry = datetime.fromisoformat(row["expires_at"].replace("Z", "+00:00"))
        except (TypeError, ValueError):
            raise HTTPException(422, "Engagement expiry is invalid")
        if expiry.tzinfo is None:
            raise HTTPException(422, "Engagement expiry must include a timezone offset")
        if expiry <= datetime.now(timezone.utc):
            raise HTTPException(403, "Engagement authorization has expired")
        conn.execute(text("INSERT INTO operation_plans VALUES (:id,:eng,:objective,:steps,'draft',:created)"),
                     {"id": ident, "eng": engagement_id, "objective": data.objective,
                      "steps": data.steps, "created": now()})
        audit(conn, "plan.created", "operator", ident)
    return {"id": ident, "status": "draft", "execution_enabled": False}

@app.get("/v1/engagements/{engagement_id}/plans")
def list_plans(engagement_id: str, authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        rows = conn.execute(text("SELECT id,engagement_id,objective,steps,status,created_at FROM operation_plans WHERE engagement_id=:id ORDER BY created_at DESC"),
                            {"id": engagement_id}).mappings().all()
    return [dict(row) for row in rows]

@app.get("/v1/reports/summary")
def report_summary(authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    with engine.connect() as conn:
        total = conn.execute(text("SELECT COUNT(*) FROM findings")).scalar_one()
        open_count = conn.execute(text("SELECT COUNT(*) FROM findings WHERE status='open'")).scalar_one()
        by_severity = conn.execute(text("SELECT severity,COUNT(*) AS count FROM findings GROUP BY severity")).mappings().all()
    return {"generated_at": now(), "findings_total": total, "findings_open": open_count,
            "severity_breakdown": [dict(row) for row in by_severity],
            "note": "Summary contains recorded evidence only; no synthetic findings are generated."}


class ChatIn(BaseModel):
    message: str = Field(min_length=1, max_length=12000)

@app.post("/v1/chat")
async def master_agent_chat(data: ChatIn, authorization: Optional[str] = Header(default=None)):
    authorize(authorization)
    api_key = os.getenv("OPENAI_API_KEY", "")
    if not api_key:
        raise HTTPException(503, "AI provider is not configured. Set OPENAI_API_KEY in backend secrets.")
    base_url = os.getenv("OPENAI_BASE_URL", "https://api.openai.com/v1").rstrip("/")
    model = os.getenv("OPENAI_MODEL", "gpt-4.1-mini")
    payload = {
        "model": model,
        "messages": [
            {"role": "system", "content": (
                "You are the CIPHERX MASTER cybersecurity workspace assistant. Help with defensive security, "
                "authorized assessment planning, secure configuration, evidence interpretation and remediation. "
                "Reply in the same language as the user: Marathi, Hindi, or English; when the user writes Marathi, "
                "prefer natural Marathi in Devanagari script. Keep technical identifiers and code unchanged. "
                "Only support systems the operator owns or is explicitly authorized to assess. "
                "Do not provide instructions for unauthorized access, stealth, persistence, credential theft, "
                "malware deployment or evasion. Prefer safe, read-only validation and clear approval gates."
            )},
            {"role": "user", "content": data.message}
        ],
        "temperature": 0.2
    }
    try:
        async with httpx.AsyncClient(timeout=45) as client:
            response = await client.post(
                f"{base_url}/chat/completions",
                headers={"Authorization": f"Bearer {api_key}", "Content-Type": "application/json"},
                json=payload
            )
        if response.status_code >= 400:
            raise HTTPException(502, "AI provider request failed; check backend provider configuration.")
        result = response.json()
        reply = result["choices"][0]["message"]["content"]
        with engine.begin() as conn:
            audit(conn, "chat.completed", "operator", model)
        return {"model": model, "reply": reply}
    except httpx.HTTPError:
        raise HTTPException(502, "AI provider is unreachable.")
    except (KeyError, IndexError, TypeError):
        raise HTTPException(502, "AI provider returned an unsupported response.")
