"""Convert local Sound masters into the positional effects used by Core 2.2."""
from pathlib import Path
import io
import math
import subprocess
import numpy as np
import soundfile as sf
from scipy.signal import resample_poly

pack = Path("src/main/resources/heropacks/ageofdoom")
out = pack / "assets/ageofdoom/sounds/doom"
bank = Path(".sound-masters/doom-v1")
sr = 44100
# Active 80 ms RMS targets, prior to Core's per-event gain.
levels = dict(barrier_hit=-19, barrier_close=-19, barrier_open=-17, barrier_break=-14,
              blast_burst=-13, blast_gather=-18, bolt_charge=-20, bolt_full=-17,
              bolt_throw=-15, bolt_hit=-15, guard_ready=-18, guard_stop=-13,
              shroud_cast=-20, souls_call=-18, soul_seize=-22, counter_ready=-19,
              counter_absorb=-17, grasp_grip=-17, exile_close=-17, exile_open=-18)
# Align the windup with the release or full-charge event.
limits = dict(blast_gather=.4, bolt_charge=1.48, guard_ready=.48, exile_open=1.19)

def encode(key):
    x, rate = sf.read(bank / (key + ".wav"), always_2d=True)
    mono = x.mean(axis=1)
    if np.std(mono) < .35*np.std(x):
        mono = x[:, np.argmax(x.std(axis=0))]
    x = resample_poly(mono, sr, rate)
    if not np.isfinite(x).all() or max(abs(x)) < .0001:
        raise ValueError(key)
    active = np.flatnonzero(abs(x) > max(abs(x))*.009)
    x = x[max(0,active[0]-int(.008*sr)):active[-1]+int(.09*sr)]
    cap = round(limits.get(key, 3)*sr)
    if key == "bolt_charge" and len(x) < cap:
        # Stretch this rising sound without dropping its pitch below small speaker range.
        tempo = max(.5, len(x)/(cap+int(.035*sr)))
        data = subprocess.run(["ffmpeg", "-v", "error", "-f", "f32le", "-ar", str(sr),
                               "-ac", "1", "-i", "pipe:0", "-af", f"atempo={tempo}",
                               "-f", "f32le", "pipe:1"], input=x.astype("<f4").tobytes(),
                              stdout=subprocess.PIPE, check=True).stdout
        x = np.frombuffer(data, dtype="<f4").astype(float)[:cap]
    if len(x) > cap:
        # Keep the entire attack and compress only modestly long cues.
        if len(x) < 1.35*cap:
            x = resample_poly(x, round(1000*cap/len(x)), 1000)[:cap]
        else:
            x = x[:cap]
    n = min(int(.038*sr), len(x)//5)
    x[:36] *= np.linspace(0,1,36)
    x[-n:] *= np.cos(np.linspace(0,np.pi/2,n))**2
    w = min(int(.08*sr),len(x))
    energy = np.cumsum(np.r_[0.,x*x])
    rms = math.sqrt((energy[w:] - energy[:-w]).max()/w)
    x *= min(.8/abs(x).max(), 10**(levels.get(key,-16)/20)/rms)
    buf = io.BytesIO()
    sf.write(buf,x,sr,format="OGG",subtype="VORBIS",compression_level=.83)
    buf.seek(0)
    y, rate = sf.read(buf)
    if not (rate==sr and y.ndim==1 and .01<max(abs(y))<1 and np.isfinite(y).all()):
        raise ValueError("Check decoded sound " + key)
    print(f"{key:17} {len(y)/sr:5.2f}s  {20*np.log10(abs(y).max()):5.1f} dBFS")
    return buf.getvalue(), y

if __name__ == "__main__":
    expected = {p.stem for p in (pack/"sfx").glob("*.json")}
    if len(expected)!=25 or not all((bank/(k+".wav")).is_file() for k in expected):
        raise SystemExit("All 25 local WAV masters are required. Existing game audio left intact.")
    rendered = {k:encode(k) for k in sorted(expected)}
    if len({data for data,_ in rendered.values()}) != 25:
        raise ValueError("Duplicate effect")
    for key,(data,_) in rendered.items():
        (out/(key+".ogg")).write_bytes(data)
    demo = np.concatenate([np.r_[y,np.zeros(round(sr*.2))] for _,y in rendered.values()])
    Path("build").mkdir(exist_ok=True)
    sf.write("build/doom-sfx.wav",demo,sr)
