// Assemble la page et la rend lisible par les navigateurs de télés anciennes (Chromium 63 et plus)
const fs=require('fs'),es=require('esbuild'),ac=require('acorn');
const js=(c,l)=>es.transformSync(c,{target:'chrome63',loader:'js',legalComments:'none',charset:'utf8',minifySyntax:false}).code;
const lib=f=>'<script>'+js(fs.readFileSync('node_modules/'+f,'utf8')).replace(/<\/script/g,'<\\/script')+'</script>';
let p=fs.readFileSync('src/page.html','utf8');
p=p.replace(/<style>([\s\S]*?)<\/style>/,(_,c)=>{
  c=es.transformSync(c,{loader:'css',target:'chrome63',charset:'utf8'}).code;
  // valeur de repli avant clamp(), min() et max()
  const seul=v=>{let q;do{q=v;v=v.replace(/\b(clamp|min|max)\(([^(),]+),\s*([^(),]+)(?:,\s*[^(),]+)?\)/g,(m,f,a,b)=>f=='min'?a.trim():b.trim())}while(q!==v);return v};
  c=c.replace(/^(\s*)([\w-]+):([^;{}]*\b(?:clamp|min|max)\([^;{}]*);/gm,(m,i,k,v)=>`${i}${k}:${seul(v)};\n${m}`);
  return '<style>\n'+c+'</style>'});
p=p.replace(/(<!--LIBS-->\s*<script>)([\s\S]*?)(<\/script>)/,(_,a,c,b)=>a+'\n'+js(c)+b);
p=p.replace('<!--LIBS-->',()=>'<script>if(!window.globalThis)window.globalThis=window;if(!Promise.allSettled)Promise.allSettled=a=>Promise.all(a.map(p=>Promise.resolve(p).then(value=>({status:"fulfilled",value}),reason=>({status:"rejected",reason}))));if(!Array.prototype.flatMap)Array.prototype.flatMap=function(f){return[].concat(...this.map(f))};if(!Element.prototype.replaceChildren)Element.prototype.replaceChildren=function(...n){this.textContent="";this.append(...n)}</script>\n'+lib('mqtt/dist/mqtt.min.js')+'\n'+lib('qrcode-generator/qrcode.js'));
for(const m of p.matchAll(/<script>([\s\S]*?)<\/script>/g))ac.parse(m[1],{ecmaVersion:2018});
fs.mkdirSync('www',{recursive:true});fs.writeFileSync('index.html',p);
const w=p.replace(/wss:\/\/broker.emqx.io:8084\/mqtt/,'ws://localhost:9001').replace(/wss:\/\/broker.hivemq.com:8884\/mqtt/,'ws://localhost:9002');if(w===p)throw Error('relais');fs.writeFileSync('www/index.html',w);
