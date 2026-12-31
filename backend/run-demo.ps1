$ErrorActionPreference = 'Stop'
$demoDirectory = Join-Path $PSScriptRoot '.local-demo'
New-Item -ItemType Directory -Force -Path $demoDirectory | Out-Null

$pepperFile = Join-Path $demoDirectory 'card-pin-pepper.txt'
if (-not (Test-Path -LiteralPath $pepperFile)) {
    $randomBytes = [Security.Cryptography.RandomNumberGenerator]::GetBytes(32)
    $pepper = [Convert]::ToBase64String($randomBytes).TrimEnd('=').Replace('+', 'A').Replace('/', 'B')
    Set-Content -LiteralPath $pepperFile -Value $pepper -NoNewline
}

$env:CARD_PIN_PEPPER = (Get-Content -LiteralPath $pepperFile -Raw).Trim()
$env:SPRING_PROFILES_ACTIVE = 'demo'
Push-Location $PSScriptRoot
try {
    & .\mvnw.cmd -DskipTests package
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & java -jar .\target\credit-card-system-0.0.1-SNAPSHOT.jar
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
finally {
    Pop-Location
    Remove-Item Env:CARD_PIN_PEPPER -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
}
