
from fastapi import FastAPI
from datetime import datetime, timezone

app = FastAPI(
    title="ThesisAI Backend",
    description="Backend API for ThesisAI Mobile",
    version="1.0.0"
)


@app.get("/")
def home():
    return {
        "message": "Welcome to ThesisAI Backend!",
        "status": "online"
    }


@app.get("/health")
def health_check():
    return {
        "status": "healthy",
        "service": "ThesisAI Backend",
        "timestamp": datetime.now(timezone.utc).isoformat()
    }
