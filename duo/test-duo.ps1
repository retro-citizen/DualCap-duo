# Run with both screens awake on a static scene. This saves three PNGs on the device.
param([string]$Adb = 'adb', [Parameter(Mandatory)][string]$Serial)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
function Invoke-DuoDevice {
    & $Adb -s $Serial @args
    if ($LASTEXITCODE) { throw "ADB failed: $args" }
}
$dir = Join-Path $PSScriptRoot '.local/tests'
New-Item $dir -ItemType Directory -Force | Out-Null
$remote = '/sdcard/Pictures/DualCap'
$overlay = Invoke-DuoDevice shell dumpsys input | Select-String 'name=.* dev.retrocitizen.duo, id=.*displayId=2,.*frame=\[0,912\]\[1280,960\]'
if (!$overlay) { throw 'Expected RP Duo gesture strip missing or moved' }
Invoke-DuoDevice shell mkdir -p $remote
foreach ($case in @(@(640,650,1920,2040),@(180,650,1920,1080),@(1100,650,1280,960))) {
    $before = @(Invoke-DuoDevice shell ls $remote)
    Invoke-DuoDevice shell input -d 2 swipe $case[0] 959 $case[0] $case[1] 200
    Start-Sleep -Seconds 2
    $added = @(Invoke-DuoDevice shell ls $remote | Where-Object { $_ -notin $before -and $_ -match '^Duo_\d+\.png$' })
    if ($added.Count -ne 1) { throw "Expected one new PNG, got $($added.Count)" }
    $file = Join-Path $dir $added[0]
    Invoke-DuoDevice pull "$remote/$($added[0])" $file
    $image = [Drawing.Bitmap]::FromFile($file)
    try {
        if ($image.Width -ne $case[2] -or $image.Height -ne $case[3]) { throw "Unexpected size for $file" }
        Write-Output "PASS $($image.Width)x$($image.Height)"
    } finally { $image.Dispose() }
}
