import React,{useState} from 'react';
import {Brand} from './PublicSite.jsx';
import {registrationRoles,registrationError} from './publicRoutes.js';

export default function AuthPage({mode,role,navigate,onLogin,authenticate,sessionMessage}){
  const register=mode==='register';
  const [form,setForm]=useState({fullName:'',email:'',password:'',confirm:'',role:role||'USER'});
  const [visible,setVisible]=useState(false),[busy,setBusy]=useState(false),[error,setError]=useState('');
  function change(event){const {name,value}=event.target;setForm(f=>({...f,[name]:value}));setError('')}
  async function submit(event){
    event.preventDefault();if(busy)return;
    setError('');
    if(register){const invalid=registrationError(form);if(invalid){setError(invalid);return}}
    setBusy(true);
    try{
      const payload=register?{fullName:form.fullName.trim(),email:form.email.trim(),password:form.password,role:form.role}:{email:form.email.trim(),password:form.password};
      const account=await authenticate(mode,payload);onLogin(account);
    }catch(err){setError(err.message||'Could not connect to HelpHub. Try again.')}
    finally{setBusy(false)}
  }
  return <div className="auth-page">
    <section className="auth-story">
      <Brand light onClick={()=>navigate('home')}/>
      <div className="story-content"><span className="story-icon" aria-hidden="true">♡</span><h1>Helping each other changes everything.</h1><p>A shared space for community care, meaningful volunteering and transparent support.</p>
        <div className="story-checks"><span>✓ Role-specific workspaces</span><span>✓ Request and donation tracking</span><span>✓ Volunteer activities and campaigns</span></div>
      </div>
      <p className="story-footer">HelpHub · Community service made simple</p>
    </section>
    <section className="auth-content">
      <div className="auth-top"><button className="button-quiet" onClick={()=>navigate('home')}>← Back to home</button><span>{register?'Already a member?':'New to HelpHub?'} <button className="link-button" onClick={()=>navigate(register?'login':'register')}>{register?'Sign in':'Create account'}</button></span></div>
      <div className="auth-card">
        <h2>{register?'Join your community.':'Welcome back.'}</h2>
        <p className="muted">{register?'Create an account and choose how you want to help.':'Sign in to access your personal workspace.'}</p>
        <form className="auth-form" onSubmit={submit}>
          {register&&<label>Full name<input name="fullName" autoComplete="name" value={form.fullName} maxLength={255} onChange={change} placeholder="Your full name" required/></label>}
          <label>Email address<input name="email" type="email" autoComplete="email" maxLength={254} value={form.email} onChange={change} placeholder="you@example.com" required/></label>
          <div className="form-field"><label htmlFor="auth-password">Password</label><div className="password-field"><input id="auth-password" name="password" autoComplete={register?'new-password':'current-password'} type={visible?'text':'password'} value={form.password} onChange={change} minLength={register?8:undefined} placeholder={register?'At least 8 characters':'Enter your password'} required/><button type="button" onClick={()=>setVisible(v=>!v)} aria-label={visible?'Hide password':'Show password'}>{visible?'Hide':'Show'}</button></div></div>
          {register&&<><label>Confirm password<input name="confirm" type={visible?'text':'password'} autoComplete="new-password" value={form.confirm} onChange={change} required/></label>
            <fieldset className="account-types"><legend>Choose account type</legend><div className="account-options">{Object.entries(registrationRoles).map(([key,info])=><label key={key} className={form.role===key?'chosen':''}>
              <input type="radio" name="role" value={key} checked={form.role===key} onChange={change}/><span><b>{info.title}</b><small>{info.description}</small></span></label>)}</div></fieldset></>}
          {sessionMessage&&!error&&<p role="status" className="notice">{sessionMessage}</p>}
          {error&&<p role="alert" className="error">{error}</p>}
          <button className="primary full" disabled={busy}>{busy?'Please wait…':register?'Create account':'Sign in'} <span aria-hidden="true">→</span></button>
        </form>
        <p className="auth-privacy">Your password is securely hashed. Admin registration is not public.</p>
      </div>
    </section>
  </div>;
}
