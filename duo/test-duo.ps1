# Run with the default swipe order and both screens awake on a static scene. This saves four PNGs on the device.
param([switch]$Drawn, [switch]$Plain, [string]$Adb = 'adb', [Parameter(Mandatory)][string]$Serial)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
function Invoke-DuoDevice {
    & $Adb -s $Serial @args
    if ($LASTEXITCODE) { throw "ADB failed: $args" }
}
$dir = Join-Path $PSScriptRoot '.local/tests'
New-Item $dir -ItemType Directory -Force | Out-Null
$remote = '/sdcard/Pictures/Screenshots'
$overlay = Invoke-DuoDevice shell dumpsys input | Select-String 'name=.* dev.retrocitizen.duo, id=.*displayId=2,.*frame=\[0,912\]\[1280,960\]'
if (!$overlay) { throw 'Expected RP Duo gesture strip missing or moved' }
Invoke-DuoDevice shell mkdir -p $remote
# A left upward swipe that returns to the edge must not become a right swipe.
function Invoke-LeftRelease([int]$ReleaseY) {
    Invoke-DuoDevice shell "input -d 2 motionevent DOWN 180 955; input -d 2 motionevent MOVE 185 730; sleep 0.4; input -d 2 motionevent UP 300 $ReleaseY"
}
$before = @(Invoke-DuoDevice shell ls $remote)
Invoke-LeftRelease 920
Start-Sleep -Seconds 2
if (@(Invoke-DuoDevice shell ls $remote | Where-Object { $_ -notin $before -and $_ -match '^ScreenShot_\d+\.png$' }).Count) {
    throw 'Returning to the edge unexpectedly saved a screenshot'
}
Write-Output 'PASS left swipe cancellation'
$dual = @(1100,650,2768,3408)
if ($Drawn) { $dual = @(1100,650,2880,3072) }
if ($Plain) { $dual = @(1100,650,1920,2040) }
foreach ($case in @($dual,@(180,650,1920,1080),@(640,650,1280,960),@(180,890,1920,1080))) {
    $before = @(Invoke-DuoDevice shell ls $remote)
    if ($case[1] -eq 890) {
        Invoke-LeftRelease 890
    } else {
        Invoke-DuoDevice shell input -d 2 swipe $case[0] 959 $case[0] $case[1] 200
    }
    Start-Sleep -Seconds 2
    $added = @(Invoke-DuoDevice shell ls $remote | Where-Object { $_ -notin $before -and $_ -match '^ScreenShot_\d+\.png$' })
    if ($added.Count -ne 1) { throw "Expected one new PNG, got $($added.Count)" }
    $file = Join-Path $dir $added[0]
    Invoke-DuoDevice pull "$remote/$($added[0])" $file
    $image = [Drawing.Bitmap]::FromFile($file)
    try {
        if ($image.Width -ne $case[2] -or $image.Height -ne $case[3]) { throw "Unexpected size for $file" }
        Write-Output "PASS $($image.Width)x$($image.Height)"
    } finally { $image.Dispose() }
}
