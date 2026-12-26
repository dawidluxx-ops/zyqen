param([int]$GamePid)
# Odczytuje z Windowsa, co gra w Spotify. Niczego nie zmienia i nigdzie nie wysyla.
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    $task.Wait(-1) | Out-Null
    $task.Result
}
$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
$manager = Await ($managerType::RequestAsync()) $managerType

while (Get-Process -Id $GamePid -ErrorAction SilentlyContinue) {
    $line = 'none'
    try {
        $s = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
        if ($s) {
            $p = Await ($s.TryGetMediaPropertiesAsync()) $propsType
            $t = $s.GetTimelineProperties()
            $playing = $s.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'
            $pos = $t.Position.TotalMilliseconds
            if ($playing) { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds }
            if ($p.Title) {
                $line = @(($p.Title -replace "`t", ' '), ($p.Artist -replace "`t", ' '),
                    [long]$pos, [long]$t.EndTime.TotalMilliseconds, [int]$playing) -join "`t"
            }
        }
    } catch { }
    [Console]::Out.WriteLine($line)
    [Console]::Out.Flush()
    Start-Sleep -Milliseconds 500
}
