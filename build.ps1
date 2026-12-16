#requires -Version 5
[CmdletBinding()]
param(
    [switch]$SkipClean,
    [string]$VersionName = "1.0"
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Workspace = Split-Path -Parent $Root
$Tools = Join-Path $Workspace "tools"
$Jdk = Join-Path $Tools "jdk-17.0.21+9"
$BuildTools = Join-Path $Tools "apk\android-14"
$AndroidJar = Join-Path $Tools "apk\android.jar"
$Aapt2 = Join-Path $BuildTools "aapt2.exe"
$D8 = Join-Path $BuildTools "d8.bat"
$ZipAlign = Join-Path $BuildTools "zipalign.exe"
$ApkSigner = Join-Path $BuildTools "apksigner.bat"
$Javac = Join-Path $Jdk "bin\javac.exe"
$Keystore = $env:CIALLO_KEYSTORE
$StorePass = $env:CIALLO_STOREPASS
$KeyAlias = if ($env:CIALLO_KEY_ALIAS) { $env:CIALLO_KEY_ALIAS } else { "quickpaste" }
$BuildDir = Join-Path $Root "build"
$DistDir = Join-Path $Root "dist"
$OutputApk = Join-Path $DistDir "Ciallo-v$VersionName.apk"

$Python = $null
$bundled = Join-Path $env:USERPROFILE ".dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe"
if (Test-Path $bundled) {
    $Python = $bundled
} else {
    $pythonCommand = Get-Command python.exe -ErrorAction SilentlyContinue
    if ($pythonCommand) { $Python = $pythonCommand.Source }
}
if (-not $Python) {
    throw "Python was not found. Install Python or set it on PATH."
}

function Invoke-Native {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [string[]]$Arguments = @(),
        [string]$Label = $FilePath
    )
    & $FilePath @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$Label failed with exit code $LASTEXITCODE"
    }
}

foreach ($required in @($Aapt2, $AndroidJar, $D8, $ZipAlign, $ApkSigner, $Javac, $Python)) {
    if (-not (Test-Path $required)) {
        throw "Required tool is missing: $required"
    }
}

if (-not $SkipClean) {
    if (Test-Path $BuildDir) { Remove-Item $BuildDir -Recurse -Force }
}
New-Item -ItemType Directory -Force -Path `
    (Join-Path $BuildDir "gen"), `
    (Join-Path $BuildDir "classes"), `
    (Join-Path $BuildDir "dex"), `
    $DistDir | Out-Null

Write-Host "==> Compiling resources"
Invoke-Native -FilePath $Aapt2 -Arguments @(
    "compile", "--dir", (Join-Path $Root "res"), "-o", (Join-Path $BuildDir "res.zip")
) -Label "aapt2 compile"

Invoke-Native -FilePath $Aapt2 -Arguments @(
    "link",
    "-o", (Join-Path $BuildDir "unsigned.apk"),
    "-I", $AndroidJar,
    "--manifest", (Join-Path $Root "AndroidManifest.xml"),
    "--java", (Join-Path $BuildDir "gen"),
    "--auto-add-overlay",
    (Join-Path $BuildDir "res.zip")
) -Label "aapt2 link"

Write-Host "==> Compiling Java"
$sources = @(Get-ChildItem (Join-Path $Root "src") -Recurse -Filter "*.java" |
    Select-Object -ExpandProperty FullName)
$sources += (Join-Path $BuildDir "gen\com\quickpaste\app\R.java")
Invoke-Native -FilePath $Javac -Arguments (@(
    "-encoding", "UTF-8",
    "--release", "8",
    "-classpath", $AndroidJar,
    "-d", (Join-Path $BuildDir "classes")
) + $sources) -Label "javac"

Write-Host "==> Dexing"
$env:JAVA_HOME = $Jdk
$classFiles = @(Get-ChildItem (Join-Path $BuildDir "classes") -Recurse -Filter "*.class" |
    Select-Object -ExpandProperty FullName)
Invoke-Native -FilePath $D8 -Arguments (@(
    "--release",
    "--min-api", "23",
    "--lib", $AndroidJar,
    "--output", (Join-Path $BuildDir "dex")
) + $classFiles) -Label "d8"

Write-Host "==> Packaging"
Invoke-Native -FilePath $Python -Arguments @(
    (Join-Path $Root "scripts\merge_dex.py"),
    (Join-Path $BuildDir "unsigned.apk"),
    (Join-Path $BuildDir "dex\classes.dex"),
    (Join-Path $BuildDir "with-dex.apk")
) -Label "merge_dex.py"

Invoke-Native -FilePath $ZipAlign -Arguments @(
    "-f", "-p", "4",
    (Join-Path $BuildDir "with-dex.apk"),
    (Join-Path $BuildDir "aligned.apk")
) -Label "zipalign"

if ([string]::IsNullOrWhiteSpace($Keystore) -or -not (Test-Path $Keystore)) {
    throw "Release keystore not found. Set CIALLO_KEYSTORE to the path of your signing keystore."
}
if ([string]::IsNullOrWhiteSpace($StorePass)) {
    throw "Signing password missing. Set CIALLO_STOREPASS before building."
}

Write-Host "==> Signing"
if (Test-Path $OutputApk) { Remove-Item $OutputApk -Force }
Invoke-Native -FilePath $ApkSigner -Arguments @(
    "sign",
    "--ks", $Keystore,
    "--ks-key-alias", $KeyAlias,
    "--ks-pass", "pass:$StorePass",
    "--key-pass", "pass:$StorePass",
    "--out", $OutputApk,
    (Join-Path $BuildDir "aligned.apk")
) -Label "apksigner sign"

Invoke-Native -FilePath $ApkSigner -Arguments @(
    "verify", "--verbose", "--print-certs", $OutputApk
) -Label "apksigner verify"

$hash = Get-FileHash -Algorithm SHA256 $OutputApk
$size = (Get-Item $OutputApk).Length
Write-Host ""
Write-Host "Built: $OutputApk"
Write-Host ("Size:  {0:N0} bytes ({1:N1} KiB)" -f $size, ($size / 1KB))
Write-Host "SHA-256: $($hash.Hash)"
