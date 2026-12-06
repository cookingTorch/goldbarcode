@echo off
cd /d %~dp0
set PI=.venv\Scripts\pyinstaller.exe
%PI% --noconfirm --onefile --console --name GoldBarcodeServer --distpath dist --workpath build\server --specpath build --paths server --collect-submodules uvicorn --collect-data barcode --hidden-import app.main server\run_server.py
%PI% --noconfirm --onefile --windowed --name GoldBarcode --distpath dist --workpath build\client --specpath build --paths client client\run_client.py
