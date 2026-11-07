$ErrorActionPreference = 'Stop'
$workspace = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $workspace
$allowedNames = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'DB_MIGRATION_USERNAME', 'DB_MIGRATION_PASSWORD', 'PORT', 'AI_PROVIDER', 'GEMINI_API_KEY', 'GEMINI_MODEL', 'DELIVERY_FOLLOW_UP_ENABLED')
if (Test-Path -LiteralPath '.env') {
    foreach ($line in [System.IO.File]::ReadAllLines((Join-Path $workspace '.env'))) {
        if ($line -match '^([A-Z_]+)=(.*)$' -and $allowedNames -contains $Matches[1]) {
            [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
        }
    }
}
$maven = 'C:\mvn\bin\mvn.cmd'
if (-not (Test-Path -LiteralPath $maven)) { $maven = 'mvn' }
# Never echo configuration values: .env contains the server-only Gemini key.
& $maven "-Dmaven.repo.local=$workspace\target\maven-repository" "-Dspring-boot.run.jvmArguments=-Djava.io.tmpdir=$workspace\target -Djdk.net.unixdomain.tmpdir=$workspace\target" spring-boot:run
exit $LASTEXITCODE
