import React,{useState} from 'react';
import {Status} from './OverviewContent.jsx';
export default function ProgramsPage({tasks,email,onCreate,navigate,loading}){
  const [form,setForm]=useState({title:'',description:'',location:''}),[busy,setBusy]=useState(false);
  const own=tasks.filter(row=>row.assignedNgoEmail===email);
  function change(e){setForm(value=>({...value,[e.target.name]:e.target.value}))}
  async function submit(e){
    e.preventDefault();if(busy)return;setBusy(true);
    try{if(await onCreate(form))setForm({title:'',description:'',location:''})}finally{setBusy(false)}
  }
  return <div className="content-grid">
    <section className="panel"><h2>Create community program</h2><p className="muted">Publish a volunteer opportunity for this organization.</p>
      <form className="embedded-form" onSubmit={submit}>
        <label>Program title<input name="title" value={form.title} required maxLength={255} onChange={change} placeholder="Meal distribution"/></label>
        <label>Location<input name="location" value={form.location} required maxLength={255} onChange={change} placeholder="Community centre"/></label>
        <label>Description<textarea name="description" value={form.description} maxLength={2000} onChange={change} placeholder="Describe the work volunteers will do"/></label>
        <button className="primary" disabled={busy||loading}>{busy?'Publishing…':'Publish program'}</button>
      </form>
    </section>
    <section className="panel"><div className="panel-heading"><h2>Your programs and assignments</h2><button className="secondary" onClick={()=>navigate('Volunteers')}>Assign volunteers →</button></div>
      {loading?<p>Loading programs…</p>:own.length===0?<div className="empty-state"><strong>No programs yet</strong><p>Create an opportunity to get started.</p></div>:own.map(task=><article key={task.id} className="item"><div><strong>{task.title}</strong><p>{task.location}</p><small>{task.volunteerName||'Unassigned'}</small></div><Status value={task.status}/></article>)}
    </section>
  </div>;
}
