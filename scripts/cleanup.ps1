<#
  Pre-release disk cleanup (standards/AGENT_TEAM.md §7 R8). Removes throwaway files that Claude sessions and builds
  leave on this machine. Everything worth keeping is already in git: compacted history in claude-history/, plans, code.

  Never touches:
  - Claude memory (~/.claude/projects/<project>/memory)
  - Gradle caches (they keep builds fast)
  - signing files
  - anything tracked by git

  Usage:  .\scripts\cleanup.ps1            # delete
          .\scripts\cleanup.ps1 -WhatIf    # list only
          .\scripts\cleanup.ps1 -Deep      # also remove app/build (the next build is slower, and it frees ~1 GB)
#>
# Lower bounds matter: the script is auto-approved with any arguments, so a 0 must never be able to delete a running
# session's files or every release artifact.
param(
    [switch]$WhatIf,
    [switch]$Deep,
    [ValidateRange(2, 720)][int]$TempHours = 8,
    [ValidateRange(1, 365)][int]$TranscriptDays = 7,
    [ValidateRange(1, 100)][int]$KeepDistVersions = 2
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$now = Get-Date
$freed = 0L
$removed = 0

# Every walk skips reparse points (junctions/symlinks), so sizing and age checks never follow a link out of the tree.
function Get-Tree($path) {
    Get-ChildItem -LiteralPath $path -Recurse -Force -Attributes !ReparsePoint -ErrorAction SilentlyContinue
}

function Get-Size($item) {
    if ($item.PSIsContainer) {
        [long](Get-Tree $item.FullName | Where-Object { -not $_.PSIsContainer } | Measure-Object Length -Sum).Sum
    } else { [long]$item.Length }
}

function Test-HasLink($item) {
    if (-not $item.PSIsContainer) { return $false }
    [bool](Get-ChildItem -LiteralPath $item.FullName -Recurse -Force -Attributes ReparsePoint -ErrorAction SilentlyContinue |
        Select-Object -First 1)
}

# Deletes $item only if it sits under $allowedRoot and neither it nor anything inside it is a junction or symlink.
# On PowerShell 5.1, Remove-Item -Recurse follows nested junctions and deletes their targets, so a tree that contains
# a link is skipped and reported instead.
function Remove-Safely($item, [string]$allowedRoot, [string]$why) {
    $full = [IO.Path]::GetFullPath($item.FullName)
    $base = [IO.Path]::GetFullPath($allowedRoot).TrimEnd('\') + '\'
    if (-not $full.StartsWith($base, [StringComparison]::OrdinalIgnoreCase)) { return }
    if (($item.Attributes -band [IO.FileAttributes]::ReparsePoint) -or (Test-HasLink $item)) {
        Write-Host "  skipped (contains a junction/symlink): $full" -ForegroundColor Yellow
        return
    }
    $size = Get-Size $item
    $script:freed += $size
    $script:removed++
    $mb = [math]::Round($size / 1MB, 1)
    Write-Host ("{0,8} MB  {1}  ({2})" -f $mb, $full.Replace($env:USERPROFILE, '~'), $why)
    if (-not $WhatIf) {
        try {
            if ($item.PSIsContainer) { [IO.Directory]::Delete($full, $true) } else { [IO.File]::Delete($full) }
        } catch {
            Write-Host "  could not delete (in use?): $full" -ForegroundColor Yellow
        }
    }
}

# A folder counts as old only when nothing inside it changed recently. A folder's own timestamp doesn't move when a
# nested file is written, so it would make a running session's scratchpad look stale.
function Test-Old($item, [TimeSpan]$age) {
    $latest = $item.LastWriteTime
    if ($item.PSIsContainer) {
        $newest = Get-Tree $item.FullName | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($newest -and $newest.LastWriteTime -gt $latest) { $latest = $newest.LastWriteTime }
    }
    ($now - $latest) -gt $age
}

# 1. Claude temp: scratchpads and task outputs. Age-based, so the running session (recently written) is kept.
$claudeTemp = Join-Path $env:TEMP 'claude'
if (Test-Path $claudeTemp) {
    $tempAge = [TimeSpan]::FromHours($TempHours)
    foreach ($d in Get-ChildItem $claudeTemp -Force) {
        if ($d.Name -eq 's' -and $d.PSIsContainer) {
            Get-ChildItem $d.FullName -Force | Where-Object { Test-Old $_ $tempAge } |
                ForEach-Object { Remove-Safely $_ $claudeTemp 'old session scratch' }
        } elseif (Test-Old $d $tempAge) {
            Remove-Safely $d $claudeTemp 'old Claude temp'
        }
    }
}

# 2. Claude session transcripts and per-session tool output for this project; memory/ is never touched.
$projKey = ($root -replace '[:\\/]', '-')
$proj = Join-Path $env:USERPROFILE ".claude\projects\$projKey"
if (Test-Path $proj) {
    $age = [TimeSpan]::FromDays($TranscriptDays)
    Get-ChildItem $proj -Force | Where-Object { $_.Name -ne 'memory' -and $_.Name -ne 'MEMORY.md' -and (Test-Old $_ $age) } |
        ForEach-Object { Remove-Safely $_ $proj 'old session transcript' }
}

# 3. Build-side throwaways.
Get-ChildItem $env:TEMP -Filter 'freetia-*.log' -File -ErrorAction SilentlyContinue | ForEach-Object { Remove-Safely $_ $env:TEMP 'gate log' }
foreach ($p in 'build\tv-smoke', 'build\compile.log', 'build\compile2.log', 'build\lint-store.log', 'build\scope.json') {
    $item = Get-Item (Join-Path $root $p) -Force -ErrorAction SilentlyContinue
    if ($item) { Remove-Safely $item (Join-Path $root 'build') 'smoke/log output' }
}

# 4. dist/: keep the artifacts of the newest N versions (the version is in the file name: FreetiaTV-v1.0.3-store.aab).
$dist = Join-Path $root 'dist'
if (Test-Path $dist) {
    $byVersion = Get-ChildItem $dist -File | Where-Object { $_.Name -match '^FreetiaTV-v(\d+\.\d+\.\d+)-' } |
        Group-Object { [version]([regex]::Match($_.Name, 'v(\d+\.\d+\.\d+)').Groups[1].Value) } |
        Sort-Object { [version]$_.Name } -Descending
    $byVersion | Select-Object -Skip $KeepDistVersions | ForEach-Object { $_.Group } |
        ForEach-Object { Remove-Safely $_ $dist 'old release artifact' }
}

# 5. Optional: Gradle's per-project outputs (rebuilt on the next build).
if ($Deep) {
    $appBuild = Get-Item (Join-Path $root 'app\build') -Force -ErrorAction SilentlyContinue
    if ($appBuild) { Remove-Safely $appBuild (Join-Path $root 'app') 'app/build (-Deep)' }
}

$verb = if ($WhatIf) { 'Would free' } else { 'Freed' }
Write-Host ("`n{0} {1} MB in {2} item(s)." -f $verb, [math]::Round($freed / 1MB, 1), $removed) -ForegroundColor Green
