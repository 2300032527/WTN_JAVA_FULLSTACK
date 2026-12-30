// Manual integration test. Creates one demo attendee, event and paid pass per run.
import assert from 'node:assert/strict'
const base='http://127.0.0.1:8080/', password=process.env.DEMO_PASS||'Gather@2026'
let token=''
async function call(path,method='GET',body,status=200){
 const r=await fetch(base+'api/'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:JSON.stringify(body)})
 const data=await r.text()
 assert.equal(r.status,status,path+' '+r.status+' '+data.slice(0,350))
 return data&&JSON.parse(data)
}
const login=async email=>token=(await call('auth/login','POST',{email,password})).token
assert.match(await (await fetch(base)).text(),/Gather/)
const stamp=Date.now(),email='demo'+stamp+'@gather.test'
const cat=(await call('events/categories'))[0].id
await call('auth/register','POST',{name:'Test Attendee',role:'USER',login:{email,password}})
await login('organizer@gather.test')
const organizer=token
const event=await call('events','POST',{category:cat,title:'Integration workshop '+stamp,venue:'Demo Hall',capacity:1,price:100,description:'Local smoke test',starts:new Date(stamp+3600000)})
await call('events/'+event.id+'/review?status=LIVE','PUT',undefined,403)
await login('admin@gather.test')
await call('events/'+event.id+'/review?status=LIVE','PUT')
assert.ok((await call('events')).some(x=>x.event.id===event.id))
await login(email)
assert.equal((await call('users/me')).role,'USER')
await call('users/all','GET',undefined,403)
const attendee=token
const t=await call('tickets/'+event.id,'POST')
assert.equal((await call('payments/'+t.id+'/order','POST')).mode,'Simulation')
const paid=await call('payments/'+t.id+'/confirm','POST',{})
assert.equal(paid.status,'PAID')
assert.equal((await call('tickets'))[0].ticket.code,paid.code)
const qr=await fetch(base+'api/tickets/'+t.id+'/qr',{headers:{Authorization:'Bearer '+token}})
assert.equal(qr.headers.get('content-type'),'image/png')
assert.ok((await qr.arrayBuffer()).byteLength>200)
token=organizer
await call('tickets/'+event.id,'POST',undefined,400)
const path='checkin/'+event.id+'?code='+paid.code
await call(path,'POST')
await call(path,'POST',undefined,400)
assert.notEqual((await call('organizers/'+event.id))[0].attendance,'Absent')
token=attendee
for(let i=0;i<30;i++){
 if((await call('notifications')).length>=2)break
 await new Promise(resolve=>setTimeout(resolve,1000))
}
assert.equal((await call('notifications')).length,2)
console.log('PASS: registration, roles, event approval, booking, payment simulation, QR, capacity, duplicate check-in, reports and Kafka notifications.',event.id,t.id,email)
