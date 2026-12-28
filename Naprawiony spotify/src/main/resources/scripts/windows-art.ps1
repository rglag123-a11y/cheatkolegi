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
		if (-not $netTask.Wait(2000)) {
			throw 'WinRT timeout'
		}
		return $netTask.Result
	}

	[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null
	[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null
	[Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null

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

	$props = Await ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
	if ($null -eq $props.Thumbnail) {
		exit 0
	}

	$stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
	if ($null -eq $stream) {
		exit 0
	}

	$asStreamMethod = ([System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object {
		$_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1
	} | Select-Object -First 1)
	if ($null -eq $asStreamMethod) {
		exit 0
	}

	$netStream = $asStreamMethod.Invoke($null, @($stream))
	$memory = New-Object System.IO.MemoryStream
	$netStream.CopyTo($memory)
	$bytes = $memory.ToArray()
	$netStream.Dispose()
	$memory.Dispose()
	$stream.Dispose()

	if ($bytes.Length -lt 32) {
		exit 0
	}

	$artPath = Join-Path $env:TEMP 'spotifymusic-cover.bin'
	[System.IO.File]::WriteAllBytes($artPath, $bytes)
	Write-Output $artPath
} catch {
	exit 0
}
