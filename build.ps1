param(
    [Parameter(Mandatory)][string]$SdkRoot,
    [Parameter(Mandatory)][string]$JavaHome,
    [string]$Output = (Join-Path $PSScriptRoot 'build/Movictel-CRM.apk')
)

$ErrorActionPreference = 'Stop'
$env:JAVA_HOME = $JavaHome
$env:Path = "$(Join-Path $JavaHome 'bin');$env:Path"
$tools = Join-Path $SdkRoot 'build-tools/34.0.0'
$platform = Join-Path $SdkRoot 'platforms/android-34/android.jar'
$build = Join-Path $PSScriptRoot 'build'
$classes = Join-Path $build 'classes'
$dex = Join-Path $build 'dex'

function Invoke-BuildTool($Executable, [string[]]$Arguments) {
    & $Executable @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$Executable failed with exit code $LASTEXITCODE."
    }
}

New-Item -ItemType Directory -Force $classes, $dex, (Split-Path -Parent ([IO.Path]::GetFullPath($Output))) | Out-Null
$resources = Join-Path $build 'resources.zip'
$unsigned = Join-Path $build 'unsigned.apk'
$aligned = Join-Path $build 'aligned.apk'

Invoke-BuildTool "$tools/aapt2.exe" @('compile', '--dir', "$PSScriptRoot/res", '-o', $resources)
Invoke-BuildTool "$tools/aapt2.exe" @('link', '-I', $platform, '--manifest',
    "$PSScriptRoot/AndroidManifest.xml", '-o', $unsigned, $resources)
Invoke-BuildTool 'javac.exe' @('--release', '8', '-classpath', $platform,
    '-d', $classes, "$PSScriptRoot/src/com/movictel/crm/MainActivity.java")
$classFiles = @(Get-ChildItem $classes -Recurse -Filter '*.class' | ForEach-Object FullName)
Invoke-BuildTool "$tools/d8.bat" (@('--release', '--min-api', '24', '--lib', $platform, '--output', $dex) + $classFiles)
Push-Location $dex
try {
    Invoke-BuildTool "$tools/aapt.exe" @('add', $unsigned, 'classes.dex')
} finally {
    Pop-Location
}
Invoke-BuildTool "$tools/zipalign.exe" @('-f', '4', $unsigned, $aligned)

$keyDirectory = Join-Path $env:LOCALAPPDATA 'MovictelCRM'
New-Item -ItemType Directory -Force $keyDirectory | Out-Null
$keystore = Join-Path $keyDirectory 'local-apk.p12'
if (!(Test-Path -LiteralPath $keystore)) {
    Invoke-BuildTool 'keytool.exe' @('-genkeypair', '-keystore', $keystore, '-storetype', 'PKCS12',
        '-storepass', 'android', '-alias', 'movictel-local', '-keyalg', 'RSA', '-keysize', '2048',
        '-validity', '10000', '-dname', 'CN=Movictel CRM Local Build')
}
Invoke-BuildTool "$tools/apksigner.bat" @('sign', '--ks', $keystore, '--ks-pass', 'pass:android',
    '--ks-key-alias', 'movictel-local', '--out', $Output, $aligned)
Write-Output ([IO.Path]::GetFullPath($Output))
