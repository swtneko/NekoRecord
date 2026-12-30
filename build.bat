@echo off
chcp 65001 >nul
cd /d "%~dp0"

echo === Chon Python ===
set PY=
py -3.8 --version >nul 2>&1 && set PY=py -3.8
if not defined PY python --version >nul 2>&1 && set PY=python
if not defined PY py --version >nul 2>&1 && set PY=py
if not defined PY (
  echo [LOI] Khong tim thay Python. Cai Python roi chay lai.
  pause
  exit /b 1
)
%PY% --version

for /f %%v in ('%PY% -c "import sys;print(sys.version_info[0]*100+sys.version_info[1])"') do set PYV=%%v
if %PYV% GEQ 313 (
  echo.
  echo [CANH BAO] Python ^>= 3.13: exe tao ra CHI chay tren Windows 10 / Server 2016 tro len.
  echo            Muon chay tren Server 2012 R2 / Win 7 / 8.1 hay build bang Python 3.8 - 3.12.
  echo.
)
%PY% -c "import tkinter" || (
  echo [LOI] Python chua co Tkinter. Cai lai Python va tick "tcl/tk and IDLE".
  pause
  exit /b 1
)

echo === Cai thu vien ===
%PY% -m pip install --upgrade pip setuptools wheel
%PY% -m pip install google-api-python-client google-auth google-auth-httplib2 google-auth-oauthlib pillow || goto :fail
rem Python 3.8 dung PyInstaller 5.13 (chay duoc Win 7); Python moi hon dung ban moi nhat
if %PYV% LEQ 308 (
  %PY% -m pip install "pyinstaller==5.13.2" || goto :fail
) else (
  %PY% -m pip install --upgrade pyinstaller || goto :fail
)

echo.
echo === Dong goi exe ===
%PY% -m PyInstaller --noconfirm --clean --onefile --windowed --name NekoRecord --icon icon.ico --add-data "logo.png;." --add-data "icon.ico;." --exclude-module PySide6 --exclude-module PySide2 --exclude-module PyQt5 --exclude-module PyQt6 --exclude-module numpy --collect-all googleapiclient --collect-data httplib2 --collect-data certifi --hidden-import google_auth_oauthlib.flow ngdep_gui.py || goto :fail

echo.
echo Xong! File exe: dist\NekoRecord.exe
echo (Chay lan dau: Nhom -^> File token -^> Them tai khoan, hoac copy file token .json vao thu muc tokens)
pause
exit /b 0

:fail
echo.
echo [LOI] Build that bai - xem thong bao phia tren.
pause
exit /b 1
