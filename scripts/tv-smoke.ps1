<#
  D-pad smoke driver for the tv-qa-tester agent (RELEASE_GATE C12, standards/AGENT_TEAM.md).
  Boots the Television_4K AVD if needed, installs a debug build, launches the app, presses keys and reports
  the focused element after each press as TEXT, so most of a D-pad pass costs no image tokens.
  Screenshots are taken only where asked (-Shots) or when focus is lost.

  Usage:
    .\scripts\tv-smoke.ps1 -Keys "DOWN,DOWN,CENTER,BACK"            # build+install fossDebug, run keys
    .\scripts\tv-smoke.ps1 -Keys "RIGHT*5,CENTER" -NoInstall -Shots 0,last
    .\scripts\tv-smoke.ps1 -NoInstall -Mem                           # just launch + meminfo
  Key names: UP DOWN LEFT RIGHT CENTER BACK MENU HOME PLAY CHUP CHDN INFO GUIDE 0-9; "KEY*n" repeats;
  "TEXT=<url>" types into the focused field (URL-safe characters only), e.g. the QA test playlist in
  .claude/agents/tv-qa-tester.md. Test playlists are for foss debug builds only, never the store flavor.
  Screenshots are saved at 960x540 (the dp canvas) to save image tokens; pass -FullRes for pixel-level checks.
  Output: build/tv-smoke/report.txt (+ step-NN.png). Exit 1 if focus was lost or the app died.
