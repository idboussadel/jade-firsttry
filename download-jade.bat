@echo off
echo Telechargement de JADE...

REM Creer le dossier lib s'il n'existe pas
if not exist lib mkdir lib

REM Telecharger JADE
echo Telechargement de JADE 4.5.0...
powershell -Command "Invoke-WebRequest -Uri 'https://jade.tilab.com/dl.php?file=JADE-all-4.5.0.zip' -OutFile 'lib/jade.zip'"

REM Extraire JADE
echo Extraction de JADE...
powershell -Command "Expand-Archive -Path 'lib/jade.zip' -DestinationPath 'lib' -Force"

REM Deplacer les fichiers JAR
echo Deplacement des fichiers JAR...
move "lib\JADE-all-4.5.0\lib\*.jar" "lib\"

REM Nettoyer
echo Nettoyage...
rmdir /s /q "lib\JADE-all-4.5.0"
del "lib\jade.zip"

echo JADE telecharge et installe avec succes!
echo Vous pouvez maintenant lancer la simulation avec run.bat
pause
