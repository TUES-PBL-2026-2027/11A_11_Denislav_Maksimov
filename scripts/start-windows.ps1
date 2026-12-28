# Starts the clinic with the demo accounts and opens it in the browser. Run it through start.bat.
# It does the same as start.command on Mac and Linux.
# Keep this file in UTF-8 with BOM: Windows PowerShell 5.1 needs it to read the Bulgarian text.
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)

$port = if ($env:PORT) { [int]$env:PORT } else { 8080 }
$url = "http://localhost:$port"
$jar = "target/clinic-1.0.0.jar"
$database = "data/demo"
$keyFile = "data/demo.key"
$keyBytes = 32
$minJava = 21
$startTimeoutSeconds = 60

function Stop-WithMessage([string]$message) {
    Write-Host $message
    exit 1
}

function Test-ClinicRunning {
    try {
        return (Invoke-WebRequest "$url/login" -UseBasicParsing -TimeoutSec 2).Content.Contains("Клиника")
    } catch {
        return $false # nothing answers yet, or another program does
    }
}

function Test-PortTaken {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $client.Connect("localhost", $port)
        return $true
    } catch {
        return $false # nobody listens on the port
    } finally {
        $client.Dispose()
    }
}

function Get-JavaVersion {
    $text = (cmd /c "java -version 2>&1") -join " "
    if ($text -match 'version "(\d+)') { return [int]$Matches[1] }
    return 0
}

function Test-BuildNeeded {
    if (-not (Test-Path $jar)) { return $true }
    $built = (Get-Item $jar).LastWriteTime
    $newer = Get-ChildItem src, pom.xml -Recurse -File | Where-Object { $_.LastWriteTime -gt $built }
    return [bool]$newer
}

# The key encrypts the personal numbers, so the same one is needed every time. It stays in data/, outside Git.
function Get-CryptoKey {
    New-Item -ItemType Directory -Force data | Out-Null
    if (-not (Test-Path $keyFile)) {
        if (Test-Path "$database.mv.db") {
            Stop-WithMessage "Има база $database.mv.db, но липсва ключът ѝ $keyFile. Запиши в този файл ключа, с който базата е създадена, и пусни пак."
        }
        $bytes = New-Object byte[] $keyBytes
        [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $hex = ($bytes | ForEach-Object { $_.ToString("x2") }) -join ""
        Set-Content $keyFile $hex -Encoding Ascii
    }
    return (Get-Content $keyFile -Raw).Trim()
}

if (Test-ClinicRunning) {
    Write-Host "Клиниката вече работи на $url"
    Start-Process $url
    exit 0
}
if (Test-PortTaken) {
    Stop-WithMessage "Порт $port се ползва от друга програма. Спри я, или в cmd напиши: set PORT=8081 и после start.bat"
}
if ((Get-JavaVersion) -lt $minJava) {
    Stop-WithMessage "Трябва Java $minJava или по-нова: https://adoptium.net"
}
if (Test-BuildNeeded) {
    Write-Host "Сглобявам проекта..."
    & .\mvnw.cmd -q clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { Stop-WithMessage "Проектът не можа да се сглоби. Причината е в редовете по-горе." }
}

$env:PORT = "$port"
$env:CLINIC_BASE_URL = $url
$env:CLINIC_CRYPTO_KEY = Get-CryptoKey
$env:CLINIC_ADMIN_PASSWORD = "demo-admin-2026"

Write-Host @"

  Клиника: $url

  patient1     demo-patient-2026
  reception1   demo-reception-2026
  doctor1      demo-doctor-2026
  nurse1       demo-nurse-2026
  cashier1     demo-cashier-2026
  admin        demo-admin-2026

  Браузърът ще се отвори сам. Спиране: Ctrl + C или затвори прозореца.

"@

$arguments = "-Dstdout.encoding=UTF-8", "-jar", $jar, "--spring.profiles.active=demo",
    "--spring.datasource.url=jdbc:h2:file:./$database", "--logging.level.root=WARN"
$clinic = Start-Process java -ArgumentList $arguments -NoNewWindow -PassThru
try {
    $deadline = (Get-Date).AddSeconds($startTimeoutSeconds)
    while (-not $clinic.HasExited -and (Get-Date) -lt $deadline) {
        if (Test-ClinicRunning) {
            Start-Process $url
            break
        }
        Start-Sleep -Seconds 1
    }
    Wait-Process -InputObject $clinic
} finally {
    if (-not $clinic.HasExited) { $clinic.Kill() }
}
if ($clinic.ExitCode -ne 0) { Stop-WithMessage "Клиниката спря. Ако не си я спрял ти, причината е в редовете по-горе." }
