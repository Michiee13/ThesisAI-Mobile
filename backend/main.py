
from datetime import datetime, timezone
from pathlib import Path
from uuid import uuid4
import re

from fastapi import FastAPI, File, Form, HTTPException, UploadFile


app = FastAPI(
    title="ThesisAI Backend",
    description="Backend API for ThesisAI Mobile",
    version="1.0.0"
)


# Temporary upload directory.
# Render Free filesystem is not permanent.
UPLOAD_DIR = Path("/tmp/thesisai_uploads")
UPLOAD_DIR.mkdir(parents=True, exist_ok=True)

MAX_FILE_SIZE = 25 * 1024 * 1024  # 25 MB

ALLOWED_EXTENSIONS = {
    ".pdf",
    ".docx",
    ".csv",
    ".xls",
    ".xlsx"
}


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


@app.post("/upload")
async def upload_file(
    project_id: str = Form(...),
    file_type: str = Form(...),
    file: UploadFile = File(...)
):
    if not project_id.strip():
        raise HTTPException(
            status_code=400,
            detail="Project ID is required."
        )

    allowed_types = {
        "chapter1",
        "chapter2",
        "chapter3",
        "dataset"
    }

    if file_type not in allowed_types:
        raise HTTPException(
            status_code=400,
            detail="Invalid file type."
        )

    original_name = Path(file.filename or "").name
    extension = Path(original_name).suffix.lower()

    if extension not in ALLOWED_EXTENSIONS:
        raise HTTPException(
            status_code=400,
            detail="Unsupported file extension."
        )

    if file_type.startswith("chapter") and extension not in {
        ".pdf", ".docx"
    }:
        raise HTTPException(
            status_code=400,
            detail="Chapters must be PDF or DOCX files."
        )

    if file_type == "dataset" and extension not in {
        ".csv", ".xls", ".xlsx"
    }:
        raise HTTPException(
            status_code=400,
            detail="Dataset must be CSV or Excel."
        )

    safe_project_id = re.sub(
        r"[^a-zA-Z0-9_-]",
        "_",
        project_id
    )

    project_dir = UPLOAD_DIR / safe_project_id
    project_dir.mkdir(parents=True, exist_ok=True)

    stored_name = f"{file_type}_{uuid4().hex}{extension}"
    destination = project_dir / stored_name

    total_size = 0

    try:
        with destination.open("wb") as output:
            while True:
                chunk = await file.read(1024 * 1024)

                if not chunk:
                    break

                total_size += len(chunk)

                if total_size > MAX_FILE_SIZE:
                    raise HTTPException(
                        status_code=413,
                        detail="File exceeds the 25 MB limit."
                    )

                output.write(chunk)

    except HTTPException:
        destination.unlink(missing_ok=True)
        raise

    except Exception:
        destination.unlink(missing_ok=True)
        raise HTTPException(
            status_code=500,
            detail="Unable to save uploaded file."
        )

    finally:
        await file.close()

    return {
        "status": "uploaded",
        "message": "File uploaded successfully.",
        "project_id": project_id,
        "file_type": file_type,
        "original_filename": original_name,
        "stored_filename": stored_name,
        "size_bytes": total_size
    }
