param(
    [switch]$Install
)

$ErrorActionPreference = "Stop"

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$SdkRoot = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }

# Locate newest installed build-tools and platform jar
$BuildToolsDir = Get-ChildItem "$SdkRoot\build-tools" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
if (-not $BuildToolsDir) { throw "Android SDK build-tools not found under $SdkRoot\build-tools" }
$BuildTools = $BuildToolsDir.FullName

$PlatformDir = Get-ChildItem "$SdkRoot\platforms" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
if (-not $PlatformDir) { throw "Android SDK platform not found under $SdkRoot\platforms" }
$AndroidJar = Join-Path $PlatformDir.FullName "android.jar"

# Locate JDK (uses JAVA_HOME, PATH, or standard JDK install paths)
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $javacCmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($javacCmd) {
        $env:JAVA_HOME = Split-Path (Split-Path $javacCmd.Source -Parent) -Parent
    } else {
        $jdkCandidate = Get-ChildItem "C:\Program Files\Microsoft\jdk-*", "C:\Program Files\Eclipse Adoptium\jdk-*", "C:\Program Files\Java\jdk-*" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if ($jdkCandidate) {
            $env:JAVA_HOME = $jdkCandidate.FullName
        } else {
            throw "JDK (javac.exe) not found. Set JAVA_HOME or install JDK 17+."
        }
    }
}
$JavaHome = $env:JAVA_HOME
$env:PATH = "$JavaHome\bin;$env:PATH"

$OutDir = "$ProjectDir\build"
$ResFlat = "$OutDir\res_flat"
$GenDir = "$OutDir\gen"
$ClassesDir = "$OutDir\classes"
$DexDir = "$OutDir\dex"
$Keystore = "$ProjectDir\compactkeys.keystore"
$KsPass = if ($env:COMPACTKEYS_KS_PASS) { $env:COMPACTKEYS_KS_PASS } else { "compactkeys123" }

if (Test-Path $OutDir) { Remove-Item -Recurse -Force $OutDir }
New-Item -ItemType Directory -Force $ResFlat, $GenDir, $ClassesDir, $DexDir | Out-Null

Write-Host "[1/6] Compiling resources with aapt2 ($($BuildToolsDir.Name))..."
& "$BuildTools\aapt2.exe" compile --dir "$ProjectDir\res" -o "$ResFlat\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "[2/6] Linking resources & generating R.java..."
& "$BuildTools\aapt2.exe" link `
    -o "$OutDir\unaligned.apk" `
    -I $AndroidJar `
    --manifest "$ProjectDir\AndroidManifest.xml" `
    --java $GenDir `
    --min-sdk-version 29 `
    --target-sdk-version 35 `
    -R "$ResFlat\res.zip" `
    --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources..."
$javaFiles = @(Get-ChildItem -Path "$ProjectDir\src", $GenDir -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
& "$JavaHome\bin\javac.exe" -source 11 -target 11 -encoding UTF-8 -classpath $AndroidJar -d $ClassesDir @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Converting bytecode to DEX with d8..."
$classFiles = @(Get-ChildItem -Path $ClassesDir -Recurse -Filter "*.class" | ForEach-Object { $_.FullName })
& "$BuildTools\d8.bat" --min-api 29 --lib $AndroidJar --output $DexDir @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/6] Packaging classes.dex into APK & zipaligning..."
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$OutDir\unaligned.apk", [System.IO.Compression.ZipArchiveMode]::Update)
try {
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$DexDir\classes.dex", "classes.dex", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
} finally {
    $zip.Dispose()
}

& "$BuildTools\zipalign.exe" -f -p 4 "$OutDir\unaligned.apk" "$OutDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing APK..."
if (-not (Test-Path $Keystore)) {
    & "$JavaHome\bin\keytool.exe" -genkeypair -v `
        -keystore $Keystore -storepass $KsPass -keypass $KsPass `
        -alias "compactkeys" -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=CompactKeys, OU=IME, O=OpenSource, C=DE"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}

$FinalApk = "$OutDir\CompactKeys.apk"
& "$BuildTools\apksigner.bat" sign `
    --ks $Keystore --ks-pass "pass:$KsPass" --key-pass "pass:$KsPass" --ks-key-alias "compactkeys" `
    --out $FinalApk "$OutDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

& "$BuildTools\apksigner.bat" verify --verbose $FinalApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

Write-Host "BUILD SUCCESS: $FinalApk"

if ($Install) {
    Write-Host "Installing and activating on connected Android device via ADB..."
    adb install -r $FinalApk
    if ($LASTEXITCODE -ne 0) { throw "adb install failed" }
    Start-Sleep -Seconds 2
    adb shell "ime enable com.compactkeys.ime/.CompactImeService; ime set com.compactkeys.ime/.CompactImeService"
}
