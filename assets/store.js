'use strict';
const $=q=>document.querySelector(q), main=$('main')
const local=(t=Date.now())=>{
 const d=new Date(t)
 return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,16)
}
function day(i=0){
 const d=new Date()
 d.setHours(12,0,0,0)
 d.setDate(d.getDate()+i)
 return local(d).slice(0,10)
}
const money=x=>Number(x).toLocaleString('en-US',{maximumFractionDigits:2})
const sum=items=>money(items.reduce((v,x)=>v+Math.round(Number(x.price||0)*100),0)/100)
const dateLabel=(s,opts={day:'numeric',month:'long',year:'numeric'})=>new Date(s.slice(0,10)+'T12:00').toLocaleDateString('ar-EG-u-nu-latn',opts)
const timeLabel=s=>new Date(s).toLocaleTimeString('ar-EG-u-nu-latn',{hour:'numeric',minute:'2-digit'})
function escapeText(value){
 const node=document.createElement('span')
 node.textContent=value
 return node.innerHTML
}
let timer
function msg(text){
 clearTimeout(timer)
 $('#toast').textContent=text;$('#toast').hidden=false
 timer=setTimeout(()=>$('#toast').hidden=true,3000)
}
const records={
 async open(){
  this.db=await new Promise((resolve,reject)=>{
   const r=indexedDB.open('mosaedi',1)
   r.onupgradeneeded=()=>{
    r.result.createObjectStore('items',{keyPath:'id',autoIncrement:true})
    r.result.createObjectStore('images')
   }
   r.onsuccess=()=>resolve(r.result)
   r.onerror=()=>reject(r.error)
  })
  return this.all()
 },
 read(table,key){
  return new Promise((resolve,reject)=>{
   const store=this.db.transaction(table).objectStore(table)
   const r=key===undefined?store.getAll():store.get(key)
   r.onsuccess=()=>resolve(r.result)
   r.onerror=()=>reject(r.error)
  })
 },
 all(){return this.read('items')},
 write(record,image,remove=false){
  return new Promise((resolve,reject)=>{
   const tx=this.db.transaction(['items','images'],'readwrite')
   const items=tx.objectStore('items'),images=tx.objectStore('images')
   let id=record.id
   tx.oncomplete=()=>resolve(id)
   tx.onabort=()=>reject(tx.error)
   if(remove){items.delete(id);images.delete(id);return}
   const r=items.put(record)
   r.onsuccess=()=>{
    id=r.result
    if(!record.alarm&&image)images.put(image,id)
   }
  })
 }
}
const paths={doc:'M5 3H15L20 8V21H5Z M14 3V9H20 M9 14L11 16L16 11',bill:'M5 21V3L8 5L12 3L16 5L19 3V21L16 19L12 21L8 19Z M9 10H15 M9 14H13',bell:'M3 17Q6 14 6 10A6 6 0 0 1 18 10Q18 14 21 17Z M10 20Q12 23 14 20 M12 2V4',plus:'M12 4V20M4 12H20',arrow:'M15 6L9 12L15 18',back:'M9 6L15 12L9 18',cam:'M3 9V4H8M16 4H21V9M3 15V20H8M16 20H21V15M5 12H19M9 8H15M9 16H15',enter:'M14 4H20V20H14M3 12H15M10 7L15 12L10 17'}
function icon(k,c=''){return '<svg class="'+c+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="'+paths[k]+'"/></svg>'}
Object.assign(paths,{home:'M3 10L12 3L21 10V21H15V14H9V21H3Z',search:'M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10M15 15L21 21',left:'M21 12H3M10 5L3 12L10 19'})
Object.assign(paths,{check:'M4 13L9 18L20 6',clock:'M12 7V12L16 14M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12',edit:'M4 16L16 4L20 8L8 20H4Z M14 6L18 10'})
Object.assign(paths,{wallet:'M20 8V5Q20 3 18 3H5Q2 3 2 6V18Q2 21 5 21H21V8H5Q2 8 2 6M22 13H16V17H22Z',calendar:'M4 5H20V21H4ZM4 10H20M8 3V7M16 3V7M8 15H10M14 15H16',capture:'M3 7H7L9 4H15L17 7H21V20H3ZM16 13A4 4 0 1 1 8 13A4 4 0 1 1 16 13'})
