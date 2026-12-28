$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime

$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
	$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
} | Select-Object -First 1)

function Await($WinRtTask, $ResultType) {
	$asTask = $asTaskGeneric.MakeGenericMethod($ResultType)
	$netTask = $asTask.Invoke($null, @($WinRtTask))
	if (-not $netTask.Wait(2000)) {
		throw 'WinRT timeout'
	}
	return $netTask.Result
}

[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null
[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null

$manager = $null

while ($true) {
	$result = [ordered]@{
		title = ''
		artist = ''
		album = ''
		playing = $false
		positionMs = 0
		durationMs = 0
		source = ''
	}
	try {
		if ($null -eq $manager) {
			$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
		}
		$session = $null
		try {
			foreach ($candidate in @($manager.GetSessions())) {
				$id = [string]$candidate.SourceAppUserModelId
				if ($id -match 'Spotify') {
					$session = $candidate
					break
				}
			}
		} catch {
			$session = $null
		}
		if ($null -eq $session) {
			$session = $manager.GetCurrentSession()
		}
		if ($null -ne $session) {
			$props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
			$playback = $session.GetPlaybackInfo()
			$timeline = $session.GetTimelineProperties()
			$result.title = [string]$props.Title
			$result.artist = [string]$props.Artist
			$result.album = [string]$props.AlbumTitle
			$result.source = [string]$session.SourceAppUserModelId
			$result.playing = ($playback.PlaybackStatus.ToString() -eq 'Playing')
			if ($null -ne $timeline) {
				$result.positionMs = [int64]$timeline.Position.TotalMilliseconds
				$result.durationMs = [int64]$timeline.EndTime.TotalMilliseconds
			}
		}
	} catch {
		$manager = $null
		$result.title = ''
		$result.artist = ''
	}
	$result | ConvertTo-Json -Compress
	Start-Sleep -Milliseconds 400
}
