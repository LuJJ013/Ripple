$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$previousKey = $env:DEEPSEEK_API_KEY
try {
    $keyFile = Join-Path (Split-Path $PSScriptRoot -Parent) 'DSAPI.txt'
    if (-not $previousKey -and (Test-Path -LiteralPath $keyFile)) {
        $env:DEEPSEEK_API_KEY = (Get-Content -LiteralPath $keyFile -Raw -Encoding UTF8).Trim()
    }
    if (-not $env:DEEPSEEK_API_KEY) {
        Write-Warning 'Set DEEPSEEK_API_KEY to enable chat.'
    }
    & .\mvnw.cmd spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw 'Spring Boot startup failed.' }
} finally {
    $env:DEEPSEEK_API_KEY = $previousKey
    Pop-Location
}
