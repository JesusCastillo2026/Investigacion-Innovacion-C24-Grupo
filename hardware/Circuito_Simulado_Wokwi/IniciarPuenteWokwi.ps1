$ErrorActionPreference = 'Stop'
$node = (Get-Command node).Source
$dir = Join-Path $PSScriptRoot 'visual'
$firmware = Join-Path $PSScriptRoot '.pio\build\esp32dev\firmware.bin'

if (-not (Test-Path $firmware)) {
    throw 'No se encontró el firmware local. Compila primero el proyecto PlatformIO; luego vuelve a iniciar el puente.'
}

if (-not (Test-Path "$dir/node_modules/playwright-core")) {
    npm ci --prefix $dir --ignore-scripts
    if ($LASTEXITCODE) { throw 'No se pudo preparar el control de Brave.' }
}

# ADB reverse remains optional for Android Studio. A real phone uses the LAN address below.
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if (Test-Path $adb) {
    foreach ($line in (& $adb devices)) {
        if ($line -match '^(\S+)\s+device$') {
            $serial = $Matches[1]
            & $adb -s $serial reverse tcp:18765 tcp:18765 | Out-Null
            if ($LASTEXITCODE) {
                Write-Warning "adb reverse no está disponible para $serial; el celular físico seguirá usando Wi-Fi."
            } else {
                Write-Host "Reenvío local preparado para $serial."
            }
        }
    }
}

$ipScript = "const o=require('os'); const xs=[...new Set(Object.values(o.networkInterfaces()).flat().filter(x=>x&&x.family==='IPv4'&&!x.internal).map(x=>x.address).filter(ip=>{const [a,b]=ip.split('.').map(Number);return a===10||(a===172&&b>=16&&b<=31)||(a===192&&b===168)}))]; console.log(xs.join(' '));"
$ips = @((& $node -e $ipScript).Trim() -split '\s+' | Where-Object { $_ })
if ($ips.Count -eq 0) {
    throw 'No se encontró una IP privada activa. Conecta la laptop a la misma red Wi-Fi del celular y vuelve a ejecutar este archivo.'
}

Write-Host "Conecta laptop y celular a la misma Wi-Fi. En VigiAire LCD configura una IP de laptop: $($ips -join ', ') (puerto 18765)."
Write-Host 'El celular físico no requiere cable USB.'

# Open only this local service, on Windows Private networks and devices on the local subnet.
try {
    $rule = Get-NetFirewallRule -DisplayName 'VigiAire Wokwi LAN Bridge' -ErrorAction SilentlyContinue
    if (-not $rule) {
        New-NetFirewallRule -DisplayName 'VigiAire Wokwi LAN Bridge' -Direction Inbound -Action Allow -Protocol TCP -LocalPort 18765 -Profile Any -RemoteAddress LocalSubnet -Program $node -ErrorAction Stop | Out-Null
        Write-Host 'Regla de firewall creada para el puerto del puente y solo la red local.'
    }
} catch {
    try {
        $reglaElevada = Join-Path $PSScriptRoot 'PermitirPuenteWokwi.ps1'
        $argumentos = "-NoProfile -ExecutionPolicy Bypass -File `"$reglaElevada`""
        $procesoAdmin = Start-Process -FilePath 'powershell.exe' -Verb RunAs -ArgumentList $argumentos -Wait -PassThru
        if ($procesoAdmin.ExitCode -ne 0) { throw 'No se instaló la regla de red.' }
        Write-Host 'Regla de firewall habilitada para la red local.'
    } catch {
        Write-Warning 'Windows no autorizó la regla del firewall. Si el celular no conecta, ejecuta PermitirPuenteWokwi.ps1 como administrador una vez.'
    }
}

$puenteActivo = $false
foreach ($ip in $ips) {
    try {
        $estado = Invoke-RestMethod "http://${ip}:18765/status" -TimeoutSec 2
        if ($null -ne $estado.running) { $puenteActivo = $true; break }
    } catch { }
}

if ($puenteActivo) {
    Write-Host "Puente Wokwi ya disponible por Wi-Fi en http://${ip}:18765."
    return
}

Start-Process $node -ArgumentList 'puente.cjs' -WorkingDirectory $dir -WindowStyle Hidden
Start-Sleep -Seconds 2
foreach ($ip in $ips) {
    try {
        $estado = Invoke-RestMethod "http://${ip}:18765/status" -TimeoutSec 2
        if ($null -ne $estado.running) {
            Write-Host "Puente Wokwi listo en http://${ip}:18765."
            break
        }
    } catch { }
}
