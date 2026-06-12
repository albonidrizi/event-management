param(
    [string]$BaseUrl = "http://localhost:8081/event-management-api/api"
)

$ErrorActionPreference = "Stop"

Write-Host "1. API health"
Invoke-RestMethod "$BaseUrl/events/health" | ConvertTo-Json -Depth 5

Write-Host "`n2. Available events"
Invoke-RestMethod "$BaseUrl/events/available" | Select-Object -First 3 | ConvertTo-Json -Depth 5

Write-Host "`n3. Event 1 registration summary"
Invoke-RestMethod "$BaseUrl/events/1/registration-summary" | ConvertTo-Json -Depth 5

Write-Host "`n4. Active participants"
Invoke-RestMethod "$BaseUrl/participants" | Select-Object -First 3 | ConvertTo-Json -Depth 5
