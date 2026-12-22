let d
const el=id=>document.getElementById(id), app=el('app'), modal=el('modal')
const esc=x=>String(x??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;')
const person=id=>d.people.find(p=>p.id===id), name=id=>esc(person(id).name)
const skill=id=>esc(d.skills.find(x=>x.id===id)?.title)
const face=p=>p.avatar?'<img alt="" src="'+p.avatar+'">':'<span class="face">'+esc(p.name[0])+'</span>'
const btn=(s,f,c='')=>`<button class="${c}" onclick="${f}">${s}</button>`
const link=(s,f)=>btn(s,f,'light')
const empty='<p>这里暂时没有记录。</p>'
const opts=()=>d.skills.map(s=>`<option value="${s.id}">${esc(s.title)}</option>`).join('')
async function refresh(){
 const r=await fetch('/data')
 if(r.redirected)return location.reload()
 if(!r.ok){app.textContent='读取失败，请检查服务或重新登录';return}
 d=await r.json();el('manage').hidden=!d.admin;render()
}
async function send(data,path='/act'){
 const r=await fetch(path,{method:'POST',headers:{'X-CSRF-TOKEN':document.querySelector('[name=csrf]').content},body:data})
 if(r.redirected)return location.reload()
 if(!r.ok)alert('操作未完成，请核对输入和当前状态')
 else modal.close()
 await refresh()
}
function act(op,id=0,n=0,body=''){return send(new URLSearchParams({op,id,n,body}))}
function form(title,inputs,op,id=0){
 modal.innerHTML=`<form><h2>${title}</h2>${inputs}<button>确认</button><button type="button" class="light" onclick="modal.close()">取消</button></form>`
 modal.querySelector('form').onsubmit=e=>{
  e.preventDefault();let f=new FormData(e.target)
  if(op==='avatar')return send(f,'/avatar')
  act(op,f.get('id')||id,f.get('n')||0,f.get('body')||'')
 }
 modal.showModal()
}
function publish(){form('发布交换需求','我能教<select name="id">'+opts()+'</select>想学习<select name="n">'+opts()+'</select><textarea name="body" maxlength="160" placeholder="介绍你的经验和空闲时间"></textarea>','post')}
function explore(){
 let list=d.offers.filter(o=>(!el('filter').value||o.teach==el('filter').value)&&[o.name,o.note,skill(o.teach),skill(o.learn)].join(' ').includes(el('query').value))
 el('cards').innerHTML=list.map(o=>`<article><div class="row">${face(person(o.uid))}${o.name}<small>信用 ${o.score}</small></div><h2>${skill(o.teach)}</h2><b>想学 · ${skill(o.learn)}</b><p>${esc(o.note)}</p>${link('查看主页','profile('+o.uid+')')}${d.me===o.uid||d.admin?link('下架',"act('hide',"+o.id+")"):''}</article>`).join('')||empty
}
function matches(){
 return '<h1>找到互补的伙伴</h1><p>按其他成员的平均信用分 × 60% ＋ 最低信用分 × 40% 排序</p>'+ (d.matches.map(({path,points})=>`<article><div class="row"><h2>我教${skill(path[0].teach)}，想学${skill(path[0].learn)}</h2><b>推荐分 ${points}</b></div>${path.map((o,i)=>`<div class="row">${face(person(o.uid))}${o.name} · 信用 ${o.score}<span>教${skill(o.teach)} → ${path[(i+1)%path.length].name}</span></div>`).join('')}${btn('邀请'+(path.length-1)+' 位伙伴',`act('invite',0,0,'${path.map(o=>o.id)}').then(()=>location.hash='rings')`)}</article>`).join('')||'<p>暂无互补组合。请先发布需求，或检查待确认的邀请。</p>'+btn('发布需求','publish()'))
}
const text='<textarea required name="body" maxlength="200"></textarea>'
function rings(){return '<h1>我的技能环</h1>'+btn('刷新进度','refresh()')+(d.rings.map(r=>{
 const ts=d.tasks.filter(t=>t.cid===r.id),done=ts.filter(t=>t.done).length
 return `<article><div class="row"><h2>${ts.length} 人环 · #${r.id}</h2><b>${r.state}</b></div>
 ${r.state==='待确认'?'等待 '+r.pending+' 人确认 · '+esc(r.deadline).slice(0,16).replace('T',' '):'教学进度 '+done+' / '+ts.length}<progress value="${done}" max="${ts.length}"></progress>
 ${ts.map(t=>`<div class="row">${name(t.teacher)} → ${name(t.student)} · ${skill(t.sid)}
 ${t.done?'✓ 已完成':t.student===d.me&&r.state==='进行中'?btn('确认已学',`act('done',${t.id})`):''}
 ${t.done&&t.student===d.me&&!t.stars&&['已完成','已终止'].includes(r.state)?link('评价',`review(${t.id})`):''}
 ${t.teacher!==d.me&&['进行中','已完成','已终止'].includes(r.state)?link('举报',`report(${r.id},${t.teacher})`):''}</div>`).join('')}
 ${r.state==='待确认'&&!r.accepted?btn('接受',`act('accept',${r.id})`)+link('拒绝',`act('reject',${r.id})`):''}
 ${r.state==='进行中'?link('退出技能环',`confirm('退出将终止全组交换，是否继续？')&&act('exit',${r.id})`):''}</article>`
 }).join('')||empty)}
function review(id){form('评价教学','星级<input type="number" name="n" min="1" max="5" value="5">'+text,'review',id)}
function report(id,n){form('说明举报原因','<input type="hidden" name="n" value="'+n+'">'+text,'report',id)}
function profile(id){
 if(id!==d.me)location.hash='user-'+id
 const p=person(id),s=p.score
 app.innerHTML=`<section>${face(p)}<h1>${name(id)}</h1>信用 ${s} · ${s>=95?'卓越':s>=85?'优秀':s>=75?'良好':s>=60?'一般':'待提升'}　教学评分 ${p.rating??'暂无评价'}</section>`+
 (id===d.me?link('更换头像','upload()')+'<h2>信用记录</h2>'+historyRows(id):'')+'<h2>教学评价</h2>'+ (d.reviews.filter(t=>t.teacher===id&&t.stars).map(t=>'<p>'+t.stars+' 星 · '+esc(t.body)+'</p>').join('')||empty)
}
function historyRows(id){return d.history.filter(x=>!id||x.uid===id).map(x=>`<p>${name(x.uid)} · ${esc(x.created).slice(0,10)} · ${x.reason} · ${x.delta}</p>`).join('')||empty}
function upload(){form('上传头像','<input type="file" name="file" required accept="image/jpeg,image/png">','avatar')}
function category(id){form('技能名称','<input name="body" required maxlength="32">','skill',id)}
function admin(){
 return `<h1>管理中心</h1><section>${d.people.length} 位用户　${d.offers.length} 条可用需求　${d.count} 个技能环　${d.reports.filter(x=>x.decision==='待审核').length} 项待审核</section><h2>举报审核</h2>`+
 (d.reports.map(x=>`<article>#${x.cid} · ${name(x.author)} → ${name(x.target)} · ${esc(x.body)} · ${x.decision}<br>${x.decision==='待审核'?[0,d.reports.some(y=>y.cid===x.cid&&y.target===x.target&&y.author===y.target)?5:10].map(n=>link(n?'扣 '+n+' 分':'驳回',`act('audit',${x.id},${n})`)).join(''):''}</article>`).join('')||empty)+
 '<h2>技能分类</h2>'+btn('添加','category(0)')+d.skills.map(s=>link(esc(s.title),'category('+s.id+')')).join('')+
 '<h2>账号管理</h2>'+d.people.filter(p=>p.id!==d.me).map(p=>link(name(p.id)+(p.active?' · 停用':' · 启用'),`act('toggle',${p.id})`)).join('')+'<h2>信用流水</h2>'+historyRows()
}
function render(){
 const tab=location.hash.slice(1)||'explore'
 document.querySelectorAll('nav a').forEach(a=>a.classList.toggle('on',a.hash==='#'+tab))
 if(tab.startsWith('user-')&&person(Number(tab.slice(5))))return profile(Number(tab.slice(5)))
 if(tab==='profile')return profile(d.me)
 if(tab==='match')app.innerHTML=matches()
 else if(tab==='rings')app.innerHTML=rings()
 else if(tab==='admin'&&d.admin)app.innerHTML=admin()
 else{
 app.innerHTML=`<section><small>技能探索</small><h1>你会的，正是别人想学的。</h1>${btn('＋ 发布需求','publish()')}</section><div class="row"><input id="query" placeholder="搜索技能或伙伴" oninput="explore()"><select id="filter" onchange="explore()"><option value="">全部技能</option>${opts()}</select></div><div class="grid" id="cards"></div>`
 explore()
 }
}
window.onhashchange=refresh
refresh()
