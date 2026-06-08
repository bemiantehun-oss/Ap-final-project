Set-Location "c:\Users\Administrator\OneDrive\Desktop\Ap final project 1"
$mvn = 'C:\Users\Administrator\Downloads\maven-mvnd-1.0.5-windows-amd64 - Copy\maven-mvnd-1.0.5-windows-amd64\mvn\bin\mvn.cmd'

Write-Host "Compiling project..."
& $mvn compile -q -DskipTests

Write-Host "Running JavaFX application..."
& $mvn javafx:run -DskipTests
