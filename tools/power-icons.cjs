/* Original hand-pixelled power glyphs. Run with node tools/power-icons.cjs. */
const fs=require("node:fs"), z=require("node:zlib");
const root="src/main/resources/heropacks/ageofdoom";
const path=root+"/assets/ageofdoom/textures/gui/hud/power";
fs.mkdirSync(path,{recursive:true});
const colors={
  k:"0c0c1b",d:"222337",s:"454765",m:"7787a4",l:"b7d3db",w:"f6fff0",
  a:"064238",b:"078456",g:"16ce65",h:"89fa72",i:"deffb2",
  o:"713419",r:"b96721",y:"f6ae31",u:"ffea88",
  v:"412662",p:"8341bc",q:"c78afa",t:"69ffdb",c:"249da6"
};
const sprites={
mystic_bolt:[
"............g..",
".......g...hg.k",
"....g....khgkak",
".......kghgkbgk",
".....kkkhgkgak.",
"...kkhhgkggkk.g",
"..khiiihgbkhggk",
".khiwhhbgakgkk.",
".kiwhbkkbgahk..",
".khhgkghkkbk..g",
".kggakhigkak...",
".kbbagggbak..g.",
"..kabbbaak.....",
"...kkakkk......",
".....kk........"],
dark_teleportation:[
"....p....kkk...",
"..g....kkghbk..",
"......kghhggak.",
"..p.kkghbaaaak.",
"...kkgbakkkkbk.",
"..kagbkkhhgkak.",
".kgabkhikkhkk..",
".kbkkkmlmlsk..p",
".kkvqpkmmmk..k.",
"..kpvdkssk.kkvk",
"k..kkvkk..kpqpk",
"kpkkkdk.kvppvk.",
".kvpqpkvppvkk.g",
"..kkvvvkkk..p..",
"p...kkk...k....",
".......kvk....."],
mystic_barrier:[
".......kk.......",
".....kkwwkk.....",
"..kkkllmmlmkkk..",
".kwllkkkykkllmk.",
".klkkghuyrhkkmk.",
".kmkhhgkkgbaksk.",
".klkggahtgbakmk.",
".kmkgbhtwigaksk.",
".kskbahihgbaksk.",
"..kmkabggbaksk..",
"..klkabbbaakmk..",
"...kmkkaakkmk...",
"....klmkkmsk....",
".....kslmsk.....",
"......kssk......",
".......kk......."],
dooms_grasp:[
"......kk..kk....",
"...kkkwlkkwlk...",
"..kwlkmskmsk..kk",
"..kmsklmkllkkklk",
"..klmksskmkkmlsk",
".kkskmmmsdksmkk.",
"kwlkskkhkksssk..",
"klmkshhiigksk..g",
".kskkgwihbkdk...",
"..kmkbhgbkdk..g.",
"...kskaakdkk....",
"....kllllmmk....",
"...kuyyrryyok...",
"...koyyuuyrok...",
"....kssmmsdk....",
"....kkkkkkkk...."],
mystic_blast:[
".......g........",
"...h...kg...g...",
"...kg..khk.kh...",
".g.khk.khkkg..h.",
"..kkhgkhigbk.k..",
"....kgihwhgkgk..",
"gkkkghwwwihgkkkg",
".ghhiwwwwwihhhg.",
"..kkghwwwihgkk..",
"....kgihwhgk...g",
"..kbhgkhigbhkk..",
".hgkk.ghhk.kgh..",
"...g..khgk..kg..",
"..h....hg....h..",
".......g........"],
dimensional_exile:[
".....kkkkkk.....",
"...kkqqwwqpk....",
"..kqpvkkkvpqk...",
".kqvkk...kvgpk..",
".kpk..k...kqvk..",
"kvqk..kg...kpvk.",
"kpvk..khg..kvqk.",
"kkkggghiig..kpk.",
".khiiiiiwhg.kqk.",
".kbbgghihg..kpk.",
".kqk..khg..kvqk.",
".kpvk.kg..kqvk..",
"..kvqkk..kpqk...",
"...kpvqppqvk....",
"....kkvpvkk.....",
"......kkk......."],
energy_counter:[
"........kk......",
".......khk......",
"......khikkkk...",
".....khiiiighkk.",
"....kgwhhhggbbk.",
".....kghgkkkgbak",
"...yk.kgk...kbak",
"..kyk..kk...kggk",
".kuykkkk...kghk.",
"kyuuuyrk..kghk..",
".kkkyok..kggk...",
"...kyrkkkkbk....",
"..kyrkggbbk.....",
".kyokkakk.......",
".okk............"],
dark_shroud:[
".......kkk......",
"...g..kssmk..p..",
"....kkmpvdk.....",
"..kkmsvvvdkkk...",
".kmlpvkkkvsmsk..",
".ksvkkdddkkvdk..",
"kkvkdkkkkkdkvkk.",
"ksdkhhgkghhkdpkk",
".kvkkakdkakkvssk",
".kkpkkdddkvpvdk.",
"ksvsvkkdkvsdkk..",
".kkpqpvvvdkksk..",
"..kvdkkvkk..kk..",
".kskk..kdkk...p.",
"..k..p..kk......"],
absolute_guard:[
".....kk.kk......",
"..kkkwlkwlk.kk..",
".kwlklmklmkkwlk.",
".klmksmksmklmmk.",
".ksmkllkllksmk..",
".klmkmmkmmklmk..",
".kslmmmmmmmsk.kk",
".kmllkkkllmkkkwk",
".klmkuyrkmkklmsk",
".kmkyuhyokmlssk.",
".ksmkyyrokmmssk.",
"..ksmkkkmmssk...",
"...ksssssssk....",
"..kuyuyyyyrk....",
"..krryyyrrrok...",
"...kkkkkkkkk...."],
souls_of_the_damned:[
"...g....bg...g..",
"...hg..khk..gb..",
"..kgk.kthbkkgk..",
"..kbkkhiihhtak..",
".kgkhiiwwiihtbk.",
".kbkiwwwwwwitak.",
"kgkhwwllllwwhbk.",
"kakilwwllwwltgk.",
".bkhlkkllkklthk.",
".kkhtkgllgkltk..",
"..kktllkkllhkk..",
".bg.khlmlmltk.g.",
"..k.kgklklkbk...",
"....kakbkgkk..g.",
"...bg.kk.gk.....",
"......b..g......"]
};
function uint(n){const buf=Buffer.alloc(4);buf.writeUInt32BE(n);return buf}
function block(type,data){
 const v=Buffer.concat([Buffer.from(type),data]); let crc=~0;
 for(const b of v){crc^=b;for(let i=0;i<8;i++)crc=(crc>>>1)^(crc&1?0xedb88320:0)}
 return Buffer.concat([uint(data.length),v,uint((~crc)>>>0)]);
}
function png(width,height,pixel){
 const raw=Buffer.alloc(height*(1+width*4));
 for(let y=0;y<height;y++)for(let x=0;x<width;x++){
   const rgb=pixel(x,y);
   if(rgb)raw.write(rgb+"ff",y*(width*4+1)+1+x*4,"hex");
 }
 return Buffer.concat([Buffer.from("89504e470d0a1a0a","hex"),
 block("IHDR",Buffer.concat([uint(width),uint(height),Buffer.from([8,6,0,0,0])])),
 block("IDAT",z.deflateSync(raw)),block("IEND",Buffer.alloc(0))]);
}
const ids=Object.keys(sprites);
for(const [id,rows] of Object.entries(sprites)){
 if(rows.length>16||rows.some(r=>r.length>16||[...r].some(c=>c!=="."&&!colors[c])))throw Error(id);
 fs.writeFileSync(path+"/"+id+".png",png(16,16,(x,y)=>colors[rows[y]?.[x]]));
}
fs.mkdirSync("docs/media",{recursive:true});
fs.writeFileSync("docs/media/doom-icons.png",png(800,320,(x,y)=>{
 const slot=Math.floor(x/160)+5*Math.floor(y/160);
 const u=x%160,v=y%160;
 return colors[sprites[ids[slot]][Math.floor(v/8)-2]?.[Math.floor(u/8)-2]]||
 (Math.min(u,v,159-u,159-v)<4?"10141d":"303949");
}));
