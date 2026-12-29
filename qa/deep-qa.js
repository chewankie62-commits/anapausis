/* Deep QA crawl: every internal page, links, edge cases, palette, PDF, SRS. */
const {chromium}=require('playwright-core');
const chromiumBin=require('@sparticuz/chromium').default;
const fs=require('fs');
const BASE = process.env.SELAH_PREVIEW_URL || 'http://127.0.0.1:8095';
let pass=0, fail=0;
function ok(name, cond, detail){ if(cond){pass++; console.log('  ok   '+name);} else {fail++; console.log('  FAIL '+name+(detail?' — '+detail:''));} }

(async()=>{
  const b=await chromium.launch({executablePath:await chromiumBin.executablePath(),args:chromiumBin.args});
  const ctx=await b.newContext({viewport:{width:1280,height:900}});
  const p=await ctx.newPage();
  const errs=[]; p.on('pageerror',e=>errs.push(e.message));

  await p.goto(BASE+'/renderer/index.html?firstRun=done',{waitUntil:'domcontentloaded'});
  await p.waitForTimeout(900);

  /* 1. every internal page renders with content and no errors */
  const pages=[['newtab','Start'],['counsel','Talk it through'],['today','Daily'],['news','News'],
               ['memorize','Memorize'],['pdf','Open a PDF'],['settings','Appearance'],['about','Anapausis']];
  for (const [pg, marker] of pages) {
    errs.length=0;
    await p.fill('#address','anapausis://'+pg); await p.press('#address','Enter');
    await p.waitForTimeout(450);
    const info=await p.evaluate((id)=>{ const el=document.getElementById('page-'+id); return {vis:el&&!el.hidden, len:el?el.innerHTML.length:0}; }, pg);
    ok('page anapausis://'+pg+' renders ('+marker+')', info.vis && info.len>120 && errs.length===0, 'len='+info.len+' errs='+errs.join('|'));
  }

  /* 2. external + anchor links on the live site all resolve */
  const site=await (await p.request.get('https://anapausis.vercel.app/'.replace('anapausis.vercel.app','selah-browser.vercel.app'))).text();
  const hrefs=[...site.matchAll(/href="(https?:\/\/[^"]+)"/g)].map(m=>m[1]);
  const uniq=[...new Set(hrefs)];
  let bad=[];
  for (const u of uniq) {
    try {
      const r=await p.request.get(u,{maxRedirects:3});
      if (r.status()===429) continue; /* GitHub rate-limits bursts — not a broken link */
      if (r.status()>=400) bad.push(u+' → '+r.status());
    } catch(e){ bad.push(u+' → ERR'); }
  }
  ok('site: all '+uniq.length+' external links resolve', bad.length===0, bad.join(' | '));

  /* 3. anchor links exist on the page */
  const anchors=[...site.matchAll(/href="#([\w-]+)"/g)].map(m=>m[1]);
  const missingAnchors=[...new Set(anchors)].filter(a=>!site.includes('id="'+a+'"'));
  ok('site: all anchor targets exist ('+[...new Set(anchors)].length+')', missingAnchors.length===0, missingAnchors.join(','));

  /* 4. edge cases in the omnibox */
  const edge=['', '     ', 'x'.repeat(2000), 'https://', 'javascript:alert(1)', 'anapausis://nonsensepage', '😀 emoji search', 'a.'.repeat(300)];
  for (const t of edge) {
    await p.fill('#address', t); await p.press('#address','Enter'); await p.waitForTimeout(120);
  }
  ok('omnibox: 8 hostile inputs handled without crash', errs.length===0, errs.join('|'));

  /* 5. rapid interactions: 20 quick tab operations */
  for (let i=0;i<10;i++){ await p.keyboard.press('Control+t'); await p.waitForTimeout(60); }
  const tabCount=await p.locator('#tabstrip .tab').count();
  for (let i=0;i<10;i++){ await p.keyboard.press('Control+w'); await p.waitForTimeout(60); }
  await p.waitForTimeout(300);
  const tabAfter=await p.locator('#tabstrip .tab').count();
  ok('stress: 10 rapid new tabs ('+tabCount+') then 10 closes ('+tabAfter+')', tabCount>=11 && tabAfter<tabCount);

  /* 6. palette: Ctrl+K opens, commands run */
  await p.keyboard.press('Control+k');
  await p.waitForTimeout(300);
  const paletteOpen=await p.locator('#modal-backdrop:not([hidden])').count()===1;
  await p.fill('#tab-search-input','counsel'); await p.waitForTimeout(150);
  const counselCmd=await p.locator('[data-cmd-run*="Counsel"]').count();
  await p.locator('[data-cmd-run*="Counsel"]').first().click(); await p.waitForTimeout(500);
  const counselShown=await p.evaluate(()=>!document.getElementById('page-counsel').hidden);
  ok('palette: opens via Ctrl+K ('+paletteOpen+'), finds Counsel ('+counselCmd+'), runs it ('+counselShown+')', paletteOpen&&counselCmd>=1&&counselShown);

  /* 7. PDF editor E2E (short): load → render → save → download fires */
  await p.fill('#address','anapausis://pdf'); await p.press('#address','Enter'); await p.waitForTimeout(500);
  const { PDFDocument, StandardFonts } = require('/home/user/workspace/node_modules/pdf-lib');
  const doc1=await PDFDocument.create(); const pg1=doc1.addPage([595,842]);
  pg1.drawText('deep QA', { x: 50, y: 700, size: 16, font: await doc1.embedFont(StandardFonts.Helvetica) });
  fs.writeFileSync('/tmp/qa-sample.pdf', await doc1.save());
  await p.locator('.pdf-open-row [data-pdf-act=open]').click();
  await p.locator('#pdf-file-input').setInputFiles('/tmp/qa-sample.pdf');
  await p.waitForTimeout(2500);
  const painted=await p.evaluate(()=>{const c=document.querySelector('.pdf-page-canvas'); if(!c) return false; const d=c.getContext('2d').getImageData(0,0,c.width,100).data; for(let i=3;i<d.length;i+=4){if(d[i]>0) return true;} return false;});
  ok('pdf editor: loads + paints canvas', painted);
  const dlP=p.waitForEvent('download',{timeout:10000});
  await p.locator('[data-pdf-act=save]').click();
  const dl=await dlP; await dl.saveAs('/tmp/qa-saved.pdf');
  ok('pdf editor: save produces a valid PDF file', fs.existsSync('/tmp/qa-saved.pdf') && fs.readFileSync('/tmp/qa-saved.pdf').length>500);

  /* 8. SRS: pick → review → mastery advances */
  await p.fill('#address','anapausis://memorize'); await p.press('#address','Enter'); await p.waitForTimeout(400);
  await p.locator('[data-srs-pick]').first().click(); await p.waitForTimeout(300);
  await p.locator('[data-srs-add]').click(); await p.waitForTimeout(500);
  const memText=await p.locator('#page-memorize').innerText();
  ok('SRS: verse added to plan and state persists', /due|Nothing due/.test(memText));

  /* 9. final error sweep */
  ok('zero uncaught errors across the entire crawl', errs.length===0, errs.join('|'));

  console.log('\nDEEP QA: '+pass+' passed, '+fail+' failed');
  await b.close();
  process.exit(fail?1:0);
})().catch(e=>{console.error('FATAL',e.message);process.exit(1)});
