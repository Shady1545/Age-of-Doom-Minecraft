"""Render Doom's one-shot effects from scratch with numpy, scipy and soundfile."""
from pathlib import Path
import json
import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt, fftconvolve

pack = Path("src/main/resources/heropacks/ageofdoom")
out = pack / "assets/ageofdoom/sounds/doom"
out.mkdir(exist_ok=True, parents=True)
sr = 44100
rng = np.random.default_rng(1545)
tau = np.pi * 2
mix = {}

def begin(name, length):
    global key, signal
    key = name
    signal = np.zeros(round(length * sr))

def layer(at, duration, volume, f, end=None, attack=.002, decay=5, width=0, mod=0, pulse=0):
    """Swept, optionally frequency-modulated partial, or moving filtered noise band."""
    start = round(at*sr)
    n = min(len(signal)-start, round(duration*sr))
    if n < 2:
        return
    t = np.arange(n)/sr
    x = t / duration
    freq = f * ((end or f)/f)**(x if decay < 3 else 1-(1-x)**4)
    phase = tau*np.cumsum(freq)/sr
    env = np.minimum(1,t/attack)*np.exp(-decay*x)
    env *= np.minimum(1, (n-1-np.arange(n))/(sr*.012))
    if pulse:
        env *= .65+.35*np.cos(tau*pulse*t*(1+x))
    if width:
        # Crossfade between four filtered bands for a moving air or pressure layer.
        raw = rng.normal(size=n)
        y = np.zeros(n)
        for k in range(4):
            center = freq[round((n-1)*k/3)]
            band = butter(2,[max(28,center/width), min(16500,center*width)],fs=sr,btype="band",output="sos")
            a = sosfilt(band,raw)
            y += a/(a.std()+1e-9)*np.maximum(0,1-abs(x*3-k))
    else:
        y = np.sin(phase+mod*np.sin(phase*1.413)*np.exp(-3*x))
    signal[start:start+n] += volume*y*env

def air(at,dur,amp,f,end,attack=.008,decay=4,width=2.4,pulse=0):
    layer(at,dur,amp,f,end,attack,decay,width,pulse=pulse)

def blow(at,power,base=52,tail=.68):
    layer(at,tail*.75,power,base*3.7,base,.001,5,mod=.85)
    air(at,tail,.50*power,base*4,base,.002,5)
    air(at,.092,.33*power,3200,520,.0008,6,3)
    layer(at+.011,tail,.26*power,base*1.5,base*.83,.016,4)

def metal(at,base,power,dur):
    for i,r in enumerate([1,1.482,2.39,3.82,5.17,7.24]):
        layer(at,dur,power/(i+1)**.8,base*r,base*r*.981,.0015,4+i,mod=.35)
    air(at,.09,power*.5,4800,1500,.001,6)

def flux(at,dur,a,lo,hi,rise=.01,decay=2,pulse=7):
    for r,weight in [(1,1),(1.019,.47),(2.007,.26),(3.81,.12)]:
        layer(at,dur,a*weight,lo*r,hi*r,rise,decay,mod=1.6,pulse=pulse)
    air(at,dur,a*.46,lo*5,hi*6,rise,decay,2.1,pulse)

def shards(at,span,n,amp,base):
    for _ in range(n):
        dt=rng.random()*span
        pitch=base*rng.uniform(.85,3.35)
        layer(at+dt,rng.uniform(.055,.27),amp*(1-.74*dt/span),pitch,pitch*rng.uniform(.75,1.14),.001,5,mod=1.3)

def finish(wet=.13,level=.74):
    # A compact, diffuse room tail plus soft saturation; keep positional sources mono.
    impulse = rng.normal(size=round(.52*sr))
    t=np.arange(len(impulse))/sr
    impulse *= np.exp(-9*t)*(t>.021)
    impulse=sosfilt(butter(2,4600,fs=sr,output="sos"),impulse)
    y=signal+wet*fftconvolve(signal,impulse/np.linalg.norm(impulse))[:len(signal)]
    y=sosfilt(butter(2,37,fs=sr,btype="highpass",output="sos"),y)
    y=np.tanh(y*1.32/np.percentile(abs(y),99.9))
    y *= np.minimum(1,np.arange(len(y))[::-1]/(.046*sr))
    y *= level/np.max(abs(y))
    sf.write(out/(key+".ogg"),y,sr,format="OGG",subtype="VORBIS",compression_level=.72)
    mix[key]=y

begin("bolt_charge",1.47)
flux(0,1.46,.43,81,314,.36,.32,3)
air(0,1.45,.16,400,4100,1.0,.4,1.6,5)
shards(.01,1.33,39,.16,1580)
finish(.12,.48)
begin("bolt_full",.47)
metal(0,872,.52,.39)
layer(.014,.28,.48,360,750,.009,4)
finish(.21,.59)
begin("bolt_throw",.65)
blow(0,.58,81,.27)
flux(.009,.49,.85,780,86,.008,3.7,11)
air(0,.55,.38,3600,270)
finish()
begin("bolt_hit",.73)
blow(0,1,68)
shards(0,.16,19,.21,1150)
air(.02,.55,.37,1750,310,.005,5,3,24)
finish(.23)
for opening in (True,False):
    begin("teleport_out" if opening else "teleport_in",.79)
    air(0,.56,.52,252 if opening else 3200,3600 if opening else 182,.19 if opening else .006,2.2,2.8)
    flux(0,.54,.41,73 if opening else 540,596 if opening else 68,.14 if opening else .004,2.2)
    blow(.205 if opening else .012,.64,49,.43)
    shards(.08,.23,10,.082,890)
    finish(.26,.65)

