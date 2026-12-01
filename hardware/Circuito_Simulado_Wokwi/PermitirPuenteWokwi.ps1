$ErrorActionPreference = 'Stop'
$node = (Get-Command node).Source
$rule = Get-NetFirewallRule -DisplayName 'VigiAire Wokwi LAN Bridge' -ErrorAction SilentlyContinue
if (-not $rule) {
    New-NetFirewallRule -DisplayName 'VigiAire Wokwi LAN Bridge' -Direction Inbound -Action Allow -Protocol TCP -LocalPort 18765 -Profile Any -RemoteAddress LocalSubnet -Program $node | Out-Null
}
Get-NetFirewallRule -DisplayName 'VigiAire Wokwi LAN Bridge' | Select-Object DisplayName,Enabled,Profile,Direction,Action
