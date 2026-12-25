# Builds the debug APK for Medical Store Manager (requires JDK 17+ and Android SDK)
$ErrorActionPreference = "Stop"

Write-Host "=== Medical Store Manager - APK Builder ===" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: Java JDK 17+ is not installed or not in PATH." -ForegroundColor Red
    Write-Host "Install Android Studio OR install JDK 17+ & Android SDK first." -ForegroundColor Yellow
    exit 1
}

if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT) {
    $defaultSdk = "$env:LOCALAPPDATA\Android\Sdk"
    if (Test-Path $defaultSdk) {
        $env:ANDROID_HOME = $defaultSdk
        Write-Host "Using Android SDK at: $defaultSdk" -ForegroundColor Green
    } else {
        Write-Host "ERROR: Android SDK not found. Set ANDROID_HOME or open this folder in Android Studio." -ForegroundColor Red
        exit 1
    }
}

$gradleCmd = if (Test-Path ".\gradlew.bat") { ".\gradlew.bat" } elseif (Get-Command gradle -ErrorAction SilentlyContinue) { "gradle" } else { $null }
if (-not $gradleCmd) {
    Write-Host "ERROR: Open this folder in Android Studio once so Gradle syncs and creates the wrapper, OR install Gradle." -ForegroundColor Red
    exit 1
}

& $gradleCmd testDebugUnitTest assembleDebug

$apkPath = ".\app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apkPath) {
    Write-Host "`nSUCCESS! APK built at: $apkPath" -ForegroundColor Green
} else {
    Write-Host "`nBuild finished, check output above for APK location." -ForegroundColor Yellow
}
