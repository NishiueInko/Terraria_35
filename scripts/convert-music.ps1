# Converts the local soundtrack with Windows Media Foundation.
$ErrorActionPreference = 'Stop'

if (-not ('Wave2MusicConverter' -as [type])) {
    Add-Type -TypeDefinition @'
using System;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading;

public static class Wave2MusicConverter
{
    const uint FirstAudioStream = 0xfffffffd;
    const int SampleRate = 22050;

    [StructLayout(LayoutKind.Sequential, Pack = 2)]
    struct WaveFormat
    {
        public ushort Tag, Channels;
        public uint SampleRate, ByteRate;
        public ushort BlockAlign, Bits, ExtraSize;
    }

    [DllImport("ole32.dll")] static extern int CoInitializeEx(IntPtr reserved, uint apartment);
    [DllImport("ole32.dll")] static extern void CoUninitialize();
    [DllImport("mfplat.dll")] static extern int MFStartup(uint version, uint flags);
    [DllImport("mfplat.dll")] static extern int MFShutdown();
    [DllImport("mfplat.dll")] static extern int MFCreateMediaType(out IntPtr type);
    [DllImport("mfplat.dll")] static extern int MFInitMediaTypeFromWaveFormatEx(
        IntPtr mediaType, ref WaveFormat format, int formatSize);
    [DllImport("mfplat.dll")] static extern int MFCreateWaveFormatExFromMFMediaType(
        IntPtr mediaType, out IntPtr format, out int formatSize, uint flags);
    [DllImport("mfreadwrite.dll", CharSet = CharSet.Unicode, ExactSpelling = true)]
    static extern int MFCreateSourceReaderFromURL(string source, IntPtr attributes, out IntPtr reader);

    delegate int SetCurrentMediaType(IntPtr self, uint stream, IntPtr reserved, IntPtr type);
    delegate int GetCurrentMediaType(IntPtr self, uint stream, out IntPtr type);
    delegate int ReadSample(IntPtr self, uint stream, uint controlFlags, out uint actualStream,
        out uint flags, out long timestamp, out IntPtr sample);
    delegate int ConvertToContiguousBuffer(IntPtr self, out IntPtr buffer);
    delegate int LockBuffer(IntPtr self, out IntPtr bytes, IntPtr maxLength, out int length);
    delegate int UnlockBuffer(IntPtr self);

    // COM method slots include IUnknown and any inherited IMFAttributes methods.
    static T Method<T>(IntPtr instance, int slot) where T : class
    {
        IntPtr address = Marshal.ReadIntPtr(Marshal.ReadIntPtr(instance), slot * IntPtr.Size);
        return (T)(object)Marshal.GetDelegateForFunctionPointer(address, typeof(T));
    }

    public static void Convert(string source, string destination)
    {
        uint apartment = Thread.CurrentThread.GetApartmentState() == ApartmentState.STA ? 2u : 0u;
        Marshal.ThrowExceptionForHR(CoInitializeEx(IntPtr.Zero, apartment));
        try
        {
            Marshal.ThrowExceptionForHR(MFStartup(0x00020070, 0));
            try { ConvertFile(source, destination); }
            finally { MFShutdown(); }
        }
        finally { CoUninitialize(); }
    }

    static void ConvertFile(string source, string destination)
    {
        IntPtr reader;
        Marshal.ThrowExceptionForHR(MFCreateSourceReaderFromURL(source, IntPtr.Zero, out reader));
        try
        {
            IntPtr mediaType;
            Marshal.ThrowExceptionForHR(MFCreateMediaType(out mediaType));
            try
            {
                var format = new WaveFormat {
                    Tag = 1, Channels = 1, SampleRate = SampleRate, ByteRate = SampleRate * 2,
                    BlockAlign = 2, Bits = 16
                };
                Marshal.ThrowExceptionForHR(MFInitMediaTypeFromWaveFormatEx(
                    mediaType, ref format, Marshal.SizeOf(typeof(WaveFormat))));
                Marshal.ThrowExceptionForHR(Method<SetCurrentMediaType>(reader, 7)(
                    reader, FirstAudioStream, IntPtr.Zero, mediaType));
            }
            finally { Marshal.Release(mediaType); }

            CheckFormat(reader);
            ReadSample read = Method<ReadSample>(reader, 9);
            byte[] bytes = new byte[8192];
            using (var output = new BinaryWriter(new FileStream(destination, FileMode.CreateNew)))
            {
                output.BaseStream.Position = 44;
                uint flags;
                do
                {
                    uint stream;
                    long timestamp;
                    IntPtr sample;
                    Marshal.ThrowExceptionForHR(read(reader, FirstAudioStream, 0,
                        out stream, out flags, out timestamp, out sample));
                    try
                    {
                        if ((flags & 1) != 0) throw new InvalidDataException("Error decoding " + source);
                        if ((flags & 32) != 0) CheckFormat(reader);
                        if (sample != IntPtr.Zero) WriteSample(sample, bytes, output);
                    }
                    finally { if (sample != IntPtr.Zero) Marshal.Release(sample); }
                } while ((flags & 2) == 0);

                if (output.BaseStream.Length <= 44) throw new InvalidDataException("No audio samples in " + source);
                uint size = checked((uint)(output.BaseStream.Length - 44));
                output.BaseStream.Position = 0;
                output.Write(0x46464952); // RIFF
                output.Write(checked(36u + size));
                output.Write(0x45564157); // WAVE
                output.Write(0x20746D66); // fmt
                output.Write(16);
                output.Write((ushort)1);
                output.Write((ushort)1);
                output.Write(SampleRate);
                output.Write(SampleRate * 2);
                output.Write((ushort)2);
                output.Write((ushort)16);
                output.Write(0x61746164); // data
                output.Write(size);
            }
        }
        finally { Marshal.Release(reader); }
    }

    static void CheckFormat(IntPtr reader)
    {
        IntPtr type;
        Marshal.ThrowExceptionForHR(Method<GetCurrentMediaType>(reader, 6)(
            reader, FirstAudioStream, out type));
        try
        {
            IntPtr wave;
            int size;
            Marshal.ThrowExceptionForHR(MFCreateWaveFormatExFromMFMediaType(type, out wave, out size, 0));
            try
            {
                var format = (WaveFormat)Marshal.PtrToStructure(wave, typeof(WaveFormat));
                if (format.SampleRate != SampleRate || format.Channels != 1 || format.Bits != 16)
                    throw new InvalidDataException("Media Foundation returned an unexpected PCM format.");
            }
            finally { Marshal.FreeCoTaskMem(wave); }
        }
        finally { Marshal.Release(type); }
    }

    static void WriteSample(IntPtr sample, byte[] bytes, BinaryWriter output)
    {
        IntPtr buffer;
        Marshal.ThrowExceptionForHR(Method<ConvertToContiguousBuffer>(sample, 41)(sample, out buffer));
        try
        {
            IntPtr pcm;
            int length;
            Marshal.ThrowExceptionForHR(Method<LockBuffer>(buffer, 3)(buffer, out pcm, IntPtr.Zero, out length));
            try
            {
                for (int offset = 0; offset < length; offset += bytes.Length)
                {
                    int count = Math.Min(bytes.Length, length - offset);
                    Marshal.Copy(IntPtr.Add(pcm, offset), bytes, 0, count);
                    output.Write(bytes, 0, count);
                }
            }
            finally { Method<UnlockBuffer>(buffer, 4)(buffer); }
        }
        finally { Marshal.Release(buffer); }
    }
}
'@
}

