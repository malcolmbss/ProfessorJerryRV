@echo off
setlocal
set "PENDING_DELETE_BATCH=%~f0"
powershell.exe -NoLogo -NoProfile -Command "$raw = [IO.File]::ReadAllText($env:PENDING_DELETE_BATCH); $marker = [regex]::Match($raw, '(?m)^# POWERSHELL PAYLOAD\r?$'); if (-not $marker.Success) { throw 'PowerShell payload missing' }; & ([scriptblock]::Create($raw.Substring($marker.Index + $marker.Length)))"
exit /b %errorlevel%
# POWERSHELL PAYLOAD
$ErrorActionPreference = 'Stop'
$project = 'S:\Repositories\ProfessorJerryRV\jwm'
$webInf = Join-Path $project 'webapps\ROOT\src\main\webapp\WEB-INF'
$pending = Join-Path $project 'PendingDelete'

if (-not (Test-Path -LiteralPath (Join-Path $project 'pom.xml') -PathType Leaf) -or
    -not (Test-Path -LiteralPath $webInf -PathType Container)) {
    throw "Cannot find the Maven project and WEB-INF directory under $project"
}

$files = @(
    'advertising\contact-cta.jspf'
    'code-of-ethics\contact-cta.jspf'
    'privacy\contact-cta.jspf'
    'services\contact-cta.jspf'
    'heads\contact.jspf'
    'pages\content\contact.jspf'
    'pages\extras\contact.jspf'
    'pages\extras\services.jspf'
)
foreach ($directory in @('services\inspections', 'services\training\rv-sizes')) {
    foreach ($name in @('class-a', 'class-b', 'class-c', 'fifth-wheel', 'large-trailer', 'small-trailer', 'super-c')) {
        $files += "$directory\$name.jspf"
    }
}

$moves = foreach ($file in $files) {
    $source = Join-Path $webInf $file
    $destination = Join-Path $pending "WEB-INF\$file"
    if (Test-Path -LiteralPath $source -PathType Leaf) {
        if (Test-Path -LiteralPath $destination) {
            throw "Destination already exists. No files moved: $destination"
        }
        [pscustomobject]@{ Source = $source; Destination = $destination; RelativePath = $file }
    } elseif (Test-Path -LiteralPath $destination -PathType Leaf) {
        Write-Host "Already in PendingDelete: $file"
    } else {
        Write-Host "Missing, skipped: $file"
    }
}

foreach ($move in $moves) {
    [void][IO.Directory]::CreateDirectory((Split-Path -Parent $move.Destination))
    Move-Item -LiteralPath $move.Source -Destination $move.Destination -ErrorAction Stop
    Write-Host "Moved: $($move.RelativePath)"
}

Write-Host "Moved $(@($moves).Count) file(s). Destination: $pending"