#>
param(
    [string]$Keys = '',
    [ValidateSet('foss', 'store')][string]$Flavor = 'foss',
    [switch]$NoInstall,
    [string]$Shots = '',
    [switch]$Mem,
    [switch]$FullRes,
    [int]$DelayMs = 900
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" }
if (-not $env:ANDROID_AVD_HOME -and (Test-Path 'D:\Android\avd')) { $env:ANDROID_AVD_HOME = 'D:\Android\avd' }
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$emu = Join-Path $env:ANDROID_HOME 'emulator\emulator.exe'
$pkg = 'com.freetia.tv'
$out = Join-Path $root 'build\tv-smoke'
New-Item -ItemType Directory -Force $out | Out-Null
Get-ChildItem $out -Filter *.png -ErrorAction SilentlyContinue | Remove-Item -Force
$report = New-Object System.Collections.Generic.List[string]
function Say([string]$s) { Write-Host $s; $report.Add($s) }
function Adb { $ErrorActionPreference = 'Continue'; & $adb @args 2>$null }

# 1. Device
$device = (Adb devices) | Where-Object { $_ -match '^(\S+)\s+device$' } | ForEach-Object { ($_ -split '\s+')[0] } | Select-Object -First 1
if (-not $device) {
    Say 'No device: starting Television_4K AVD'
    Start-Process -FilePath $emu -ArgumentList '-avd', 'Television_4K', '-no-snapshot-save', '-no-boot-anim' -WindowStyle Minimized
    $deadline = (Get-Date).AddMinutes(4)
    do {
        Start-Sleep -Seconds 3
        $booted = (Adb shell getprop sys.boot_completed) -join ''
    } while ($booted.Trim() -ne '1' -and (Get-Date) -lt $deadline)
    if ($booted.Trim() -ne '1') { throw 'emulator did not boot within 4 minutes' }
}

# 2. Install
if (-not $NoInstall) {
    $task = 'install' + $Flavor.Substring(0, 1).ToUpper() + $Flavor.Substring(1) + 'Debug'
    $log = Join-Path $env:TEMP 'freetia-tv-smoke-install.log'
    # Call gradlew directly (no cmd string), so arguments are never re-parsed by a shell. PowerShell 5.1 turns native
    # stderr into ErrorRecords, so trust only the exit code.
    $ErrorActionPreference = 'Continue'
    & (Join-Path $root 'gradlew.bat') $task --console=plain -q *> $log
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if ($code -ne 0) { throw "gradle $task failed; see $log" }
    Say "Installed $task"
}

# 3. Launch clean
Adb shell am force-stop $pkg | Out-Null
Adb logcat -c | Out-Null
Adb shell monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1 | Out-Null
Start-Sleep -Seconds 4

$codes = @{ UP = 19; DOWN = 20; LEFT = 21; RIGHT = 22; CENTER = 23; BACK = 4; MENU = 82; HOME = 3; PLAY = 85
    CHUP = 166; CHDN = 167; INFO = 165; GUIDE = 172 }
0..9 | ForEach-Object { $codes["$_"] = 7 + $_ }

function Get-Focus {
    Adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $raw = (Adb exec-out cat /sdcard/ui.xml) -join "`n"
    if (-not $raw -or $raw -notmatch '<hierarchy') { return @{ ok = $false; label = '(no ui dump)'; inApp = $false } }
    [xml]$x = $raw
    $inApp = [bool]$x.SelectSingleNode("//node[@package='$pkg']")
    $f = $x.SelectSingleNode("//node[@focused='true']")
    if (-not $f) { return @{ ok = $false; label = '(nothing focused)'; inApp = $inApp } }
    $texts = @($f.SelectNodes('descendant-or-self::node') | ForEach-Object { @($_.text, $_.'content-desc') } |
        Where-Object { $_ } | Select-Object -Unique -First 4)
    $b = $f.bounds
    @{ ok = $true; label = "'$($texts -join ' | ')' $b"; inApp = $inApp }
}

function Shoot([string]$name) {
    $png = Join-Path $out "$name.png"
    Adb shell screencap -p /sdcard/s.png | Out-Null
    Adb pull /sdcard/s.png $png | Out-Null
    if (-not $FullRes -and (Test-Path $png)) {
        # Scale down to the 960x540 dp TV canvas. Layout is judged at that scale, and the image costs ~4x fewer tokens.
        Add-Type -AssemblyName System.Drawing
        $src = [System.Drawing.Image]::FromFile($png)
        $small = New-Object System.Drawing.Bitmap 960, 540
        $g = [System.Drawing.Graphics]::FromImage($small)
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.DrawImage($src, 0, 0, 960, 540)
        $src.Dispose(); $g.Dispose()
        $small.Save($png); $small.Dispose()
    }
    Say "  screenshot: $png"
}

$shotSet = @($Shots -split ',' | Where-Object { $_ } | ForEach-Object { $_.Trim() })
$seq = foreach ($k in ($Keys -split ',' | Where-Object { $_.Trim() })) {
    if ($k.Trim() -match '^TEXT=(.+)$') {
        # Typed into the focused field by the device shell: allow only URL-safe characters, so nothing is re-parsed.
        if ($Matches[1] -notmatch '^[A-Za-z0-9:/._\-]+$') { throw "TEXT= allows only A-Z a-z 0-9 : / . _ -" }
        "TEXT=$($Matches[1])"
        continue
    }
    $name, $n = $k.Trim().ToUpper() -split '\*'
    if (-not $codes.ContainsKey($name)) { throw "unknown key '$name'" }
    1..([int]($(if ($n) { $n } else { 1 }))) | ForEach-Object { $name }
}
$seq = @($seq)

$problems = 0
$f = Get-Focus
Say "step 00 launch -> focus $($f.label)"
if ($shotSet -contains '0') { Shoot 'step-00' }
for ($i = 0; $i -lt $seq.Count; $i++) {
    $step = '{0:D2}' -f ($i + 1)
    if ($seq[$i].StartsWith('TEXT=')) { Adb shell input text $seq[$i].Substring(5) | Out-Null }
    else { Adb shell input keyevent $codes[$seq[$i]] | Out-Null }
    Start-Sleep -Milliseconds $DelayMs
    $f = Get-Focus
    $flag = ''
    if (-not $f.inApp -and $seq[$i] -ne 'HOME') { $flag = '  !! app left foreground'; $problems++ }
    elseif (-not $f.ok) { $flag = '  !! focus lost'; $problems++ }
    Say "step $step $($seq[$i]) -> focus $($f.label)$flag"
    $last = ($i -eq $seq.Count - 1)
    if ($flag -or $shotSet -contains "$($i + 1)" -or ($last -and $shotSet -contains 'last')) { Shoot "step-$step" }
}

$crash = @(Adb logcat -d -b crash) | Where-Object { $_ -match $pkg }
if ($crash) { Say "CRASH in logcat:"; $crash | Select-Object -First 20 | ForEach-Object { Say "  $_" }; $problems++ }
if ($Mem) {
    $mi = @(Adb shell dumpsys meminfo $pkg) | Where-Object { $_ -match 'Java Heap:|TOTAL PSS:|TOTAL:' }
    $mi | ForEach-Object { Say "mem $($_.Trim())" }
}
$report | Set-Content (Join-Path $out 'report.txt') -Encoding utf8
if ($problems -gt 0) { Write-Host "`n$problems problem(s). Report: $out\report.txt" -ForegroundColor Red; exit 1 }
Write-Host "`nSmoke OK. Report: $out\report.txt" -ForegroundColor Green
