#!/usr/bin/env python3
"""Synthesizes the game's sound effects as small WAV files (no samples, no licences: every sound is made here).

Run from the game folder:  python3 tools/generate_sounds.py
Writes core/presentation/src/commonMain/composeResources/files/sfx/<name>.wav (22.05 kHz, mono, 16-bit).
Standard library only. The random seed is fixed, so the files come out the same on every run.
"""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parent.parent / "core/presentation/src/commonMain/composeResources/files/sfx"
rng = random.Random(7)


def silence(seconds):
    return [0.0] * int(seconds * RATE)


def tone(freq, seconds, wave_shape="sine", attack=0.01, release=0.2, gain=1.0, freq_end=None, vibrato=0.0):
    """One note with an attack/exponential-release envelope; an optional glide to freq_end."""
    n = int(seconds * RATE)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / RATE
        f = freq if freq_end is None else freq * (freq_end / freq) ** (i / n)
        if vibrato:
            f *= 1 + vibrato * math.sin(2 * math.pi * 5.5 * t)
        phase += 2 * math.pi * f / RATE
        if wave_shape == "sine":
            s = math.sin(phase)
        elif wave_shape == "soft-square":  # odd harmonics, rounded: an alarm without the harshness
            s = math.sin(phase) + math.sin(3 * phase) / 3 + math.sin(5 * phase) / 5
            s *= 0.8
        elif wave_shape == "bell":  # a sine with an inharmonic partial
            s = math.sin(phase) * 0.7 + math.sin(phase * 2.76) * 0.3 * math.exp(-t * 6)
        else:
            raise ValueError(wave_shape)
        env = min(1.0, t / attack) if attack > 0 else 1.0
        tail = seconds - t
        if tail < release:
            env *= tail / release
        out.append(s * env * gain)
    return out


def noise(seconds, lowpass_start=0.05, lowpass_end=None, gain=1.0, attack=0.05, release=0.3):
    """Filtered white noise (a one-pole low-pass whose cutoff can sweep): wind, engine, static."""
    n = int(seconds * RATE)
    out = []
    y = 0.0
    for i in range(n):
        t = i / RATE
        a = lowpass_start if lowpass_end is None else lowpass_start + (lowpass_end - lowpass_start) * (i / n)
        y += a * (rng.uniform(-1, 1) - y)
        env = min(1.0, t / attack) if attack > 0 else 1.0
        tail = seconds - t
        if tail < release:
            env *= max(0.0, tail / release)
        out.append(y * env * gain)
    return out


def decay(samples, rate_per_second):
    return [s * math.exp(-rate_per_second * i / RATE) for i, s in enumerate(samples)]


def mix(*tracks):
    """Sums (offset_seconds, samples) pairs."""
    length = max(int(off * RATE) + len(s) for off, s in tracks)
    out = [0.0] * length
    for off, s in tracks:
        start = int(off * RATE)
        for i, v in enumerate(s):
            out[start + i] += v
    return out


def write(name, samples, peak=0.7):
    top = max(abs(s) for s in samples) or 1.0
    scale = peak / top
    OUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s * scale)) * 32767)) for s in samples))
    print(f"{name}.wav  {len(samples) / RATE:.2f}s")


# A quiet tick for small confirmations (Recall, Rest, New run).
write("click", mix((0, decay(tone(1800, 0.05, attack=0.001, release=0.02), 60)),
                   (0, decay(noise(0.03, 0.5, attack=0.001, release=0.01, gain=0.3), 120))), peak=0.45)

# A shuttle leaves: engine rumble rising into a whoosh.
write("launch", mix(
    (0, tone(55, 1.3, attack=0.15, release=0.6, gain=0.6, freq_end=90)),
    (0, noise(1.3, 0.02, 0.35, gain=1.2, attack=0.4, release=0.7)),
))

# A shuttle is home: two soft bell notes.
write("shuttle_home", mix(
    (0, decay(tone(659.25, 0.9, "bell", attack=0.005, release=0.5), 3.5)),
    (0.16, decay(tone(880.0, 1.0, "bell", attack=0.005, release=0.6), 3.0)),
), peak=0.55)

# The crew got through a hazard: a short rising triad.
write("hazard_passed", mix(
    (0.00, decay(tone(523.25, 0.35, attack=0.005, release=0.2), 6)),
    (0.09, decay(tone(659.25, 0.35, attack=0.005, release=0.2), 6)),
    (0.18, decay(tone(783.99, 0.55, attack=0.005, release=0.35), 4)),
), peak=0.5)

