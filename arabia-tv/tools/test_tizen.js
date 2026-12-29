// Drives the Samsung TV app with a simulated television: node tools/test_tizen.js <build folder> [screenshot folder]
const {chromium}=require('playwright'),path=require('path'),assert=require('assert');
const page0='file://'+path.resolve(process.argv[2],'app/index.html'),shots=process.argv[3];
const K={L:37,U:38,R:39,D:40,OK:13,BACK:10009,CHUP:427,PP:10252};
(async()=>{
  const browser=await chromium.launch(),context=await browser.newContext({viewport:{width:1920,height:1080}}),page=await context.newPage();
  const errors=[];page.on('pageerror',e=>errors.push(e.message));
  let remote={status:404,body:''};
  await page.route('**/raw.githubusercontent.com/**',r=>r.fulfill({status:remote.status,body:remote.body,headers:{'access-control-allow-origin':'*'}}));
  await page.addInitScript(()=>{
    // Same states and restrictions as the documented AVPlay life cycle.
    const T=window.TV={log:[],state:'NONE',fail:false,launched:[],exit:0,keys:[],saver:null};
    const need=(...s)=>{if(!s.includes(T.state))throw new Error('InvalidStateError '+T.state)};
    window.webapis={avplay:{getState:()=>T.state,open:u=>{need('NONE','IDLE');T.url=u;T.log.push(u);T.state='IDLE'},setListener:l=>{need('IDLE');T.l=l},
      setDisplayRect:()=>need('IDLE','READY','PLAYING','PAUSED'),setDisplayMethod:()=>need('IDLE','READY','PLAYING','PAUSED'),
      prepareAsync:(ok,ko)=>{need('IDLE');const u=T.url;setTimeout(()=>{if(T.fail)return ko('PLAYER_ERROR_CONNECTION_FAILED');if(T.url===u&&T.state==='IDLE')T.state='READY';ok()},60)},
      play:()=>{need('READY','PAUSED');T.state='PLAYING'},pause:()=>{need('PLAYING');T.state='PAUSED'},stop:()=>{T.state='IDLE'},close:()=>{T.state='NONE'}},
      appcommon:{AppCommonScreenSaverState:{SCREEN_SAVER_ON:1,SCREEN_SAVER_OFF:0},setScreenSaver:s=>{T.saver=s}}};
    window.tizen={tvinputdevice:{registerKey:k=>T.keys.push(k)},ApplicationControl:function(op,uri){this.operation=op;this.uri=uri},
      application:{launchAppControl:(c,id,ok)=>{T.launched.push(c.uri);ok()},getCurrentApplication:()=>({exit:()=>T.exit++})}};
  });
  const tv=()=>page.evaluate(()=>({...window.TV,l:null})),press=async(...keys)=>{for(const k of keys)await page.evaluate(c=>{const e=new Event('keydown',{bubbles:true,cancelable:true});e.keyCode=c;document.body.dispatchEvent(e)},k)};
  const txt=s=>page.$eval(s,e=>e.textContent),shot=async n=>{if(shots)await page.screenshot({path:path.join(shots,n+'.png')})};
  const wait=ms=>page.waitForTimeout(ms),focus=()=>page.$$eval('#home .focus',a=>a.map(e=>e.textContent));
  const check=(name,ok)=>{assert.ok(ok,name);console.log('PASS',name)};
  await page.goto(page0);
  const direct=await page.evaluate(()=>ARABIA.channels.filter(c=>c.stream).length);
  check('home lists the direct channels',await page.$$eval('.card',a=>a.length)===direct&&(await focus()).length===1);await shot('1-home');
  await press(K.R,K.OK);await wait(150);let s=await tv();
  check('OK starts the selected channel',s.state==='PLAYING'&&s.url===await page.evaluate(()=>ARABIA.channels.filter(c=>c.stream)[1].stream)&&s.saver===0);await shot('2-player');
  await press(K.CHUP);await press(K.CHUP);await press(K.CHUP);await wait(200);s=await tv();
  check('fast channel changes end on the last one',s.state==='PLAYING'&&s.url===await page.evaluate(()=>ARABIA.channels.filter(c=>c.stream)[4].stream)&&!(await txt('#panelStatus')).includes('riprovo'));
  await press(K.R,K.OK);await press(K.L,K.OK);s=await tv();check('panel adds a favorite and pauses',s.state==='PAUSED'&&(await txt('#panelButtons')).includes('Togli'));
  await press(K.PP);await wait(150);check('play resumes the live',(await tv()).state==='PLAYING');
  await wait(6300);check('panel hides by itself',!await page.isVisible('#panel'));
  await press(K.BACK);s=await tv();check('Return goes back to the same channel in the list',s.state==='NONE'&&s.saver===1&&(await focus())[0].startsWith('★'));
  await page.evaluate(()=>TV.fail=true);await press(K.OK);await wait(5200);
  check('a dead channel is retried, then explained',(await txt('#panelStatus')).startsWith('Diretta non disponibile')&&(await tv()).log.length>=8);await shot('3-error');
  await press(K.R,K.R,K.OK);check('official page is offered',await page.isVisible('#dialog'));
  await press(K.OK);check('official page opens in the TV browser',(await tv()).launched.length===1&&!await page.isVisible('#dialog'));
  await page.evaluate(()=>TV.fail=false);
  while((await page.$$('#menuItems .focus')).length===0)await press(K.L);
  await press(K.D,K.OK);check('all countries',(await page.$$('.card')).length===await page.evaluate(()=>ARABIA.channels.length)&&(await page.$$('.group')).length===23);await shot('4-countries');
  for(let i=0;i<60;i++)await press(K.D);
  check('the last row can be reached and is visible',await page.evaluate(()=>{const f=document.querySelector('.card.focus').getBoundingClientRect(),v=document.getElementById('viewport').getBoundingClientRect(),c=[...document.querySelectorAll('.card')].pop();return f.top>=v.top&&f.bottom<=v.bottom+1&&document.querySelector('.card.focus').style.top===c.style.top}));
  for(let i=0;i<60;i++)await press(K.U);await press(K.L,K.L,K.L,K.L,K.L);await press(K.D,K.D,K.D,K.OK);
  check('radio section',(await page.$$('.card')).length===await page.evaluate(()=>ARABIA.stations.length));await press(K.OK);await wait(120);await shot('5-radio');
  check('radio plays',(await tv()).url.includes('radiomars'));
  await page.evaluate(()=>{Object.defineProperty(document,'hidden',{value:true,configurable:true});document.dispatchEvent(new Event('visibilitychange'))});
  check('leaving the app stops the player',(await tv()).state==='NONE');
  await press(K.L,K.D,K.OK);check('Arabic layout',await page.$eval('body',b=>b.className.includes('rtl')));await press(K.U,K.U,K.U,K.U,K.OK);await shot('6-arabic');
  const first=(await focus())[0];await press(K.L);check('in Arabic the left key moves forward',(await focus())[0]!==first);
  await press(K.BACK);check('Return on the home asks before leaving',await page.isVisible('#dialog')&&(await tv()).exit===0);await press(K.L,K.OK);check('exit',(await tv()).exit===1);
  // remote catalog
  const list=await page.evaluate(()=>ARABIA.channels);
  remote={status:200,body:'[{"id":"x"}]'};await page.reload();await wait(200);check('a broken remote list is refused',await page.evaluate(()=>!localStorage.getItem('arabia.catalog')));
  list[0].arabic='اختبار';remote.body=JSON.stringify(list);await page.reload();await wait(300);check('a good remote list is used',await page.evaluate(()=>!!localStorage.getItem('arabia.catalog'))&&(await page.$$('.card')).length===direct);
  check('no script errors',errors.length===0||assert.fail(errors.join('\n')));
  await browser.close();
})().catch(e=>{console.error('FAIL',e.message);process.exit(1)});
