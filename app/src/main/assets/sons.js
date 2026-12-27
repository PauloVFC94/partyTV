const AC=new AudioContext();
function tom(f,t=0,d=.15,tipo='square',v=.12,f2){const o=AC.createOscillator(),g=AC.createGain(),s=AC.currentTime+t;o.type=tipo;o.frequency.setValueAtTime(f,s);if(f2)o.frequency.exponentialRampToValueAtTime(f2,s+d);g.gain.setValueAtTime(v,s);g.gain.exponentialRampToValueAtTime(.001,s+d);o.connect(g).connect(AC.destination);o.start(s);o.stop(s+d)}
function chiado(t,d,v){const n=AC.sampleRate*d|0,b=AC.createBuffer(1,n,AC.sampleRate),x=b.getChannelData(0);for(let i=0;i<n;i++)x[i]=(Math.random()*2-1)*(1-i/n);const o=AC.createBufferSource(),g=AC.createGain();o.buffer=b;g.gain.value=v;o.connect(g).connect(AC.destination);o.start(AC.currentTime+t)}
const notas=(l,p,d,tipo,v)=>l.forEach((f,i)=>tom(f,i*p,d,tipo,v));
const SOM={
 entrou:()=>tom(250,0,.3,'sine',.35,1000),
 resposta:()=>tom(700,0,.12,'triangle',.3,1400),
 tique:()=>tom(1100,0,.05),
 comeco:()=>notas([392,523,659,784],.09,.18),
 certo:()=>notas([988,1319],.1,.35,'triangle',.3),
 errou:()=>tom(220,0,.25,'sawtooth',.2,90),
 falha:()=>[311,293,277,261].forEach((f,i)=>tom(f,i*.35,i<3?.3:1,'sawtooth',.18,f*.93)),
 risada:()=>[500,470,440,410,380,350].forEach((f,i)=>tom(f,i*.17,.13,'sawtooth',.2,f*.75)),
 rufar:()=>{for(let i=0;i<36;i++)chiado(i*.05,.06,.1+i/90);chiado(1.85,.8,.6)},
 vitoria:()=>{notas([523,659,784,1047,784,1047],.13,.22);for(let i=0;i<90;i++)chiado(.7+Math.random()*1.8,.03,.1+Math.random()*.2)}
};
