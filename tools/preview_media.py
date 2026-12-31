"""Check the actual release archive and export an offline soundboard."""
import base64
import io
import json
from html import escape
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
import soundfile as sf

cues = [
    "bolt_charge Şarj|bolt_full Tam güç|bolt_throw Atış|bolt_hit İsabet",
    "teleport_out Kayboluş|teleport_in Varış",
    "barrier_open Açılış|barrier_hit Darbe|barrier_break Kırılma|barrier_close Kapanış",
    "grasp_grip Kavrama|grasp_throw Fırlatma|grasp_impact Çarpma",
    "blast_gather Toplanma|blast_burst Patlama",
    "exile_open Portal açılışı|exile_close Kapanış",
    "counter_ready Hazırlık|counter_absorb Emilim|counter_return Yansıtma",
    "shroud_cast Sis",
    "guard_ready Hazırlık|guard_stop Durdurma",
    "souls_call Çağrı|soul_seize Yakalama",
]
prefix = "heropacks/ageofdoom/"
assets = prefix + "assets/ageofdoom/"
def encode(b):
    return base64.b64encode(b).decode("ascii")

cards = []
sounds = set()
sprites = set()
with ZipFile(next(Path("build/libs").glob("ageofdoom-[0-9]*[0-9].jar"))) as jar:
    lang = json.loads(jar.read("assets/ageofdoom/lang/en_us.json"))
    hero = json.loads(jar.read(prefix+"heroes/doom_v1.json"))
    abilities = [a for p in hero["powers"] for a in p["abilities"]]
    for n,(ability,group) in enumerate(zip(abilities,cues,strict=True),1):
        title = escape(lang[ability["name"]])
        png = jar.read(assets+ability["icon"].split(":")[1])
        icon = Image.open(io.BytesIO(png))
        assert icon.size==(16,16) and set(icon.getchannel("A").tobytes())=={0,255}
        sprites.add(png)
        buttons = []
        for entry in group.split("|"):
            name,label = entry.split(" ",1)
            ogg = jar.read(assets+"sounds/doom/"+name+".ogg")
            samples,rate = sf.read(io.BytesIO(ogg))
            assert rate==44100 and samples.ndim==1 and 0<max(abs(samples))<1
            sounds.add(ogg)
            buttons.append(f'<button data-sound="data:audio/ogg;base64,{encode(ogg)}">▶ {label}</button>')
        cards.append(f'<article><img alt="{title}" src="data:image/png;base64,{encode(png)}"><div><small>{n:02}</small><h2>{title}</h2>{"".join(buttons)}</div></article>')
assert len(sprites)==10 and len(sounds)==25
page = """<!doctype html><html lang="tr"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Age of Doom · Sesler</title><style>
*{box-sizing:border-box}body{background:#0a1113;color:#eff8f3;margin:auto;padding:4vw;max-width:1160px;font:16px system-ui}
header{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px;margin-bottom:28px}
h1{font:800 40px Georgia;margin:8px 0}small{font:bold 13px monospace;letter-spacing:2px;color:#95eeb9}
main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(430px,100%),1fr));gap:12px}
article{display:flex;align-items:center;gap:20px;padding:20px;background:#142123;border:1px solid #2d403f;border-radius:12px}
img{width:80px;image-rendering:pixelated}h2{font-size:19px;margin:2px 0 10px}
button{background:#213536;color:#e2eeec;border:1px solid #3b5553;font:inherit;font-size:14px;padding:8px 11px;margin:3px;border-radius:7px;cursor:pointer}
button:hover,button.on{color:#092717;background:#91f8b9}
input{accent-color:#91f8b9;vertical-align:middle}p{color:#adc5bf;margin:0}
@media(max-width:480px){img{width:48px}article{padding:12px;gap:12px}}
</style><header><div><small>AGE OF DOOM / V1</small><h1>Doctor Doom</h1>
<p>10 yetenek · 25 ses · 16 × 16 piksel</p></div><div>
<label>Ses <input type="range" id="gain" min="0" max="100" value="55"></label>
<button id="stop">■ Durdur</button></div></header><main>"""+"".join(cards)+"""</main>
<script>
const a=new Audio(), slider=document.querySelector('#gain');
function reset(){a.pause();document.querySelectorAll('.on').forEach(b=>b.classList.remove('on'))}
slider.oninput=()=>a.volume=slider.value/100; slider.oninput();
document.querySelector('#stop').onclick=reset;
a.onended=reset;
for (const b of document.querySelectorAll('[data-sound]')) b.onclick=()=>{
 reset();b.classList.add('on');a.src=b.dataset.sound;
 a.play().catch(e=>{if(e.name!=='AbortError'){reset();alert('Bu tarayıcı OGG oynatamadı. Chrome veya Firefox ile deneyin.')}});
};
</script></html>"""
Path("build/Doom-Medya.html").write_text(page,encoding="utf8")
print("Release checked, 10 distinct sprites and 25 distinct mono clips.")
