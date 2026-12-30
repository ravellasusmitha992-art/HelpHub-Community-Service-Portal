import React,{useState,useEffect} from 'react';

export default function AccountSettings({user,call,onProfile}){
  const [name,setName]=useState(user.fullName);
  const [busy,setBusy]=useState(false);
  const [message,setMessage]=useState('');

  useEffect(()=>{
    setName(user.fullName);
  },[user.fullName]);

  async function save(event){
    event.preventDefault();

    const cleanedName=name.trim();

    if(cleanedName.length<2){
      setMessage('Full name must contain at least 2 characters.');
      return;
    }

    setBusy(true);
    setMessage('');

    try{
      const profile=await call('/account',{
        method:'PATCH',
        body:JSON.stringify({fullName:cleanedName})
      });

      onProfile(profile);
      setName(profile.fullName);
      setMessage('Profile updated successfully.');
    }catch(error){
      setMessage(error.message);
    }finally{
      setBusy(false);
    }
  }

  return (
    <section className="panel">
      <h2>Profile settings</h2>
      <form onSubmit={save}>
        <label>
          Full name
          <input
            value={name}
            onChange={e=>setName(e.target.value)}
            minLength={2}
            maxLength={255}
            required
          />
        </label>

        <label>
          Email
          <input value={user.email} readOnly/>
        </label>

        <label>
          Role
          <input value={user.role} readOnly/>
        </label>

        <button
          type="submit"
          disabled={busy||name.trim()===user.fullName}
          className="primary"
        >
          {busy?'Saving...':'Save name'}
        </button>
      </form>

      <p aria-live="polite">{message}</p>
    </section>
  );
}
