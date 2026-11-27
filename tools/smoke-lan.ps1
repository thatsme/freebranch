# Two FreeBranch instances on this computer sharing a map (loopback only: no firewall
# question). Starts a host (sharing -Map) and a guest (joining it), types
# -Keys into the host (only when its window is in front), then saves
# screenshots of both windows as bin\lan-host.png and bin\lan-guest.png and
# closes both. Each instance has its own throw-away home folder in bin\.
param(
  [string]$Dist = 'bin\dist-lan2',
  [string]$Map = '',
  [string[]]$Keys = @(),
  # keys typed into the guest instead (after the host keys)
  [string[]]$GuestKeys = @(),
  [int]$Wait = 14,
  # text of a node each side adds by itself (no keys needed)
  [switch]$AutoEdit,
  # extra JVM arguments for the guest (e.g. '-Dstartup_groovy_script=...')
  [string[]]$GuestJvmArgs = @(),
  # extra preferences for the guest's auto.properties ("key=value")
  [string[]]$GuestPrefs = @()
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $root $Dist
$cp = 'lib\freebranch.jar;lib\forms-1.0.5.jar;lib\jibx\jibx-run.jar;lib\jibx\xpp3.jar;lib\bindings.jar;lib\xalan.jar;lib\serializer.jar;lib\xml-apis.jar;lib\xercesImpl.jar;lib\jortho.jar;lib\flatlaf-3.8.jar;lib\flatlaf-extras-3.8.jar;lib\jsvg-2.2.0.jar'
Add-Type -AssemblyName System.Drawing, System.Windows.Forms
Add-Type @'
using System; using System.Runtime.InteropServices;
public static class L {
  [StructLayout(LayoutKind.Sequential)] public struct R { public int L, T, Rt, B; }
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out R r);
  [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
  [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int c);
  [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
  [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr hdc, uint flags);
}
'@
$homes = @{ host = Join-Path $root 'bin\home-lanhost'; guest = Join-Path $root 'bin\home-languest' }
foreach ($h in $homes.Values) {
  Remove-Item -Recurse -Force $h -ErrorAction SilentlyContinue
  New-Item -ItemType Directory -Force (Join-Path $h '.freemind') | Out-Null
  Set-Content -Encoding ascii (Join-Path $h '.freemind\auto.properties') 'lookandfeel=flatlight'
}
if ($GuestPrefs.Count) {
  Add-Content -Encoding ascii (Join-Path $homes['guest'] '.freemind\auto.properties') $GuestPrefs
}
function Start-FM($who, $extra) {
  $args = @('-Djava.security.manager=allow', "-Duser.home=$($homes[$who])", '-Xmx512M', '-Xss8M') + $extra + @('-cp', $cp, 'freebranch.main.FreeMindStarter')
  Start-Process java -WorkingDirectory $dist -ArgumentList $args -RedirectStandardError (Join-Path $root "bin\lan-$who.log") | Out-Null
}
function Get-Ids($who) {
  Get-CimInstance Win32_Process -Filter "Name='java.exe' or Name='javaw.exe'" |
    Where-Object { $_.CommandLine -and $_.CommandLine.Contains("-Duser.home=$($homes[$who])") } |
    ForEach-Object { $_.ProcessId }
}
function Get-Window($who) {
  Get-Process -Id @(Get-Ids $who) -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowTitle -like '*FreeBranch*' } | Select-Object -First 1
}
function Stop-All { foreach ($w in 'host','guest') { $i = @(Get-Ids $w); if ($i.Count) { Stop-Process -Id $i -Force -ErrorAction SilentlyContinue } } }
function Send-To($who, $keys) {
  $win = Get-Window $who
  [L]::ShowWindow($win.MainWindowHandle, 9) | Out-Null
  [L]::SetForegroundWindow($win.MainWindowHandle) | Out-Null
  Start-Sleep -Milliseconds 800
  foreach ($k in $keys) {
    $fg = [uint32]0
    [L]::GetWindowThreadProcessId([L]::GetForegroundWindow(), [ref]$fg) | Out-Null
    if (@(Get-Ids $who) -notcontains [int]$fg) { Stop-All; throw "The $who window is not in front; no keys sent." }
    [System.Windows.Forms.SendKeys]::SendWait($k)
    Start-Sleep -Milliseconds 700
  }
}
function Save-Shot($who) {
  $win = Get-Window $who
  $r = New-Object L+R
  [L]::GetWindowRect($win.MainWindowHandle, [ref]$r) | Out-Null
  $bmp = New-Object System.Drawing.Bitmap ($r.Rt - $r.L), ($r.B - $r.T)
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $hdc = $g.GetHdc(); [L]::PrintWindow($win.MainWindowHandle, $hdc, 2) | Out-Null; $g.ReleaseHdc($hdc)
  $png = Join-Path $root "bin\lan-$who.png"; $bmp.Save($png); $g.Dispose(); $bmp.Dispose()
  "$who window: $($win.MainWindowTitle) -> $png"
}
try {
  $hostArgs = @('-Dfreemind.lan.share=test1234', '-Dfreemind.lan.bind=127.0.0.1', '-Dfreemind.lan.port=47790')
  $guestArgs = @('-Dfreemind.lan.join=test1234', '-Dfreemind.lan.address=127.0.0.1:47790')
  $guestArgs += $GuestJvmArgs
  if ($AutoEdit) { $hostArgs += '-Dfreemind.lan.edit=Edit-from-host'; $guestArgs += '-Dfreemind.lan.edit=Edit-from-guest' }
  $mapArg = @(); if ($Map) { $mapArg = @($Map) }
  $a = @('-Djava.security.manager=allow', "-Duser.home=$($homes['host'])", '-Xmx512M', '-Xss8M') + $hostArgs + @('-cp', $cp, 'freebranch.main.FreeMindStarter') + $mapArg
  Start-Process java -WorkingDirectory $dist -ArgumentList $a -RedirectStandardError (Join-Path $root 'bin\lan-host.log') | Out-Null
  Start-Sleep -Seconds 8
  Start-FM 'guest' $guestArgs
  Start-Sleep -Seconds $Wait
  if ($Keys.Count) { Send-To 'host' $Keys; Start-Sleep -Seconds 3 }
  if ($GuestKeys.Count) { Send-To 'guest' $GuestKeys; Start-Sleep -Seconds 3 }
  Save-Shot 'host'
  Save-Shot 'guest'
} finally {
  Stop-All
}
