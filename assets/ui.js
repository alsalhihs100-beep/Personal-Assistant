'use strict'
const popup=$('#popup'), tabs=['الرئيسية','فواتيري','تذكيراتي']
let page='start',tab=0,rows=[],item,offset=0,filter=0,selected='',month='',photo='',source,angle,enhance,busy=false
const bills=()=>rows.filter(r=>!r.alarm).sort((a,b)=>b.date.localeCompare(a.date)||b.id-a.id)
const reminders=()=>rows.filter(r=>r.alarm).sort((a,b)=>a.date.localeCompare(b.date))
const upcoming=()=>reminders().filter(r=>r.date>=local())
const pearl=k=>`<i class="gem ${k}">${icon(k)}</i>`
function screen(p,html,foot=''){
 releaseMaps();popup.close();page=p
 main.innerHTML='<section class="'+p+'">'+html+'</section>'+foot
}
function start(){
 screen('start',`<div class="orbit">${pearl('bell')}${pearl('doc')}${pearl('bill')}</div><h1>مساعدي</h1><p>فواتيرك وتذكيراتك في مكان واحد</p><button class="primary" onclick="go(0)">دخول ${icon('enter')}</button>`)
}
function go(n){
 tab=n
 const nav='<nav>'+tabs.map((t,i)=>`<button class="${n==i?'on':''}" onclick="go(${i})">${icon(['home','bill','bell'][i])}${t}</button>`).join('')+'</nav>'
 const top=`<header><h1>${n?tabs[n]:'مساعدي'}</h1>${n?`<button onclick="edit(${n==2})">${icon('plus')} ${n==1?'فاتورة جديدة':'تذكير جديد'}</button>`:'<span id="now">'+timeLabel(local())+'</span>'}</header>`
 screen('list',top+'<div id="body"></div>',nav)
 if(n==0)home()
 if(n==1)ledger()
 if(n==2)agenda()
}
function card(r){
 if(!r)return ''
 return `<button class="card" onclick="detail(${r.id})">${pearl(r.alarm?'bell':'bill')}<span><strong>${escapeText(r.name)}</strong><small>${dateLabel(r.date)} ${r.point?' · موقع محفوظ':''}</small></span><b>${r.alarm?timeLabel(r.date):r.price?money(r.price)+' ر.س':icon('left')}</b></button>`
}
function list(data,empty='لا توجد نتائج'){
 return data.length?data.map(card).join(''):'<p class="empty">'+empty+'</p>'
}
function home(){
 $('#body').innerHTML=`<article class="hero"><div class="planet"><i class="gem">${Number(day().slice(-2))}</i></div>
 <h2>${dateLabel(day(),{weekday:'long'})}</h2>${dateLabel(day(),{month:'long',year:'numeric'})}
 <button aria-label="إضافة" id="create" onclick="menu()">${icon('plus')}</button></article>`+
 [upcoming(),bills()].map((a,i)=>`<div class="line"><h2>${i?'آخر فاتورة':'موعدك القادم'}</h2><button onclick="go(${2-i})">عرض الكل</button></div>${list(a.slice(0,1),i?'لا توجد فواتير بعد':'لا توجد مواعيد قادمة')}</div>`).join('')
}
function menu(){
 popup.className='menu'
 popup.innerHTML=[false,true].map(a=>`<button onclick="edit(${a})">${pearl(a?'bell':'cam')}${a?'تذكير جديد':'فاتورة جديدة'}</button>`).join('')
 popup.showModal()
}
popup.onclick=e=>{if(!e.target.closest('button,img'))popup.close()}
function ledger(){
 const data=bills(),months=[...new Set(data.map(r=>r.date.slice(0,7)))]
 if(!months.includes(month))month=''
 $('#body').innerHTML=`<article class="balance"><div class="line"><span>إجمالي الفواتير</span><select aria-label="الشهر" onchange="month=this.value;search()"><option value="">كل الأشهر</option>${months.map(m=>`<option value="${m}" ${month==m?'selected':''}>${dateLabel(m+'-01',{month:'long',year:'numeric'})}</option>`).join('')}</select></div><h1 id="sum"></h1><div class="stack">${icon('bill')}</div></article>
 <label class="query">${icon('search')}<input type="search" id="q" placeholder="ابحث باسم المنتج" oninput="search()"></label><div id="results"></div>`
 search()
}
function search(){
 const data=bills().filter(r=>r.date.startsWith(month)&&r.name.toLowerCase().includes($('#q').value.trim().toLowerCase()))
 $('#sum').textContent=sum(data)+' ر.س'
 let prev=''
 $('#results').innerHTML=data.length?data.map(r=>{
  const key=r.date.slice(0,7)
  const title=key==prev?'':`<h3 class="month">${dateLabel(r.date,{month:'long',year:'numeric'})}</h3>`
  prev=key
  return title+`<button class="slip" onclick="detail(${r.id})"><time>${+r.date.slice(8)}<small>${dateLabel(r.date,{weekday:'short'})}</small></time><strong>${escapeText(r.name)}</strong><b>${r.price?money(r.price)+' ر.س':''}</b>${icon('left')}</button>`
 }).join(''):`<p class="empty">${bills().length?'لا توجد نتائج':'ستظهر فواتيرك هنا بعد التصوير'}</p>`
}
function shift(n){offset=Math.max(0,offset+n);selected='';filter=0;agenda()}
function isWatching(r){return r.minutes&&Phone.active(r.id)}
function agenda(){
 const data=reminders(),next=upcoming()[0]
 $('#body').innerHTML=`<div id="permission"></div>${next?`<button class="total" onclick="detail(${next.id})">${pearl('bell')}<small>موعدك القادم · ${dateLabel(next.date)}</small><h1>${timeLabel(next.date)}</h1><strong>${escapeText(next.name)}</strong></button>`:''}
 <div class="line"><button aria-label="السابق" ${offset?'':'disabled'} onclick="shift(-7)">${icon('back')}</button><button onclick="shift(-offset)">${offset?dateLabel(day(offset)):'الأيام السبعة القادمة'}</button><button aria-label="التالي" onclick="shift(7)">${icon('left')}</button></div>
 <div class="week">${Array.from({length:7},(_,i)=>{
 const d=day(offset+i)
 return `<button class="${selected==d?'on':d==day()?'today':''}" onclick="selected=selected=='${d}'?'':'${d}';filter=0;agenda()">${d==day()?'اليوم':dateLabel(d,{weekday:'short'}).replace(/^ال/,'')}<b>${+d.slice(-2)}</b><em>${data.some(r=>r.date.startsWith(d))?'•':''}</em></button>`
 }).join('')}</div>
 <div class="filters">${['الكل','القادمة','السابقة'].map((s,i)=>`<button class="${filter==i?'on':''}" onclick="filter=${i};selected='';agenda()">${s}</button>`).join('')}</div>
 ${list(data.filter(r=>selected?r.date.startsWith(selected):filter==2?r.date<local():filter==1?r.date>=local()||isWatching(r):r.date>=day()||isWatching(r)).sort((a,b)=>filter==2?b.date.localeCompare(a.date):0),'لا توجد تذكيرات هنا')}`
 notifyState()
}
function notifyState(){
 if($('#permission'))$('#permission').innerHTML=Phone.enabled()?'':'<button onclick="Phone.allow()">تفعيل الإشعارات</button>'
}
const bar=t=>`<header><button aria-label="رجوع" onclick="back()">${icon('back')}</button><h2>${t}</h2><span></span></header>`
function detail(id){
 source=null;photo=''
 item=rows.find(x=>x.id==id)
 const a=item.alarm
 if(!a){
  screen('detail',bar('تفاصيل الفاتورة')+`<article class="paper">${pearl('bill')}<h2>${escapeText(item.name)}</h2><p>${dateLabel(item.date)}</p><div class="tear"></div><h1>${item.price?money(item.price)+' ر.س':''}</h1><div id="pic"></div></article><button class="danger" onclick="ask()">حذف الفاتورة</button>`,`<footer><button class="primary" onclick="edit(false,item)">${icon('edit')} تعديل الفاتورة</button></footer>`)
  loadImage(item);return
 }
 screen('detail',bar('تفاصيل التذكير')+`<article>${pearl(a?'bell':'bill')}<h2>${escapeText(item.name)}</h2><p>${dateLabel(item.date)}</p><h1>${a?timeLabel(item.date):item.price?money(item.price)+' ر.س':''}</h1>
 ${item.minutes?'<p>'+(Phone.active(item.id)?'تنبيه القرب · 5 كم · '+item.minutes+' د':'اكتمل تنبيه القرب')+'</p>':''}
 ${item.point?'<button onclick="Phone.map(item.point.lat,item.point.lon)">فتح الموقع في الخرائط</button>':''}<div id="pic"></div></article>
 <button class="danger" onclick="ask()">حذف</button>`,`<footer><button class="primary" onclick="edit(${a},item)">${icon('edit')} تعديل</button></footer>`)
 loadImage(item)
}
function ask(){
 popup.className='ask'
 popup.innerHTML='<h2>هل تريد الحذف؟</h2><button class="danger" onclick="save(true)">حذف</button><button onclick="popup.close()">إلغاء</button>'
 popup.showModal()
}
function quick(min){
 const s=local(Date.now()+min*60000)
 $('#date').value=s.slice(0,10);$('#time').value=s.slice(11)
 document.querySelectorAll('.quick button').forEach(b=>b.classList.toggle('chosen',Number(b.dataset.min)==min))
}
function duration(step){
 const output=$('#minutes')
 const n=Math.max(1,Math.min(10,Number(output.value)+step))
 output.value=n
 $('#unit').textContent=n===1?'دقيقة':n===2?'دقيقتين':'دقائق'
 $('.counter button').disabled=n===1
 $('.counter button:last-child').disabled=n===10
}
function toggleNear(){
 if($('#near').checked&&!point)openMap()
}
function edit(a,r={}){
 item=r;photo='';source=null;point=r.point||null;gps=null
 screen(a?'alarm':'invoice',bar((a?'تذكير':'فاتورة')+(r.id?' · تعديل':a?' جديد':' جديدة'))+`
 <form id="entry" onsubmit="event.preventDefault();save()">
 ${a?`<article class="note">${pearl('bell')}<label>محتوى التذكير<textarea required id="name" rows="3" placeholder="اكتب محتوى التذكير"></textarea></label></article>
 <article><div class="row"><label>التاريخ<input id="date" type="date" required min="${day()}"></label><label>الوقت<input id="time" type="time" required></label></div>
 <div class="row quick">${[5,30,60].map((m,i)=>`<button type="button" data-min="${m}" onclick="quick(${m})">${['5 دقايق','30 دقيقة','1 ساعة'][i]}</button>`).join('')}</div></article>
 <article><h3>الموقع <small>اختياري</small></h3><div id="place"></div>
 <div class="proximity"><input type="checkbox" id="near" aria-labelledby="nearText" onchange="toggleNear()"><div><label id="nearText" for="near" style="font-weight:inherit">ذكّرني عند اقترابي من الموقع بمسافة 5 كم أو أقل وبقائي داخل النطاق لمدة</label>
 <span class="counter"><button type="button" aria-label="إنقاص" onclick="duration(-1)">−</button><output id="minutes"></output><button type="button" aria-label="زيادة" onclick="duration(1)">+</button></span><span id="unit"></span></div></div></article><div id="permission"></div>`:
 `<article class="paper">
 <div id="pic"></div><button type="button" class="camera" onclick="capture()"><span class="scan">${icon('bill')}<i>${icon('cam')}</i></span><span>تصوير الفاتورة</span></button>
 <div class="tear"></div>
 <label class="field">${icon('bill')}<span>اسم المنتج<input required id="name" placeholder="أدخل اسم المنتج"></span></label>
 <label class="field">${icon('calendar')}<span>تاريخ الفاتورة<input id="date" type="date" required></span></label>
 <div class="tear"></div>
 <label class="amount">المبلغ <small>اختياري</small><span><input id="price" type="number" inputmode="decimal" min="0" step=".01" placeholder="0.00">ر.س</span></label></article>`}
 </form>`,`<footer><button class="primary" form="entry">${icon('check')} حفظ ${a?'التذكير':'الفاتورة'}</button></footer>`)
 $('#name').value=r.name||''
 if(a){
  $('#minutes').value=r.minutes||3;duration(0)
  $('#near').checked=!!(r.minutes&&Phone.active(r.id))
  if(!r.date)quick(60)
  $('#entry').oninput=e=>{if(['date','time'].includes(e.target.id))$('.quick .chosen')?.classList.remove('chosen')}
  if(r.date)$('#time').value=r.date.slice(11)
  if(!point)findPlace()
  locationUI();notifyState()
 }else{$('#price').value=r.price||'';loadImage(r)}
 if(r.date||!a)$('#date').value=(r.date||day()).slice(0,10)
}
function capture(){
 Phone.systemCamera(JSON.stringify({id:item.id,name:$('#name').value,price:$('#price').value,date:$('#date').value}))
}
async function loadImage(r){
 const box=$('#pic')
 if(r.id&&!r.alarm){
  const data=await records.read('images',r.id)
  if(data&&box.isConnected&&!source){photo=data;preview()}
 }
}
async function receivePhoto(file,draft){
 if(page!='invoice')edit(false,JSON.parse(draft||'{}'))
 if(!file){Phone.clearPhoto();return}
 busy=true
 try{
  const img=new Image()
  img.src='/'+file
  await img.decode()
  source=img;angle=0;enhance=true;renderPhoto()
 }catch{msg('تعذّرت قراءة الصورة، أعد التصوير')}
 finally{Phone.clearPhoto();busy=false}
}
function renderPhoto(){
 const c=document.createElement('canvas'),k=Math.min(1,2600/Math.max(source.width,source.height))
 const w=Math.round(source.width*k),h=Math.round(source.height*k)
 c.width=angle%2?h:w;c.height=angle%2?w:h
 const ctx=c.getContext('2d')
 ctx.translate(c.width/2,c.height/2);ctx.rotate(angle*Math.PI/2)
 if(enhance)ctx.filter='grayscale(100%) contrast(135%) brightness(110%)'
 ctx.drawImage(source,-w/2,-h/2,w,h)
 photo=c.toDataURL('image/jpeg',0.93);preview()
}
function preview(){
 $('#pic').innerHTML=`<button type="button" onclick="zoom()"><img alt="صورة الفاتورة"></button>${source&&page=='invoice'?'<div class="row"><button type="button" onclick="angle++;renderPhoto()">تدوير</button><button type="button" onclick="enhance=!enhance;renderPhoto()">'+(enhance?'عرض الأصل':'تحسين النص')+'</button></div>':''}`
 $('#pic img').src=photo
 if(page=='invoice')$('.camera span:last-child').textContent='إعادة التصوير'
}
function zoom(){
 popup.className='zoom';popup.innerHTML='<img onclick="this.classList.toggle(\'large\')"><button onclick="popup.close()">إغلاق</button>'
 popup.querySelector('img').src=photo;popup.showModal()
}
async function save(remove=false){
 if(busy)return
 let r=item
 if(!remove){
  const alarm=page=='alarm',name=$('#name').value.trim(),date=$('#date').value+(alarm?'T'+$('#time').value:'')
  if(!name)return msg(alarm?'اكتب محتوى التذكير':'أدخل اسم المنتج')
  if(!alarm&&!photo){$('.camera').scrollIntoView({block:'center'});return msg('التقط صورة الفاتورة أولًا')}
  const minutes=alarm&&$('#near').checked?Number($('#minutes').value):0
  if(minutes&&!point){openMap();return msg('حدّد الموقع واضغط تأكيد')}
  if(minutes&&!Phone.enabled()){Phone.allow();return msg('فعّل الإشعارات ثم احفظ')}
  if(minutes&&!Phone.canWatch())return msg('فعّل الموقع الدقيق ثم احفظ')
  if(alarm&&!minutes&&date<=local())return msg('اختر وقتًا قادمًا')
  r={alarm,name,date,minutes,price:alarm?'':$('#price').value,point:alarm?point:null}
  if(item.id)r.id=item.id
 }
 busy=true
 try{
  const id=await records.write(r,photo,remove)
  if(r.alarm){
   if(remove)Phone.cancel(id)
   else Phone.set(id,r.name,new Date(r.date).getTime())
   Phone.watch(id,r.name,r.point?.lat||0,r.point?.lon||0,remove?0:r.minutes||0)
   offset=filter=0;selected=''
  }else month=''
  rows=await records.all();go(tab);msg(remove?'تم الحذف':'تم الحفظ')
  if(r.alarm&&!remove&&!Phone.enabled())Phone.allow()
 }catch{popup.close();msg('تعذّر إكمال العملية، تحقق من مساحة التخزين')}
 finally{busy=false}
}
function back(){
 if(popup.open)return popup.close()
 if(picker)return closeMap()
 if(page=='start')return Phone.close()
 if(page=='list')return tab?go(0):start()
 if(page!='detail'&&item.id)return detail(item.id)
 go(tab)
}
let minute=local()
setInterval(()=>{
 if(local()==minute)return
 if(!local().startsWith(minute.slice(0,10))){selected='';offset=0;if(page=='alarm')$('#date').min=day()}
 minute=local()
 if(page=='list'&&tab!=1&&!popup.open){if(tab)agenda();else{home();$('#now').textContent=timeLabel(minute)}}
},5000)
records.open().then(data=>{rows=data;start();Phone.loaded()}).catch(()=>msg('تعذّر فتح البيانات'))

