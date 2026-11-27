# Starts the built FreeBranch (bin\dist) with a throw-away home folder inside
# bin\, waits, saves a screenshot of the FreeBranch window only, then closes it.
param(
  [string]$LookAndFeel = '',
  [string]$Out = 'smoke',
  [int]$Seconds = 15,
  [string]$Map = '',
  [string]$Dist = 'bin\dist',
  # Optional SendKeys sequence typed into the test window before the
  # screenshot (e.g. '^+p' then text). Sent only while that window is the
  # foreground window.
  [string[]]$Keys = @(),
  # Optional folder whose files are copied into the test's .freemind
  # folder before starting (e.g. leftover automatic saves).
  [string]$Seed = '',
  # Extra JVM arguments, e.g. '-Dstartup_groovy_script=D:\x.groovy'
  [string[]]$JvmArgs = @(),
  # Extra preferences for the test's auto.properties ("key=value")
  [string[]]$Prefs = @(),
  # Title pattern of another window of the test process to capture
  # instead of the main window (e.g. 'Property table*')
  [string]$Capture = ''
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $root $Dist
$fmHome = Join-Path $root "bin\home-$Out"
Remove-Item -Recurse -Force $fmHome -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force (Join-Path $fmHome '.freemind') | Out-Null
if ($Seed) {
  Get-ChildItem $Seed | ForEach-Object {
    Copy-Item $_.FullName (Join-Path $fmHome '.freemind')
    # keep modification times (they decide what is offered)
    (Get-Item (Join-Path (Join-Path $fmHome '.freemind') $_.Name)).LastWriteTime = $_.LastWriteTime
  }
}
$prefLines = @()
if ($LookAndFeel) { $prefLines += "lookandfeel=$LookAndFeel" }
$prefLines += $Prefs
if ($prefLines.Count -gt 0) {
  Set-Content -Encoding ascii (Join-Path $fmHome '.freemind\auto.properties') $prefLines
}
$cp = 'lib\freebranch.jar;lib\forms-1.0.5.jar;lib\jibx\jibx-run.jar;lib\jibx\xpp3.jar;lib\bindings.jar;lib\xalan.jar;lib\serializer.jar;lib\xml-apis.jar;lib\xercesImpl.jar;lib\jortho.jar;lib\flatlaf-3.8.jar;lib\flatlaf-extras-3.8.jar;lib\jsvg-2.2.0.jar'
$log = Join-Path $root "bin\$Out.log"
$javaArgs = @('-Djava.security.manager=allow', "-Duser.home=$fmHome",
  '-Xmx512M', '-Xss8M') + $JvmArgs + @('-cp', $cp, 'freebranch.main.FreeMindStarter')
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
  [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
  [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr hdc, uint flags);
  public delegate bool EnumProc(IntPtr h, IntPtr l);
  [DllImport("user32.dll")] public static extern bool EnumWindows(EnumProc f, IntPtr l);
  [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr h);
  [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern int GetWindowText(IntPtr h, System.Text.StringBuilder s, int n);
  public static System.Collections.Generic.List<IntPtr> Visible(uint pid) {
    var found = new System.Collections.Generic.List<IntPtr>();
    EnumWindows((h, l) => { uint p; GetWindowThreadProcessId(h, out p);
      if (p == pid && IsWindowVisible(h)) found.Add(h); return true; }, IntPtr.Zero);
    return found;
  }
  public static string Title(IntPtr h) { var b = new System.Text.StringBuilder(512); GetWindowText(h, b, 512); return b.ToString(); }
}
'@
# Only ever touch the JVMs started here: they are the ones whose command
# line contains this run's private home folder. (The java.exe launcher may
# start a second JVM process, so match by command line, not by $p.Id.)
function Get-OwnJavaIds {
  Get-CimInstance Win32_Process -Filter "Name='java.exe' or Name='javaw.exe'" |
    Where-Object { $_.CommandLine -and $_.CommandLine.Contains("-Duser.home=$fmHome") } |
    ForEach-Object { $_.ProcessId }
}
function Stop-OwnJava {
  $ids = @(Get-OwnJavaIds)
  if ($ids.Count -gt 0) { Stop-Process -Id $ids -Force -ErrorAction SilentlyContinue }
}
$deadline = (Get-Date).AddSeconds($Seconds)
$win = $null
while ((Get-Date) -lt $deadline) {
  Start-Sleep -Milliseconds 500
  $own = @(Get-OwnJavaIds)
  $win = Get-Process -Id $own -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowTitle -like '*FreeBranch*' -and $_.MainWindowTitle -notlike '*Splash*' } |
    Select-Object -First 1
  if ($win -and $win.MainWindowTitle -like '*Map*') { break }
}
if (-not $win) { Stop-OwnJava; throw 'FreeBranch window did not appear' }
Start-Sleep -Seconds 3
[W]::ShowWindow($win.MainWindowHandle, 9) | Out-Null
[W]::SetForegroundWindow($win.MainWindowHandle) | Out-Null
Start-Sleep -Milliseconds 800
if ($Keys.Count -gt 0) {
  Add-Type -AssemblyName System.Windows.Forms
  foreach ($k in $Keys) {
    # never type into anything but our own test process
    $fgPid = [uint32]0
    [W]::GetWindowThreadProcessId([W]::GetForegroundWindow(), [ref]$fgPid) | Out-Null
    if (@(Get-OwnJavaIds) -notcontains [int]$fgPid) {
      Stop-OwnJava
      throw "Test window is not in the foreground; no keys sent."
    }
    [System.Windows.Forms.SendKeys]::SendWait($k)
    Start-Sleep -Milliseconds 600
  }
}
$hwnd = $win.MainWindowHandle
if ($Capture) {
  Start-Sleep -Milliseconds 800
  $hwnd = [IntPtr]::Zero
  foreach ($id in @(Get-OwnJavaIds)) {
    foreach ($h in [W]::Visible([uint32]$id)) {
      $t = [W]::Title($h)
      if ($t) { "window: $t" }
      # windows come topmost first: take the first match
      if ($hwnd -eq [IntPtr]::Zero -and $t -like $Capture) { $hwnd = $h }
    }
  }
  if ($hwnd -eq [IntPtr]::Zero) { Stop-OwnJava; throw "No window like '$Capture'" }
}
$r = New-Object W+R
[W]::GetWindowRect($hwnd, [ref]$r) | Out-Null
$w = $r.Rt - $r.L; $h = $r.B - $r.T
$bmp = New-Object System.Drawing.Bitmap $w, $h
$g = [System.Drawing.Graphics]::FromImage($bmp)
# the window draws itself (works even when other windows cover it)
$hdc = $g.GetHdc()
[W]::PrintWindow($hwnd, $hdc, 2) | Out-Null
$g.ReleaseHdc($hdc)
$png = Join-Path $root "bin\$Out.png"
$bmp.Save($png); $g.Dispose(); $bmp.Dispose()
"title=$($win.MainWindowTitle) size=${w}x$h png=$png"
Stop-OwnJava
