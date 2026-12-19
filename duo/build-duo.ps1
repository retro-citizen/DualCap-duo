param([string]$tools = "$HOME/OneDrive/ROG/.tools/retro-apk-build")
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
$java="$tools\jre\jdk-17.0.20.1+1-jre\bin\java.exe"
$bt="$tools\build-tools\android-15"
$android=Join-Path $PSScriptRoot '.local/android.jar'
$b=Join-Path $root 'build-local/debug'
New-Item "$root/dist",$b,"$b/classes","$b/gen","$b/dex" -ItemType Directory -Force | Out-Null
function Run($exe,$params) { & $exe @params; if($LASTEXITCODE -ne 0){throw "Failed: $exe"} }
$manifest=[IO.File]::ReadAllText("$root/app/src/main/AndroidManifest.xml").Replace('<manifest xmlns:android="http://schemas.android.com/apk/res/android"','<manifest package="dev.retrocitizen.duo" xmlns:android="http://schemas.android.com/apk/res/android"')
[IO.File]::WriteAllText("$b/AndroidManifest.xml",$manifest,(New-Object Text.UTF8Encoding($false)))
Run "$bt/aapt.exe" @('package','-f','-m','-J',"$b/gen",'-M',"$b/AndroidManifest.xml",'-S',"$root/app/src/main/res",'-I',$android,'-F',"$b/resources.apk")
$src=@(Get-ChildItem "$root/app/src/main/java","$b/gen" -Filter '*.java' -Recurse | ForEach-Object FullName)
Run $java (@('-jar',"$PSScriptRoot/.local/ecj.jar",'-1.8','-encoding','UTF-8','-bootclasspath',"$android;$bt/core-lambda-stubs.jar",'-d',"$b/classes")+$src)
Add-Type -AssemblyName System.IO.Compression.FileSystem
if(Test-Path "$b/classes.jar"){Remove-Item "$b/classes.jar"}
[IO.Compression.ZipFile]::CreateFromDirectory("$b/classes","$b/classes.jar")
Run $java @('-cp',"$bt/lib/d8.jar",'com.android.tools.r8.D8','--min-api','30','--lib',$android,'--output',"$b/dex","$b/classes.jar")
Copy-Item "$b/resources.apk" "$b/unsigned.apk" -Force
$zip=[IO.Compression.ZipFile]::Open("$b/unsigned.apk",'Update')
[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$b/dex/classes.dex",'classes.dex') | Out-Null
$zip.Dispose()
$key=Join-Path $PSScriptRoot '.local/duo-debug.p12'
if(!(Test-Path $key)) { Run ($java.Replace('java.exe','keytool.exe')) @('-genkeypair','-keystore',$key,'-storepass','android','-keypass','android','-alias','duo-debug','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=DualCap Duo Development') }
Run "$bt/zipalign.exe" @('-f','4',"$b/unsigned.apk","$b/aligned.apk")
Run $java @('-jar',"$bt/lib/apksigner.jar",'sign','--ks',$key,'--ks-key-alias','duo-debug','--ks-pass','pass:android','--out',"$PSScriptRoot/dist/DualCap-Duo.apk","$b/aligned.apk")
Run $java @('-jar',"$bt/lib/apksigner.jar",'verify','--verbose',"$PSScriptRoot/dist/DualCap-Duo.apk")
