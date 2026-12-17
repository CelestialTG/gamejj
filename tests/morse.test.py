"""Verify the Morse recording without third-party packages."""
import struct
import wave

with wave.open('signal.wav') as wav:
    assert wav.getnchannels() == 1 and wav.getsampwidth() == 2
    rate = wav.getframerate()
    raw = wav.readframes(wav.getnframes())
    samples = struct.unpack(f'<{len(raw) // 2}h', raw)

chunk = round(rate * 0.01)
active = [max(map(abs, samples[i:i + chunk]), default=0) > 700 for i in range(0, len(samples), chunk)]
runs = []
for state in active:
    if not runs or runs[-1][0] != state:
        runs.append([state, 1])
    else:
        runs[-1][1] += 1

codes = {'.-': 'A', '.-..': 'L', '..': 'I', '--.': 'G', '-.': 'N', '...': 'S'}
symbols = ''
letters = ''
for on, duration in runs:
    if on:
        symbols += '.' if duration * 0.01 < 0.32 else '-'
    elif duration * 0.01 >= 0.32 and symbols:
        letters += codes.get(symbols, '?')
        symbols = ''
if symbols:
    letters += codes.get(symbols, '?')
assert letters == 'ALIGNS', f'Unexpected recording: {letters}'
print('Recording decodes as ALIGNS.')
