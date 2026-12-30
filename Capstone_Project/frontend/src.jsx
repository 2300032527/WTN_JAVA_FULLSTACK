import React,{useState as state,useEffect as effect,useRef} from 'react'
import {createRoot} from 'react-dom/client'
import {ArrowUpRight,ArrowRight,Search,SlidersHorizontal,MapPin,CalendarDays,Ticket,Bell,X,ScanLine,Plus,Orbit,Download,User,LogOut} from 'lucide-react'

import './style.css'
import {Studio,Admin} from './studio.jsx'

export const money=n=>n?'₹'+n.toLocaleString('en-IN'):'Free'
export const date=s=>new Date(s).toLocaleString('en-IN',{day:'numeric',month:'short',year:'numeric',hour:'numeric',minute:'2-digit'})
export const go=s=>location.hash=s
export const query=o=>new URLSearchParams(o).toString()
let notify
export async function api(path,method='GET',body){
 const headers={},token=sessionStorage.token
 if(token)headers.Authorization='Bearer '+token
 if(body&&!(body instanceof FormData)){headers['Content-Type']='application/json';body=JSON.stringify(body)}
 const r=await fetch('/api/'+path,{headers,body,method})
 if(r.status===401){sessionStorage.removeItem('token');location.reload();throw Error('Session expired')}
 if(r.headers.get('content-type')?.includes('image/')&&r.ok)return URL.createObjectURL(await r.blob())
 const data=await r.json().catch(()=>null)
 if(!r.ok)throw Error(data?.message||data?.detail||'Request failed ('+r.status+')')
 return data
}
export function report(e){notify(e.message||String(e))}
export function useData(url,initial=[]){
 const [data,set]=state(initial)
 const reload=()=>api(url).then(set).catch(report)
 effect(()=>{reload()},[url])
 return [data,reload]
}
export function Form({submit,children,...props}){
 const [busy,set]=state(false)
 return <form {...props} onSubmit={async e=>{
  e.preventDefault();const el=e.currentTarget
  if(busy)return
  set(true);try{await submit(Object.fromEntries(new FormData(el)),el)}catch(err){report(err)}finally{set(false)}
 }}><fieldset disabled={busy}>{children}</fieldset></form>
}
export function Title({children,tag}){return <><small>{tag}</small><h1>{children}</h1></>}
function Art({e}){
 if(e.uploaded)return <img className="cover" src={'/api/events/'+e.id+'/banner'} alt=""/>
 const n=(e.category-1)%6
 return <svg className="cover" viewBox="0 0 480 260" preserveAspectRatio="xMidYMid slice" aria-hidden="true" style={{background:['#b7a3fb','#fc633d','#d3ec75','#f3bada','#ffcb61','#97d7fb'][n]}}>
 {Array.from({length:38},(_,i)=>{
 const a=i*0.165
 return n%3===0?<ellipse key={i} cx={240+88*Math.cos(a)} cy={130+48*Math.sin(a)} rx="130" ry="57" transform={'rotate('+i*9.47+' '+(240+88*Math.cos(a))+' '+(130+48*Math.sin(a))+')'} fill="none" stroke="#21184b" strokeWidth="2.3"/>:n%3===1?<rect key={i} x={i*14-22} y={130-95*Math.sin(i*.18)} width="10" height={140+40*Math.sin(i*.6)} rx="5" fill="#45132d" transform="rotate(22 240 130)"/>:<rect key={i} x={240-i*5} y={130-i*5} width={i*10} height={i*10} rx={i} fill="none" stroke="#164b36" strokeWidth="3" transform={'rotate('+i*3+' 240 130)'}/>
 })}
 </svg>
}
function Explore({events,cats}){
 const [q,Q]=state(''),[cat,C]=state(''),[place,P]=state(''),[day,D]=state(''),[max,M]=state(''),[open,O]=state(false)
 const matches=events.filter(({event:e})=>(!cat||cat===e.category)&&(!day||new Date(e.starts).toLocaleDateString('en-CA')===new Date(day+'T12:00').toLocaleDateString('en-CA'))&&(!max||e.price<=+max)&&e.venue.toLowerCase().includes(place.toLowerCase())&&(e.title+' '+e.venue+' '+e.description).toLowerCase().includes(q.toLowerCase()))
 return <>
 <section className="intro"><div><small><i/> DISCOVER EVENTS</small><h1>Find your crowd<span>.</span></h1></div>
 <div className="row"><label className="search"><Search size={20}/><input type="search" placeholder="Search events or cities" value={q} onChange={e=>Q(e.target.value)}/></label><button className="light" onClick={()=>O(!open)}><SlidersHorizontal size={17}/> Filters{(place||day||max)?' •':''}</button></div></section>
 {open&&<div className="panel row"><label>Location<input value={place} onChange={e=>P(e.target.value)}/></label><label>Date<input type="date" value={day} onChange={e=>D(e.target.value)}/></label><label>Maximum price (₹)<input type="number" min="0" value={max} onChange={e=>M(e.target.value)}/></label><button onClick={()=>{P('');D('');M('');Q('');C('')}}>Reset</button></div>}
 <div className="row tabs">{[{id:'',name:'All events'},...cats].map(c=><button key={c.id} className={cat===c.id?'':'light'} onClick={()=>C(c.id)}>{c.name}</button>)}</div>
 <div className="grid">{matches.map(({event:e,left})=><a className="card" href={'#event/'+e.id} key={e.id}>
 <div className="image"><Art e={e}/><strong>{money(e.price)}</strong></div>
 <div className="body"><small>{cats.find(c=>c.id===e.category)?.name}</small><h2>{e.title} <ArrowUpRight/></h2><p><CalendarDays/>{date(e.starts)}</p><p><MapPin/>{e.venue}</p>{!left&&<b>Sold out</b>}</div></a>)}</div>
 {!matches.length&&<p>No upcoming events match your filters.</p>}</>
}
function Login({register,onLogin}){
 return <div className="panel narrow"><Title tag="GATHER">{register?'Create account':'Welcome back'}</Title>
 <Form submit={async ({name,email,password,role})=>{
 const login={email,password}
 if(register)await api('auth/register','POST',{name,login,role})
 const session=await api('auth/login','POST',login)
 sessionStorage.token=session.token;onLogin(session.user);go(sessionStorage.next||'explore');sessionStorage.removeItem('next')
 }}>
 {register&&<><label>Name<input name="name" maxLength="80" required/></label><label>Account type<select name="role"><option value="USER">Attendee</option><option value="ORGANIZER">Organizer</option></select></label></>}
 <label>Email<input name="email" type="email" required/></label><label>Password<input name="password" type="password" minLength="8" maxLength="64" required/></label>
 <button>{register?'Sign up':'Sign in'} <ArrowRight/></button><a href={register?'#login':'#register'}>{register?'Already registered? Sign in':'Create an account'}</a></Form></div>
}
function Detail({item,user}){
 if(!item)return <p>Event unavailable</p>
 const {event:e,left}=item
 return <div className="split"><Art e={e}/><div><Title tag="EVENT DETAILS">{e.title}</Title><p><CalendarDays/>{date(e.starts)}</p><p><MapPin/>{e.venue}</p><article>{e.description}</article><h2>{money(e.price)} · {left} left</h2>
 <Form submit={async()=>{
 if(!user){sessionStorage.next='event/'+e.id;go('login');return}
 const ticket=await api('tickets/'+e.id,'POST');go('checkout/'+ticket.id)
 }}><button disabled={!left}>{left?'Reserve a ticket':'Sold out'} <Ticket/></button></Form></div></div>
}
function Pay({id}){
 const [order,set]=state(null),[tickets]=useData('tickets')
 effect(()=>{api('payments/'+id+'/order','POST').then(set).catch(report)},[id])
 const item=tickets.find(x=>x.ticket.id==id)
 if(!order||!item)return <a href="#tickets">Back to tickets</a>
 const confirm=async proof=>{await api('payments/'+id+'/confirm','POST',proof);go('tickets')}
 return <div className="panel narrow"><Title tag="CHECKOUT">{item.event.title}</Title><p>1 ticket · {order.mode}</p><p>Reserved until {date(Date.parse(item.ticket.created)+900000)}</p><h2>{money(item.ticket.amount)}</h2>
 <Form submit={async()=>{
 if(!order.key)return confirm({})
 if(!window.Razorpay)await new Promise((ok,no)=>{let s=document.createElement('script');s.src='https://checkout.razorpay.com/v1/checkout.js';s.onload=ok;s.onerror=()=>no(Error('Checkout unavailable'));document.head.append(s)})
 new window.Razorpay({...order,currency:'INR',name:'Gather',handler:p=>confirm(p).catch(report)}).open()
 }}><button>{order.key?'Pay with Razorpay':item.ticket.amount?'Simulate payment':'Confirm booking'}</button></Form></div>
}
function Pass({ticket:t,event:e,active}){
 const [src,S]=state('')
 effect(()=>{if(t.code)api('tickets/'+t.id+'/qr').then(S).catch(report)},[t.id])
 return <section className="panel spread"><div><small>#{t.id} · {t.checked?'Checked in':active?t.status:'Expired'}</small><h2>{e.title}</h2><p>{date(e.starts)}</p><p>{e.venue}</p><p>{money(t.amount)} · {t.paymentRef}</p>{active&&!t.code&&<a className="btn" href={'#checkout/'+t.id}>Finish checkout</a>}{src&&<><code>{t.code}</code><p><a download={'Gather-'+t.id+'.png'} href={src}><Download/> Download QR</a></p></>}</div>{src&&<img width="195" src={src} alt="Entry QR"/>}</section>
}
function Personal({page,user,setUser}){
 const [list]=useData(page==='profile'?'notifications':page)
 if(page==='profile')return <div className="panel narrow"><Title tag={user.role}>Profile</Title><p>{user.email}</p><Form submit={async o=>{setUser(await api('users/me?'+query(o),'PUT'));notify('Profile saved')}}><label>Name<input name="name" required defaultValue={user.name}/></label><button>Update profile</button></Form></div>
 return <><Title tag={user.name}>{page==='tickets'?'My tickets':'Notifications'}</Title>{!list.length&&<p>Nothing here yet.</p>}{list.map(x=>x.ticket?<Pass key={x.ticket.id} {...x}/>:<section key={x.id} className="panel">{x.message}<p>{date(x.created)}</p></section>)}</>
}
function App(){
 const [route,R]=state(location.hash.slice(1)),[user,U]=state(null),[ready,readySet]=state(false),[msg,N]=state(''),timer=useRef()
 notify=text=>{N(text);clearTimeout(timer.current);timer.current=setTimeout(()=>N(''),5500)}
 const [page='explore',id]=route.split('/')
 const [events,reload]=useData('events'),[cats,refresh]=useData('events/categories')
 effect(()=>{window.onhashchange=()=>{R(location.hash.slice(1));window.scrollTo(0,0);reload();refresh()}
 if(sessionStorage.token)api('users/me').then(U).catch(()=>sessionStorage.removeItem('token')).finally(()=>readySet(true));else readySet(true)},[])
 const admin=user?.role==='ADMIN',manager=admin||user?.role==='ORGANIZER'
 return <><header><nav><a href="#explore" className="logo"><Orbit size={31}/>gather</a><div className="links"><a href="#explore">Explore</a>
 {user&&<a href="#tickets">My tickets</a>}{manager&&<a href="#studio">Dashboard</a>}{admin&&<a href="#admin">Admin</a>}</div>
 <div className="row">{user?<><a title="Notifications" href="#notifications"><Bell/></a><a title="Profile" href="#profile"><User/>{user.name.split(' ')[0]}</a><button className="icon" title="Sign out" onClick={()=>{sessionStorage.clear();location.hash='explore';location.reload()}}><LogOut/></button></>:<><a href="#login">Sign in</a><a className="btn" href="#register">Sign up <ArrowUpRight size={17}/></a></>}</div></nav></header>
 {msg&&<button className="toast" role="alert" onClick={()=>N('')}>{msg} <X/></button>}
 <main key={route}>{!ready?'Loading…':!page||page==='explore'?<Explore events={events} cats={cats}/>:page==='event'?<Detail item={events.find(x=>x.event.id==id)} user={user}/>:!user?<Login register={page==='register'} onLogin={U}/>:page==='checkout'?<Pay id={id}/>:manager&&page==='studio'?<Studio admin={admin} cats={cats} notify={notify}/>:admin&&page==='admin'?<Admin cats={cats} refresh={refresh}/>:<Personal page={['tickets','notifications'].includes(page)?page:'profile'} user={user} setUser={U}/>}</main></>
}
createRoot(document.getElementById('root')).render(<App/>)
