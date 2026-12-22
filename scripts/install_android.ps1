$ErrorActionPreference = "Stop"

$Repo = "jiangziqing04-maker/Antigravity-Chinese-change"
$Pkg = "com.antigravity.chinesechange"
$Svc = "$Pkg/$Pkg.core.host.AgAccessibilityService"

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    throw "adb not found. Please install Android Platform-Tools and add it to PATH."
}

$Devices = adb devices | Select-String -Pattern "\tdevice$"
if (-not $Devices) {
    throw "No authorized Android device found via 'adb devices'."
}

$TempDir = Join-Path $env:TEMP ("Antigravity-Chinese-change-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $TempDir | Out-Null

try {
    Write-Host "Fetching latest release metadata from $Repo ..."
    $Release = Invoke-RestMethod -Uri "https://api.github.com/repos/$Repo/releases/latest" -Headers @{ "User-Agent" = "Antigravity-Chinese-change-installer" }
    $ApkAsset = $Release.assets | Where-Object { $_.name -like "*.apk" } | Select-Object -First 1
    $SumAsset = $Release.assets | Where-Object { $_.name -eq "SHA256SUMS.txt" } | Select-Object -First 1

    if (-not $ApkAsset -or -not $SumAsset) {
        throw "Could not find APK or SHA256SUMS.txt in the latest GitHub Release."
    }

    $ApkPath = Join-Path $TempDir $ApkAsset.name
    $SumPath = Join-Path $TempDir "SHA256SUMS.txt"

    Write-Host "Downloading $($ApkAsset.name) and SHA256SUMS.txt ..."
    Invoke-WebRequest -Uri $ApkAsset.browser_download_url -OutFile $ApkPath
    Invoke-WebRequest -Uri $SumAsset.browser_download_url -OutFile $SumPath

    Write-Host "Verifying SHA-256 checksum ..."
    $SumLine = Get-Content $SumPath | Where-Object { $_ -match [Regex]::Escape($ApkAsset.name) } | Select-Object -First 1
    if (-not $SumLine) {
        throw "APK filename not listed in SHA256SUMS.txt."
    }
    $Expected = ($SumLine -split "\s+")[0].ToLowerInvariant()
    $Actual = (Get-FileHash -Path $ApkPath -Algorithm SHA256).Hash.ToLowerInvariant()

    if ($Expected -ne $Actual) {
        throw "SHA-256 mismatch! expected=$Expected actual=$Actual"
    }
    Write-Host "SHA-256 verified: $Actual"

    Write-Host "Installing $($ApkAsset.name) ..."
    adb install -r $ApkPath

    Write-Host "Granting SYSTEM_ALERT_WINDOW permission ..."
    adb shell appops set $Pkg SYSTEM_ALERT_WINDOW allow

    Write-Host "Enabling Accessibility Service losslessly ..."
    $Current = (adb shell settings get secure enabled_accessibility_services).Trim()
    if ([string]::IsNullOrWhiteSpace($Current) -or $Current -eq "null") {
        $Next = $Svc
    } elseif ((":" + $Current + ":") -like "*:$Svc:*") {
        $Next = $Current
    } else {
        $Next = "$Current`:$Svc"
    }
    adb shell settings put secure enabled_accessibility_services $Next
    adb shell settings put secure accessibility_enabled 1

    Write-Host "Launching Antigravity Chinese change ..."
    adb shell am start -n "$Pkg/.ui.MainActivity" | Out-Null
    Write-Host "Done! Installed and configured $Pkg successfully."
} finally {
    if (Test-Path $TempDir) {
        Remove-Item -Path $TempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}
