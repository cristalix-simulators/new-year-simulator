param(
    [switch]$Mod,
    [switch]$Plugin,
    [switch]$Refresh,
    [switch]$BuildOnly,
    [switch]$DeployOnly,
    [switch]$Help
)

$ErrorActionPreference = "Stop"
if ($Help) {
    Write-Host @"

New Year Simulator Deploy

Usage:
  .\deploy.ps1 [options]

Options:
  -Mod          Build/deploy only mod
  -Plugin       Build/deploy only plugin
  -Refresh      Use Gradle --refresh-dependencies
  -BuildOnly    Build without deploying
  -DeployOnly   Deploy existing JARs without building
  -Help         Show this help

Examples:
  .\deploy.ps1
      Build and deploy mod + plugin

  .\deploy.ps1 -Mod
      Build and deploy mod

  .\deploy.ps1 -Plugin
      Build and deploy plugin

  .\deploy.ps1 -Refresh
      Build and deploy mod + plugin with --refresh-dependencies

  .\deploy.ps1 -Mod -Refresh
      Build and deploy mod with --refresh-dependencies

  .\deploy.ps1 -Plugin -Refresh
      Build and deploy plugin with --refresh-dependencies

  .\deploy.ps1 -BuildOnly
      Build mod + plugin without deploying

  .\deploy.ps1 -Mod -BuildOnly
      Build only mod

  .\deploy.ps1 -Plugin -BuildOnly
      Build only plugin

  .\deploy.ps1 -DeployOnly
      Deploy existing mod + plugin JARs

  .\deploy.ps1 -Mod -DeployOnly
      Deploy existing mod JAR

  .\deploy.ps1 -Plugin -DeployOnly
      Deploy existing plugin JAR

"@
    exit 0
}

$Server = "jhonnik@mokou.dedi.c7x.dev"
$ServerDir = "~/new-year-server"

$ModJar = ".\mod\build\libs\mod-bundle-1.0.0-SNAPSHOT.jar"
$PluginJar = ".\plugin\build\libs\NewYear.jar"

if ($BuildOnly -and $DeployOnly) {
    Write-Host "Cannot use -BuildOnly and -DeployOnly together."
    exit 1
}

if ($DeployOnly -and $Refresh) {
    Write-Host "-Refresh cannot be used with -DeployOnly."
    exit 1
}

if (-not $Mod -and -not $Plugin) {
    $Mod = $true
    $Plugin = $true
}

function Check-ExitCode {
    param([string]$Message)

    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Host $Message
        exit $LASTEXITCODE
    }
}

if (-not $DeployOnly) {
    $GradleArgs = @()

    if ($Refresh) {
        $GradleArgs += "--refresh-dependencies"
    }

    if ($Mod) {
        $GradleArgs += ":mod:clean"
        $GradleArgs += ":mod:build"
    }

    if ($Plugin) {
        $GradleArgs += ":plugin:clean"
        $GradleArgs += ":plugin:build"
    }

    Write-Host ""
    Write-Host "Building..."
    Write-Host ".\gradlew.bat $($GradleArgs -join ' ')"
    Write-Host ""

    & .\gradlew.bat @GradleArgs
    Check-ExitCode "Build failed."
}

if (-not $BuildOnly) {
    if ($Mod) {
        if (-not (Test-Path $ModJar)) {
            Write-Host "Mod JAR not found: $ModJar"
            exit 1
        }

        Write-Host ""
        Write-Host "Deploying mod..."

        scp $ModJar "${Server}:${ServerDir}/mods/NewYearSimulator.jar"
        Check-ExitCode "Mod deploy failed."
    }

    if ($Plugin) {
        if (-not (Test-Path $PluginJar)) {
            Write-Host "Plugin JAR not found: $PluginJar"
            exit 1
        }

        Write-Host ""
        Write-Host "Deploying plugin..."

        scp $PluginJar "${Server}:${ServerDir}/plugins/NewYear.jar"
        Check-ExitCode "Plugin deploy failed."
    }
}

Write-Host ""
Write-Host "Done."