param(
	[string]$Action = '',
	[int64]$PositionMs = 0
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

try {
	Add-Type -AssemblyName System.Runtime.WindowsRuntime

	$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
		$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
	} | Select-Object -First 1)

	function Await($WinRtTask, $ResultType) {
		$asTask = $asTaskGeneric.MakeGenericMethod($ResultType)
		$netTask = $asTask.Invoke($null, @($WinRtTask))
		if (-not $netTask.Wait(2500)) {
			throw 'WinRT timeout'
		}
		return $netTask.Result
	}

	[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null

	$manager = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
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
	if ($null -eq $session) {
		exit 0
	}

	switch ($Action) {
		'next' { Await ($session.TrySkipNextAsync()) ([bool]) | Out-Null }
		'previous' { Await ($session.TrySkipPreviousAsync()) ([bool]) | Out-Null }
		'toggle' { Await ($session.TryTogglePlayPauseAsync()) ([bool]) | Out-Null }
		'seek' {
			$ticks = [int64]$PositionMs * 10000
			Await ($session.TryChangePlaybackPositionAsync($ticks)) ([bool]) | Out-Null
		}
	}
} catch {
	exit 0
}
