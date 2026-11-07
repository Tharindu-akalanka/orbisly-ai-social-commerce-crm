$body = @{
    businessName = "Demo Store"
    currency = "LKR"
    ownerName = "Demo Owner"
    ownerEmail = "owner@example.test"
    password = "local-test-password-123"
} | ConvertTo-Json

$response = Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/tenants" -Method Post -Body $body -ContentType "application/json"
$response | Format-List
