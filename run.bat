@echo off
echo Demarrage de la simulation Agents BDI...
echo.

REM Verifier si Java est installe
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERREUR: Java n'est pas installe ou n'est pas dans le PATH
    pause
    exit /b 1
)

REM Creer le dossier build s'il n'existe pas
if not exist build mkdir build

REM Compiler les sources
echo Compilation des sources...
javac -cp "lib/*" -d build src/*.java
if %errorlevel% neq 0 (
    echo ERREUR: Echec de la compilation
    pause
    exit /b 1
)

REM Lancer l'application
echo Lancement de la simulation...
java -cp "build;lib/*" Main

pause
