"""exe 진입점. 환경변수 GOLDBARCODE_HOST(기본 0.0.0.0), GOLDBARCODE_PORT(기본 8080)."""
import os

import uvicorn

from app.main import app

if __name__ == "__main__":
    print("GOLD BARCODE 서버 시작 - 이 창을 닫으면 서버가 종료됩니다.")
    uvicorn.run(app, host=os.environ.get("GOLDBARCODE_HOST", "0.0.0.0"), port=int(os.environ.get("GOLDBARCODE_PORT", "8080")))