$root = Split-Path -Parent $PSScriptRoot
$sourceDir = Join-Path $root 'Terraria Soundtrack Volume 4 (2020)'
$outputDir = Join-Path $root 'audio/music'
$tracks = [ordered]@{
    menu   = '22. Alt Title.mp3'
    day    = '15. Town Day.mp3'
    night  = '21. Town Night.mp3'
    snow   = '02. Underground Ice.mp3'
    desert = '07. Desert.mp3'
    boss   = '04. Empress of Light.mp3'
}

foreach ($file in $tracks.Values) {
    if (-not (Test-Path -LiteralPath (Join-Path $sourceDir $file) -PathType Leaf)) {
        throw "Missing soundtrack file $file"
    }
}
[void][IO.Directory]::CreateDirectory($outputDir)
foreach ($track in $tracks.Keys) {
    $destination = Join-Path $outputDir "$track.wav"
    $temporary = Join-Path $outputDir ([guid]::NewGuid().ToString() + '.wav')
    try {
        [Wave2MusicConverter]::Convert((Join-Path $sourceDir $tracks[$track]), $temporary)
        if ([IO.File]::Exists($destination)) {
            [IO.File]::Replace($temporary, $destination, [NullString]::Value)
        } else {
            [IO.File]::Move($temporary, $destination)
        }
        Write-Output $destination
    } finally {
        [IO.File]::Delete($temporary)
    }
}
