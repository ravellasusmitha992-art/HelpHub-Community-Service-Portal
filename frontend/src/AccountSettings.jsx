import React,{useState,useEffect} from 'react';

export default function AccountSettings({user,call,onProfile}){
  const [name,setName]=useState(user.fullName),[busy,setBusy]=useState(false),[message,setMessage]=useState('');
  useEffect(()=>{setName(user.fullName)},[user.fullName]);
  async function save(event){
    event.preventDefault();setBusy(true);setMessage('');
    try{const profile=await call('/account',{method:'PATCH',body:JSON.stringify({fullName:name})});onProfile(profile);setMessage('Profile updated.')}
    catch(error){setMessage(error.message)}finally{setBusy(false)}
  }
  return <section className="panel">
    <h2>Account settings</h2>
    <form onSubmit={save}>
      <label>Full name<input value={name} onChange={e=>setName(e.target.value)} maxLength={255} required/></label>
      <label>Email<input value={user.email} readOnly/></label>
      <label>Role<input value={user.role} readOnly/></label>
      <button disabled={busy||name.trim()===user.fullName} className="primary">Save name</button>
    </form><p aria-live="polite">{message}</p>
  </section>;
}
