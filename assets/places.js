let point=null, serial=0, waiting=false, previewMap, picker, gps, touched=false
function abortFix(){if(waiting){waiting=false;serial++;Phone.cancelFix()}}
function releaseMaps(){
 abortFix()
 previewMap?.remove();previewMap=null
 if(picker)closeMap()
}
function makeMap(el,center,zoom,full){
 const m=L.map(el,{zoomControl:full,dragging:full,touchZoom:full,doubleClickZoom:full,
  keyboard:full,scrollWheelZoom:full,boxZoom:false,zoomAnimation:false,minZoom:3,maxZoom:19,
  attributionControl:false}).setView(center,zoom)
 const tiles=L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,keepBuffer:0})
 const warn=el.parentNode.querySelector('.fail')
 tiles.on('tileerror',()=>warn.hidden=false)
 tiles.on('load',()=>{
  if(!el.isConnected)return
  const box=el.getBoundingClientRect()
  warn.hidden=[...el.querySelectorAll('img.leaflet-tile-loaded')].some(i=>{
   const b=i.getBoundingClientRect()
   return i.naturalWidth&&b.left<=box.x+box.width/2&&b.right>=box.x+box.width/2&&b.top<=box.y+box.height/2&&b.bottom>=box.y+box.height/2
  })
 })
 tiles.addTo(m)
 return m
}
function surface(id){
 return `<div class="surface"><div id="${id}"></div><span class="pin">${icon('pin')}</span>
 <a class="credit" href="https://www.openstreetmap.org/copyright">© OpenStreetMap</a>
 <span class="fail" hidden>تعذّر تحميل الخريطة</span></div>`
}
function locationUI(){
 previewMap?.remove();previewMap=null
 const pos=point||gps
 $('#place').innerHTML=surface('mini')+`<div class="mapstatus"></div>`+
 (point?`<div class="row"><button type="button" onclick="Phone.map(point.lat,point.lon)">فتح في الخرائط</button><button type="button" onclick="point=null;locationUI()">إزالة</button></div>`:'')
 const mini=$('#mini')
 mini.tabIndex=0;mini.setAttribute('role','button');mini.setAttribute('aria-label','اختيار الموقع على الخريطة')
 mini.onclick=openMap
 mini.onkeydown=e=>{if(e.key=='Enter'||e.key==' '){e.preventDefault();openMap()}}
 previewMap=makeMap(mini,pos?[pos.lat,pos.lon]:[24,45],pos?16:4,false)
 $('#place .pin').hidden=!pos
 $('.mapstatus').textContent=point?'الموقع المحدد · اضغط لتغييره':gps?'موقعك الحالي · اضغط لتحديد المكان':waiting?'جارٍ تحديد موقعك…':'اضغط لاختيار مكان على الخريطة'
}
function findPlace(){
 abortFix();waiting=true
 if(picker){touched=false;$('#hint').textContent='جارٍ تحديد موقعك…'}
 Phone.fix(++serial)
}
function gotFix(id,result,code){
 if(page!='alarm'||serial!=id||!waiting)return
 waiting=false
 if(result)gps=result
 if(picker){
  if(!touched&&result){picker.setView([result.lat,result.lon],16,{animate:false});touched=false}
  if(!touched)$('#hint').textContent=result?'حرّك الخريطة أو اضغط على المكان':'تعذّر تحديد موقعك، اختر المكان يدويًا'
 }
 if(!point)locationUI()
}
function openMap(){
 if(picker)return
 document.activeElement?.blur()
 touched=false

 document.body.insertAdjacentHTML('beforeend',`<aside dir="rtl" id="picker" role="dialog" aria-label="اختيار الموقع">
 <div class="bar"><h2>تحديد الموقع</h2><button class="link" onclick="closeMap()">إلغاء</button></div>
 ${surface('bigmap')}<footer><div class="line"><small id="hint">حرّك الخريطة إلى المكان المطلوب</small><button class="link" onclick="findPlace()">${icon('pin')} موقعي</button></div>
 <button class="primary" id="confirm" onclick="acceptMap()">${icon('check')} تأكيد الموقع</button></footer></aside>`)
 picker=makeMap($('#bigmap'),previewMap.getCenter(),previewMap.getZoom(),true)
 picker.on('dragstart zoomstart',()=>{touched=true})
 picker.on('click',e=>{touched=true;picker.panTo(e.latlng,{animate:false})})
 const moved=()=>{$('#hint').textContent='اضغط ✓ لتأكيد المكان'}
 picker.on('dragend click zoomend',moved)
}
function closeMap(){
 picker.remove();picker=null;$('#picker').remove()
}
function acceptMap(){
 picker.stop()
 const c=picker.getCenter().wrap()
 if(Math.abs(c.lat)>85.05113||(!touched&&!point&&!gps))return msg('اختر موقعًا على الخريطة أولًا')
 abortFix()
 point={lat:c.lat,lon:c.lng}
 closeMap();locationUI()
}
paths.pin='M12 22S4 14 4 9a8 8 0 1 1 16 0c0 5-8 13-8 13Z M15 9a3 3 0 1 1-6 0a3 3 0 1 1 6 0'
