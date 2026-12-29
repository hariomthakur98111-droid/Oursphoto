var KEY='AIzaSyD8BmuMoOxcWsONZbdepRi3fF6xDNRp5QY',DB='https://photowidget-6b7f1-default-rtdb.firebaseio.com';
function $(i){return document.getElementById(i)}
function all(q,f){Array.prototype.forEach.call(document.querySelectorAll(q),f)}
function load(k,d){try{return JSON.parse(localStorage.getItem(k))||d}catch(e){return d}}
function store(k,v){localStorage.setItem(k,JSON.stringify(v))}
var me=load('me',null),partner=load('partner',''),token='',tokenAt=0,signing=null,picked=null,tick=null;
var C=[['Kathmandu','NP',27.7,85.3],['Pokhara','NP',28.2,84],['Biratnagar','NP',26.45,87.27],['Birgunj','NP',27.0,84.88],['Butwal','NP',27.7,83.45],['Chitwan','NP',27.68,84.43],['Dharan','NP',26.81,87.28],['Itahari','NP',26.66,87.27],['Hetauda','NP',27.43,85.03],['Janakpur','NP',26.73,85.92],['Nepalgunj','NP',28.05,81.62],['Dhangadhi','NP',28.7,80.59],['Delhi','IN',28.6,77.2],['Dubai','AE',25.2,55.3],['Doha','QA',25.3,51.5],['Kuala Lumpur','MY',3.14,101.7],['Tokyo','JP',35.7,139.7],['Seoul','KR',37.6,127],['Sydney','AU',-33.9,151.2],['London','GB',51.5,-0.1],['New York','US',40.7,-74]];
C.forEach(function(c){var o=document.createElement('option');o.value=c[0];$('places').appendChild(o)});

// Lock screen
var appPw=load('pw','');
$('lt').textContent=appPw?'Enter password':'Create a password';
$('lb').onclick=function(){var v=$('lp').value;if(!appPw){if(v.length<4)return alert('Use at least 4 characters');appPw=v;store('pw',v)}else if(v!==appPw)return alert('Wrong password');$('lock').style.display='none';$('app').style.display='block';onShot();setup();if(!partner)show('set');else if(!picked)$('see').onclick()};
function show(t){all('nav button,section',function(e){e.classList.remove('on')});$(t).classList.add('on');all('nav button',function(b){if(b.getAttribute('data-t')===t)b.classList.add('on')});if(t==='letter')draw();if(t==='set')setup()}
all('nav button',function(b){b.onclick=function(){show(b.getAttribute('data-t'))}});
function fail(e){alert(e.message||'Something went wrong')}

// Anonymous sign-in: one permanent ID per install
function post(url,type,body){return fetch(url,{method:'POST',headers:{'Content-Type':type},body:body}).then(function(r){return r.json()})}
function login(){if(token&&Date.now()-tokenAt<3000000)return Promise.resolve();if(signing)return signing;
var p=me?post('https://securetoken.googleapis.com/v1/token?key='+KEY,'application/x-www-form-urlencoded','grant_type=refresh_token&refresh_token='+encodeURIComponent(me.refresh)).then(function(j){if(!j.id_token)throw new Error('Sign-in failed. Check your internet.');token=j.id_token;tokenAt=Date.now()})
:post('https://identitytoolkit.googleapis.com/v1/accounts:signUp?key='+KEY,'application/json','{"returnSecureToken":true}').then(function(j){if(!j.idToken)throw new Error('Sign-in failed. Is Anonymous enabled in Firebase?');token=j.idToken;tokenAt=Date.now();me={uid:j.localId,refresh:j.refreshToken};store('me',me)});
signing=p.then(function(){signing=null},function(e){signing=null;throw e});return signing}
function api(method,path,body){return login().then(function(){return fetch(DB+'/'+path+'.json?auth='+token,{method:method,body:body===undefined?undefined:JSON.stringify(body)})}).then(function(r){if(!r.ok){var e=new Error('Server refused ('+r.status+'). Check the database rules.');e.status=r.status;throw e}return r.json()})}

// Connect with codes
function newCode(){var a='ABCDEFGHJKLMNPQRSTUVWXYZ23456789',n=new Uint8Array(8),s='';crypto.getRandomValues(n);for(var i=0;i<8;i++)s+=a.charAt(n[i]%32);return s}
function myCode(){var c=load('code','');if(c)return Promise.resolve(c);c=newCode();return login().then(function(){return api('PUT','codes/'+c,me.uid)}).then(function(){store('code',c);return c})}
function setup(){myCode().then(function(c){$('my').textContent=c;if(!partner){$('st').textContent='Not connected';return}
return api('GET','photo/'+partner).then(function(){$('st').textContent='Connected ✓'},function(){$('st').textContent='Waiting for your partner to enter your code'})}).catch(function(e){$('st').textContent=e.message})}
function pair(){return me.uid<partner?me.uid+'_'+partner:partner+'_'+me.uid}
$('conn').onclick=function(){var c=$('pc').value.trim().toUpperCase();if(!/^[A-Z2-9]{8}$/.test(c))return alert('The code has 8 characters');
api('GET','codes/'+c).then(function(u){if(!u)throw new Error('Code not found');if(u===me.uid)throw new Error('That is your own code');return api('PUT','links/'+me.uid,u).then(function(){partner=u;store('partner',u);$('pc').value='';setup();alert('Saved. Your partner must also enter your code.')})}).catch(fail)};