begin("barrier_open",.97)
flux(0,.59,.52,96,271,.078,1.9)
for i in range(5):
    metal(i*.032,426+i*43,.14,.67)
finish(.22,.57)
begin("barrier_hit",.44)
metal(0,337,.52,.39)
blow(0,.66,97,.27)
finish(.12,.54)
begin("barrier_close",.65)
flux(0,.55,.43,290,55,.02,2.6)
metal(.024,618,.11,.32)
finish(.15,.52)
begin("barrier_break",1.14)
blow(0,.84,65)
air(0,.4,.41,4810,1510,.002,5)
shards(0,.61,78,.31,1760)
shards(.09,.75,34,.18,450)
finish(.26)

begin("grasp_grip",.63)
for i in range(3):
    metal(i*.051,234-i*27,.47,.24)
air(.01,.46,.29,1850,130,.056,4,2,12)
blow(.112,.67,76,.38)
finish(.13,.62)
begin("grasp_throw",.62)
air(0,.47,.8,2500,135,.085,3.1,2.8)
layer(.05,.38,.46,277,46,.052,3)
finish()
begin("grasp_impact",.86)
blow(0,1,44,.82)
air(.013,.51,.55,490,95,.004,5,3.2)
for i in range(13):
    air(rng.uniform(.03,.32),.12,.14,rng.uniform(700,2700),410,.001,5)
finish(.22)
begin("blast_gather",.4)
flux(0,.4,.47,51,380,.36,.1,4)
air(0,.395,.3,300,3300,.36,.22)
finish(.05,.61)
begin("blast_burst",1.65)
blow(0,1.2,48,1.17)
air(.004,1.38,.66,1550,112,.012,5,4)
air(.085,1.38,.36,380,61,.074,3,3,9)
flux(.023,.68,.39,352,58,.005,4)
shards(.02,.45,36,.12,900)
finish(.32,.81)

begin("exile_open",1.25)
flux(0,1.15,.61,57,197,.16,.91,2.3)
air(.02,1.12,.24,360,2500,.67,.8,1.68,4)
shards(.025,.93,25,.12,1250)
finish(.3,.64)
begin("exile_close",.87)
air(0,.42,.39,1200,270,.095,2)
flux(0,.49,.68,390,55,.066,3)
blow(.083,.92,54)
finish(.33,.68)

begin("counter_ready",.49)
flux(0,.39,.54,143,486,.012,3,12)
metal(.026,664,.28,.38)
finish(.13,.56)
begin("counter_absorb",.51)
air(0,.33,.42,4200,280,.017,3)
flux(0,.36,.61,804,114,.01,3,19)
metal(.093,410,.36,.32)
finish(.15,.61)
begin("counter_return",.77)
metal(0,441,.4,.32)
air(.012,.48,.42,870,5410,.015,3,2.5,26)
flux(.017,.52,.68,228,1006,.018,3,16)
blow(.03,.81,78,.46)
finish(.21)
begin("shroud_cast",1.92)
for i in range(4):
    air(i*.116,1.39,.29,1550/(i+1),94,.13,2.76,1.86,1.9+i*.32)
air(0,1.75,.14,4100,550,.08,3)
finish(.41,.54)

begin("guard_ready",.33)
metal(0,303,.56,.22)
metal(.052,508,.41,.22)
air(0,.21,.51,1200,371,.012,4)
finish(.07,.63)
begin("guard_stop",.97)
blow(0,1,56,.67)
metal(.002,297,.71,.89)
metal(.015,809,.35,.41)
shards(.012,.125,9,.13,1680)
finish(.25,.79)

def wraith(at,dur,base,vol):
    # Moving formants, with a breath layer and independently detuned carriers.
    t=np.arange(round(sr*dur))/sr
    f=base*(1+.41*np.sin(np.pi*t/dur)+.019*np.sin(34*t))
    phase=tau*np.cumsum(f)/sr
    v=sum(np.sin(h*phase)/h**.74 for h in range(1,25))
    v+=.48*rng.normal(size=len(t))
    env=np.sin(np.pi*t/dur)**1.45
    for lo,hi,a in [(460,676,1),(980,1250,.6),(2310,3010,.32)]:
        form=sosfilt(butter(2,[lo,hi],fs=sr,btype="band",output="sos"),v)
        i=round(at*sr)
        signal[i:i+len(t)]+=form*env*vol*a
begin("souls_call",2.04)
blow(0,.68,57,.73)
for i in range(5):
    wraith(.07+i*.116,1.19-i*.044,126+33*i,.36)
air(.026,1.82,.09,2350,320,.52,1.7)
finish(.51,.59)
begin("soul_seize",.66)
wraith(0,.46,241,.32)
air(0,.41,.16,1900,471,.012,3)
blow(.047,.4,110,.29)
finish(.28,.47)

assert set(mix)=={f.stem for f in (pack/"sfx").glob("*.json")}
for name in mix:
    path=pack/"sfx"/(name+".json")
    d=json.loads(path.read_text(encoding="utf8"))
    d["layers"]=[dict(files=["ageofdoom:doom/"+name],volume=1.0,pitch=1.0,delay_ticks=0,probability=1.0,weight=1)]
    path.write_text(json.dumps(d,indent=2,ensure_ascii=False)+"\n",encoding="utf8")
preview=[]
for key in mix:
    samples,rate=sf.read(out/(key+".ogg"))
    assert rate==sr and samples.ndim==1 and np.isfinite(samples).all() and 0<max(abs(samples))<1
    preview.extend([samples,np.zeros(round(.18*sr))])
sf.write("build/doom-sfx.wav",np.concatenate(preview),sr)