# A hazard went badly: two falling notes, slightly detuned so they grate.
write("hazard_failed", mix(
    (0.00, decay(tone(392.0, 0.4, "soft-square", attack=0.005, release=0.2, gain=0.5), 4)),
    (0.00, decay(tone(395.5, 0.4, "soft-square", attack=0.005, release=0.2, gain=0.5), 4)),
    (0.22, decay(tone(311.13, 0.7, "soft-square", attack=0.005, release=0.4, gain=0.5), 3)),
    (0.22, decay(tone(308.0, 0.7, "soft-square", attack=0.005, release=0.4, gain=0.5), 3)),
), peak=0.5)

# Someone was killed: a low minor chord that fades slowly.
write("crew_killed", mix(
    (0, tone(110.0, 2.2, attack=0.3, release=1.4, gain=0.6, vibrato=0.003)),
    (0, tone(130.81, 2.2, attack=0.4, release=1.4, gain=0.45)),
    (0, tone(164.81, 2.2, attack=0.5, release=1.4, gain=0.35)),
    (0, noise(2.2, 0.01, gain=0.6, attack=0.5, release=1.2)),
), peak=0.6)

# The storm is within the hour: three two-tone alarm pulses.
pulses = []
for k in range(3):
    pulses.append((k * 0.42, tone(740, 0.18, "soft-square", attack=0.01, release=0.05, gain=0.5)))
    pulses.append((k * 0.42 + 0.19, tone(587, 0.18, "soft-square", attack=0.01, release=0.05, gain=0.5)))
write("storm_warning", mix(*pulses), peak=0.5)

# The jump (matches the 3.4 s animation): an engine hum while cruising, a rising charge as the ship speeds away
# (0.6-1.9 s), a boom with the flash at 1.9 s, then the rush of space slowing down.
write("jump", mix(
    (0.0, tone(70, 0.75, attack=0.15, release=0.2, gain=0.35)),
    (0.0, noise(0.75, 0.02, gain=0.35, attack=0.2, release=0.2)),
    (0.6, tone(90, 1.35, attack=0.1, release=0.05, gain=0.45, freq_end=900)),
    (0.6, tone(135, 1.35, attack=0.1, release=0.05, gain=0.3, freq_end=1350)),
    (0.6, noise(1.35, 0.02, 0.4, gain=0.8, attack=1.0, release=0.05)),
    (1.9, decay(tone(55, 1.4, attack=0.005, release=0.9, gain=1.0, freq_end=35), 2.2)),
    (1.9, noise(1.5, 0.6, 0.01, gain=1.3, attack=0.005, release=1.2)),
), peak=0.65)

# Reached Haven: a slow major arpeggio over a held chord.
fanfare = [(0.0, tone(261.63, 2.6, attack=0.4, release=1.5, gain=0.25)),
           (0.0, tone(392.0, 2.6, attack=0.5, release=1.5, gain=0.2))]
for k, f in enumerate([523.25, 659.25, 783.99, 1046.5]):
    fanfare.append((k * 0.18, decay(tone(f, 1.6, "bell", attack=0.005, release=0.8, gain=0.6), 1.8)))
write("win", mix(*fanfare), peak=0.6)

# The run is lost: falling minor notes into the storm's noise.
write("loss", mix(
    (0.0, decay(tone(329.63, 0.9, attack=0.02, release=0.5, gain=0.5), 1.5)),
    (0.35, decay(tone(261.63, 0.9, attack=0.02, release=0.5, gain=0.5), 1.5)),
    (0.7, tone(196.0, 1.8, attack=0.02, release=1.2, gain=0.5, vibrato=0.004)),
    (0.4, noise(2.1, 0.03, 0.005, gain=0.7, attack=0.6, release=1.0)),
), peak=0.6)

# An upgrade fitted (2.12): a heavy clunk as the module locks in, then two bright rising notes.
# (Last in the file, so adding it didn't change the other sounds' noise.)
write("upgrade", mix(
    (0.0, decay(tone(80, 0.35, attack=0.002, release=0.2, gain=0.9, freq_end=50), 10)),
    (0.0, decay(noise(0.12, 0.5, attack=0.001, release=0.08, gain=0.8), 25)),
    (0.18, decay(tone(587.33, 0.5, "bell", attack=0.005, release=0.3, gain=0.6), 4)),
    (0.30, decay(tone(880.0, 0.8, "bell", attack=0.005, release=0.5, gain=0.6), 3)),
), peak=0.6)
