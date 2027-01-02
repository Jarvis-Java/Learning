$ErrorActionPreference = 'Stop'
Write-Host 'Starting ARCHFLOW PostgreSQL...' -ForegroundColor Cyan
docker compose up -d postgres
Write-Host 'Starting Spring Boot API in a new terminal...' -ForegroundColor Cyan
Start-Process powershell -ArgumentList '-NoExit', '-Command', 'cd backend; mvn spring-boot:run'
Write-Host 'Starting React frontend in a new terminal...' -ForegroundColor Cyan
Start-Process powershell -ArgumentList '-NoExit', '-Command', 'cd frontend; npm install; npm run dev'
Write-Host 'ARCHFLOW will be available at http://localhost:5173' -ForegroundColor Green
