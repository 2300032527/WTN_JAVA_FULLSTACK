import React,{useState,useEffect,useRef} from 'react'
import {Plus,ScanLine,Download} from 'lucide-react'
import jsQR from 'jsqr'
import {Form,Title,api,useData,report,money,date,query} from './src.jsx'

function Editor({e,cats,done}){
 const starts=e.starts?new Date(e.starts):null
 return <section className="panel"><h2>{e.id?'Edit event':'Create an event'}</h2>
 <Form submit={async ({file,...o})=>{
 const saved=await api('events','POST',{...o,id:e.id,starts:new Date(o.starts).toISOString()})
 if(file.size){const data=new FormData();data.set('file',file);try{await api('events/'+saved.id+'/banner','POST',data)}catch(err){done();throw Error('Event saved without banner. '+err.message)}}
 done()
 }}>
 <div className="grid">{[['title','Event title'],['venue','Venue and city'],['capacity','Capacity','number',1],['price','Price in ₹','number',0]].map(([name,label,type,min])=><label key={name}>{label}<input required name={name} type={type} min={min} defaultValue={e[name]}/></label>)}
 <label>Starts<input required type="datetime-local" name="starts" defaultValue={starts?new Date(+starts-starts.getTimezoneOffset()*60000).toISOString().slice(0,16):''}/></label>
 <label>Category<select required name="category" defaultValue={e.category}>{cats.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></label></div>
 <label>Description<textarea name="description" required maxLength="3000" defaultValue={e.description}/></label>
 <label>Banner · JPEG or PNG, up to 2 MB<input name="file" type="file" accept="image/png,image/jpeg"/></label>
 <div className="row"><button>Submit for approval</button><button type="button" className="light" onClick={done}>Cancel</button></div></Form></section>
}
function Scanner({check}){
 const video=useRef()
 useEffect(()=>{
 let stream,timer,stop=false
 async function start(){
  const v=video.current,canvas=document.createElement('canvas'),ctx=canvas.getContext('2d',{willReadFrequently:true})
  stream=await navigator.mediaDevices.getUserMedia({video:{facingMode:'environment'}})
  if(stop){stream.getTracks().forEach(t=>t.stop());return}
  v.srcObject=stream;await v.play()
  function read(){
   if(stop)return
   if(v.videoWidth){
    canvas.width=v.videoWidth;canvas.height=v.videoHeight;ctx.drawImage(v,0,0)
    const result=jsQR(ctx.getImageData(0,0,canvas.width,canvas.height).data,canvas.width,canvas.height)
    if(result){check(result.data).catch(report);return}
   }
   timer=setTimeout(read,250)
  }
  read()
 }
 start().catch(report)
 return ()=>{stop=true;clearTimeout(timer);stream?.getTracks().forEach(t=>t.stop())}
 },[])
 return <video ref={video} muted playsInline width="320"/>
}
function Report({e,update,notify}){
 const [rows,load]=useData('organizers/'+e.id),[scan,S]=useState(false)
 async function check(code){
  S(false)
  const a=await api('checkin/'+e.id+'?'+query({code:code.trim()}),'POST')
  notify('Checked in '+a.name);load();update()
 }
 const keys=['ticket','name','email','amount','booked','attendance']
 const csv=[keys,...rows.map(r=>keys.map(k=>r[k]))].map(line=>line.map(v=>'"'+String(v).replace(/^([=+@\-\t\r])/,"'$1").replaceAll('"','""')+'"').join(',')).join('\r\n')
 return <section><h3>Attendance · {rows.length} bookings · ₹{rows.reduce((n,r)=>n+r.amount,0)} collected</h3>
 <Form className="inline" submit={async(o,el)=>{await check(o.code);el.reset()}}><input required placeholder="Ticket code" name="code"/><button>Check in</button><button type="button" className="light" onClick={()=>S(!scan)}><ScanLine/>{scan?'Close':'Scan QR'}</button>
 <a download={'attendance-'+e.id+'.csv'} href={'data:text/csv;charset=utf-8,'+encodeURIComponent(csv)}><Download/>CSV</a></Form>
 {scan&&<Scanner check={check}/>}
 <div className="scroll"><table><thead><tr>{keys.map(k=><th key={k}>{k}</th>)}</tr></thead><tbody>{rows.map(r=><tr key={r.ticket}>{keys.map(k=><td key={k}>{r[k]}</td>)}</tr>)}</tbody></table></div></section>
}
export function Studio({admin,cats,notify}){
 const [list,update]=useData('organizers'),[edit,E]=useState(null),[show,H]=useState(null)
 async function change(path,method){await api('events/'+path,method);update()}
 return <><div className="spread"><Title tag={admin?'PLATFORM':'ORGANIZER'}>Dashboard</Title><button onClick={()=>E({})}><Plus/>Create event</button></div>
 {edit&&<Editor key={edit.id||0} e={edit} cats={cats} done={()=>{E(null);update()}}/>}
 <div className="grid">{['Tickets sold','Attendance','Revenue'].map((title,i)=><section className="panel" key={title}><small>{title}</small><h2>{i===2?'₹':''}{list.reduce((n,r)=>n+[r.sold,r.checked,r.event.price*r.sold][i],0).toLocaleString('en-IN')}</h2></section>)}</div>
 {list.slice().reverse().map(({event:e,left,sold,checked})=><section key={e.id} className="panel">
 <small>{e.status} · {date(e.starts)}</small><h2>{e.title}</h2><p>{e.venue} · {money(e.price)} · {sold} sold · {left} available · {checked} attended</p>
 <details><summary>Event details</summary>{e.description}{e.uploaded&&<img className="cover" src={'/api/events/'+e.id+'/banner'}/>}</details>
 <div className="row">{admin&&e.status==='PENDING'&&['LIVE','REJECTED'].map(s=><button key={s} onClick={()=>change(e.id+'/review?status='+s,'PUT').catch(report)}>{s==='LIVE'?'Approve':'Reject'}</button>)}
 <button onClick={()=>H(show===e.id?null:e.id)}>Attendance & report</button>
 <button className="light" onClick={()=>{E(e);scrollTo(0,0)}}>Edit</button><button className="light" onClick={()=>confirm('Delete this event?')&&change(e.id,'DELETE').catch(report)}>Delete</button></div>
 {show===e.id&&<Report e={e} update={update} notify={notify}/>}</section>)}</>
}
export function Admin({cats,refresh}){
 const [users,update]=useData('users/all')
 return <><Title tag="ADMIN">Manage platform</Title><section className="panel"><h2>Categories</h2>
 {[...cats,{}].map(c=><Form key={c.id||0} className="inline" submit={async(o,el)=>{await api('events/categories?'+query({...o,...(c.id?{id:c.id}:{})}),'POST');if(!c.id)el.reset();refresh()}}>
 <input name="name" placeholder="New category" required defaultValue={c.name}/><button>{c.id?'Rename':'Add'}</button>
 {c.id&&<button type="button" className="light" onClick={()=>api('events/categories/'+c.id,'DELETE').then(refresh).catch(report)}>Delete</button>}</Form>)}</section>
 <section className="panel"><h2>Accounts</h2>{users.map(u=><div className="spread" key={u.id}><p>{u.name} · {u.email}</p>{u.role==='ADMIN'?'Admin':<select value={u.role} onChange={e=>api('users/'+u.id+'/role?role='+e.target.value,'PUT').then(update).catch(report)}>{['USER','ORGANIZER','BLOCKED'].map(r=><option key={r}>{r}</option>)}</select>}</div>)}</section></>
}
