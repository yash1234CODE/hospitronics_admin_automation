param(
    [switch]$Headless,
    [string]$Test = "",
    [switch]$OpenReport
)

$mvnCmd = Get-Command mvn -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source
if (-not $mvnCmd) {
    $fallback = Join-Path $env:USERPROFILE ".tools\apache-maven-3.9.9\bin\mvn.cmd"
    if (Test-Path $fallback) {
        $mvnCmd = $fallback
    } else {
        Write-Error "Maven (mvn) not found in PATH or $fallback"
        exit 1
    }
}

$argsList = @("test")
if ($Headless) {
    $argsList += "-Dheadless=true"
}
if ($Test) {
    $argsList += "-Dtest=$Test"
}

& $mvnCmd @argsList
$exitCode = $LASTEXITCODE

$latestReport = Join-Path $PSScriptRoot "reports\latest-report.html"
if (Test-Path $latestReport) {
    Write-Host "HTML Report generated: $latestReport" -ForegroundColor Green
    if ($OpenReport) {
        Start-Process $latestReport
    }
}

exit $exitCode
