@echo off
setlocal
title Arabia TV - installazione su TV Samsung
if "%TIZEN_STUDIO%"=="" set "TIZEN_STUDIO=C:\tizen-studio"
set "SDB=%TIZEN_STUDIO%\tools\sdb.exe"
set "TIZEN=%TIZEN_STUDIO%\tools\ide\bin\tizen.bat"
set "OUT=%TEMP%\arabia-tv-samsung"
if not exist "%TIZEN%" (
  echo Tizen Studio non trovato in "%TIZEN_STUDIO%".
  echo Installalo oppure imposta la variabile TIZEN_STUDIO con la sua cartella.
  goto :errore
)
set /p "IP=Indirizzo IP della TV: "
set /p "PROFILO=Nome del profilo certificato [ArabiaTV]: "
if "%PROFILO%"=="" set "PROFILO=ArabiaTV"
echo.
echo 1/3 Collegamento alla TV...
"%SDB%" connect %IP%
"%SDB%" devices | findstr /C:"%IP%:26101" | findstr /C:"device" >nul
if errorlevel 1 (
  echo La TV non risponde: controlla che sia accesa, sulla stessa rete e in modalita sviluppatore.
  goto :errore
)
echo 2/3 Firma del pacchetto...
if exist "%OUT%" rmdir /s /q "%OUT%"
mkdir "%OUT%"
call "%TIZEN%" package -t wgt -s "%PROFILO%" -o "%OUT%" -- "%~dp0app"
set "WGT="
for %%F in ("%OUT%\*.wgt") do set "WGT=%%~nxF"
if "%WGT%"=="" (
  echo Firma non riuscita: controlla il nome del profilo in Certificate Manager.
  goto :errore
)
echo 3/3 Installazione...
call "%TIZEN%" install -n "%WGT%" -s %IP%:26101 -- "%OUT%"
echo.
echo Se qui sopra leggi "successfully installed", trovi Arabia TV + Radio tra le app della TV.
pause
exit /b 0
:errore
echo.
pause
exit /b 1