// Settings
$('mine').value=load('place','Kathmandu');
$('placeBtn').onclick=function(){var p=find($('mine').value);if(!p)return alert('Pick a place from the list');store('place',p[0]);alert('Saved')};
$('pwBtn').onclick=function(){var v=$('pw').value;if(v.length<4)return alert('Use at least 4 characters');appPw=v;store('pw',v);$('pw').value='';alert('Password changed')};
$('addW').onclick=function(){Android.addWidget()};
$('decoy').onchange=function(){var f=this.files[0];if(!f)return;var r=new FileReader();r.onload=function(){var i=new Image();i.onload=function(){var k=Math.min(1,400/Math.max(i.width,i.height)),c=document.createElement('canvas');c.width=i.width*k;c.height=i.height*k;c.getContext('2d').drawImage(i,0,0,c.width,c.height);Android.setWidget(c.toDataURL('image/jpeg',0.8).split(',')[1]);alert('Widget photo changed')};i.src=r.result};r.readAsDataURL(f)};

// Photo: camera only
$('cam').onclick=function(){Android.takePhoto()};
function onShot(){if($('app').style.display==='none')return;var s=Android.getShot();if(!s)return;picked=s;$('prev').src=s;$('prev').style.display='block';show('send')}
$('sendBtn').onclick=function(){if(!partner)return show('set');if(!picked)return alert('Take a photo first');login().then(function(){return api('PUT','photo/'+me.uid,{data:picked,ts:{'.sv':'timestamp'}})}).then(function(){picked=null;$('prev').style.display='none';alert('Sent')}).catch(fail)};
function close_(){clearInterval(tick);$('ov').style.display='none';$('box').innerHTML=''}
function open_(h){clearInterval(tick);$('box').innerHTML=h+'<button id="x">Close</button>';$('ov').style.display='block';$('x').onclick=close_}
function none(){open_('<h2>No photo right now</h2>')}
function gone(){api('DELETE','photo/'+partner).catch(function(){});none()}
$('see').onclick=function(){if(!partner)return show('set');api('GET','photo/'+partner).then(function(p){if(!p)return none();var end=p.ts+3600000;if(Date.now()>=end||String(p.data).indexOf('data:image/')!==0)return gone();open_('<img id="sec" alt="Photo"><h3 id="left"></h3>');$('sec').src=p.data;
function f(){var s=Math.ceil((end-Date.now())/1000);if(s<=0)return gone();$('left').textContent=Math.floor(s/60)+'m '+s%60+'s left'}tick=setInterval(f,500);f()}).catch(function(e){if(e.status===401)gone();else fail(e)})};

// Letters
function find(n){n=String(n).trim().toLowerCase();for(var i=0;i<C.length;i++)if(C[i][0].toLowerCase()===n)return C[i]}
function hours(a,b){var r=Math.PI/180,x=Math.sin((b[2]-a[2])*r/2),y=Math.sin((b[3]-a[3])*r/2),km=12742*Math.asin(Math.sqrt(x*x+Math.cos(a[2]*r)*Math.cos(b[2]*r)*y*y));if(km<1)return 5;return Math.round(a[1]===b[1]?24+km/10:96+km/80)}
function span(ms){var m=Math.max(0,Math.ceil(ms/60000));return Math.floor(m/1440)+' days '+Math.floor(m%1440/60)+' hours '+m%60+' min'}
$('letterBtn').onclick=function(){var t=$('text').value.trim();if(!partner)return show('set');if(!t)return alert('Write your letter first');login().then(function(){return api('POST','letters/'+pair(),{by:me.uid,t:t,f:load('place','Kathmandu'),at:0})}).then(function(){$('text').value='';draw()}).catch(fail)};
function ask(id,l){open_('<h2>A letter for you</h2><p>Enter your place to receive it</p><input id="pl" list="places" placeholder="Your place"><button id="ok">Receive letter</button>');$('ok').onclick=function(){var p=find($('pl').value),f=find(l.f);if(!p||!f)return alert('Pick a place from the list');api('PATCH','letters/'+pair()+'/'+id,{to:p[0],at:Date.now()+hours(f,p)*3600000}).then(function(){close_();draw()}).catch(fail)}}
function draw(){if(!partner||!me)return;api('GET','letters/'+pair()).then(function(x){$('list').innerHTML='';Object.keys(x||{}).reverse().forEach(function(id){var l=x[id],mine=l.by===me.uid,ready=l.at&&Date.now()>=l.at,d=document.createElement('div');d.className='card';
d.textContent=(mine?'Sent: ':'For you: ')+(!l.at?(mine?'waiting to be received':'tap to receive'):ready?'delivered':span(l.at-Date.now())+' left');
d.onclick=function(){if(!mine&&!l.at)return ask(id,l);if(mine||ready){open_('<div class="paper"></div>');$('box').firstChild.textContent=l.t}};$('list').appendChild(d)})}).catch(function(e){if(e.status!==401)fail(e);else $('list').textContent='Not connected yet'})}
setInterval(function(){var h=document.createElement('div');h.className='h';h.textContent='♥';h.style.left=Math.random()*92+'vw';h.style.fontSize=14+Math.random()*24+'px';document.body.appendChild(h);setTimeout(function(){h.parentNode.removeChild(h)},10000)},1200);
