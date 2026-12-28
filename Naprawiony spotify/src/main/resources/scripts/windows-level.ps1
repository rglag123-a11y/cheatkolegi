$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

try {
	Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;

[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")]
class MMDeviceEnumeratorCom {}

[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDeviceEnumerator {
	int NotImpl1();
	[PreserveSig] int GetDefaultAudioEndpoint(int dataFlow, int role, out IMMDevice ppDevice);
}

[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDevice {
	[PreserveSig] int Activate(ref Guid iid, int dwClsCtx, IntPtr pActivationParams, [MarshalAs(UnmanagedType.IUnknown)] out object ppInterface);
}

[Guid("C02216F6-8C67-4B5B-9D00-D008E73E0064"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioMeterInformation {
	[PreserveSig] int GetPeakValue(out float pfPeak);
}

public static class SpotifyMusicMeter {
	public static float Peak() {
		var enumerator = (IMMDeviceEnumerator)(new MMDeviceEnumeratorCom());
		IMMDevice device;
		Marshal.ThrowExceptionForHR(enumerator.GetDefaultAudioEndpoint(0, 1, out device));
		Guid iid = typeof(IAudioMeterInformation).GUID;
		object meterObject;
		Marshal.ThrowExceptionForHR(device.Activate(ref iid, 23, IntPtr.Zero, out meterObject));
		var meter = (IAudioMeterInformation)meterObject;
		float peak;
		Marshal.ThrowExceptionForHR(meter.GetPeakValue(out peak));
		return peak;
	}
}
"@
} catch {
	while ($true) {
		Write-Output '0'
		Start-Sleep -Milliseconds 80
	}
}

while ($true) {
	try {
		$peak = [SpotifyMusicMeter]::Peak()
		Write-Output ($peak.ToString([Globalization.CultureInfo]::InvariantCulture))
	} catch {
		Write-Output '0'
	}
	Start-Sleep -Milliseconds 70
}
