# Starts the built FreeMind (bin\dist) with a throw-away home folder inside
# bin\, waits, saves a screenshot of the FreeMind window only, then closes it.
param(
  [string]$LookAndFeel = '',
  [string]$Out = 'smoke',
  [int]$Seconds = 15,
  [string]$Map = ''
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $root 'bin\dist'
$fmHome = Join-Path $root "bin\home-$Out"
Remove-Item -Recurse -Force $fmHome -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force (Join-Path $fmHome '.freemind') | Out-Null
if ($LookAndFeel) {
  Set-Content -Encoding ascii (Join-Path $fmHome '.freemind\auto.properties') "lookandfeel=$LookAndFeel"
}
$cp = 'lib\freemind.jar;lib\forms-1.0.5.jar;lib\jibx\jibx-run.jar;lib\jibx\xpp3.jar;lib\bindings.jar;lib\xalan.jar;lib\serializer.jar;lib\xml-apis.jar;lib\xercesImpl.jar;lib\jortho.jar;lib\flatlaf-3.8.jar;lib\flatlaf-extras-3.8.jar;lib\jsvg-2.2.0.jar'
$log = Join-Path $root "bin\$Out.log"
$javaArgs = @('-Djava.security.manager=allow', "-Duser.home=$fmHome",
  '-Xmx512M', '-Xss8M', '-cp', $cp, 'freemind.main.FreeMindStarter')
if ($Map) { $javaArgs += $Map }
$p = Start-Process java -WorkingDirectory $dist -PassThru -RedirectStandardError $log -ArgumentList $javaArgs

Add-Type -AssemblyName System.Drawing
Add-Type @'
using System; using System.Runtime.InteropServices;
public static class W {
  [StructLayout(LayoutKind.Sequential)] public struct R { public int L, T, Rt, B; }
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out R r);
  [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
  [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr h, int c);
}
'@
$deadline = (Get-Date).AddSeconds($Seconds)
$win = $null
while ((Get-Date) -lt $deadline) {
  Start-Sleep -Milliseconds 500
  $win = Get-Process java, javaw -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowTitle -like '*FreeMind*' -and $_.MainWindowTitle -notlike '*Splash*' } |
    Select-Object -First 1
  if ($win -and $win.MainWindowTitle -like '*Map*') { break }
}
if (-not $win) { Stop-Process -Id $p.Id -Force; throw 'FreeMind window did not appear' }
Start-Sleep -Seconds 3
[W]::ShowWindow($win.MainWindowHandle, 9) | Out-Null
[W]::SetForegroundWindow($win.MainWindowHandle) | Out-Null
Start-Sleep -Milliseconds 800
$r = New-Object W+R
[W]::GetWindowRect($win.MainWindowHandle, [ref]$r) | Out-Null
$w = $r.Rt - $r.L; $h = $r.B - $r.T
$bmp = New-Object System.Drawing.Bitmap $w, $h
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.CopyFromScreen($r.L, $r.T, 0, 0, (New-Object System.Drawing.Size $w, $h))
$png = Join-Path $root "bin\$Out.png"
$bmp.Save($png); $g.Dispose(); $bmp.Dispose()
"title=$($win.MainWindowTitle) size=${w}x$h png=$png"
Stop-Process -Id $win.Id -Force
