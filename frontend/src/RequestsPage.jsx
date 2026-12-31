import React,{useEffect,useRef,useState} from 'react';
import RequestEditor from './RequestEditor.jsx';
import {copyRequestId} from './copyRequestId.js';
import {REQUEST_DESCRIPTION_MAX_LENGTH, formatDescriptionCount} from './requestDescription.js';
import {defaultRequestFilters, filterRequests} from './recordFilters.js';
import {Status} from './OverviewContent.jsx';

const categories=['Food','Clothes','Medical','Education','Emergency','Other'];
const priorities=['LOW','MEDIUM','HIGH'];
export function RaiseRequest({onSubmit,busy}){
  const [form,setForm]=useState({category:'Food',description:'',location:'',priority:'MEDIUM'});
  const change=e=>setForm(v=>({...v,[e.target.name]:e.target.value}));
  return <section className="panel"><h2>Tell us what support you need</h2><p className="muted">Your request will be reviewed by an organization. You can track its status from My Requests.</p>
    <form className="embedded-form" onSubmit={e=>{e.preventDefault();onSubmit(form,()=>setForm({category:'Food',description:'',location:'',priority:'MEDIUM'}))}}>
      <div className="form-grid"><label>Category<select name="category" value={form.category} onChange={change}>{categories.map(x=><option key={x}>{x}</option>)}</select></label><label>Priority<select name="priority" value={form.priority} onChange={change}>{priorities.map(x=><option key={x}>{x}</option>)}</select></label>
        <label className="span-all">Location<input name="location" placeholder="Area or community" maxLength={255} required value={form.location} onChange={change}/></label>
        <label className="span-all">Description<textarea name="description" placeholder="Describe the help needed" maxLength={REQUEST_DESCRIPTION_MAX_LENGTH} required value={form.description} onChange={change}/><small>{formatDescriptionCount(form.description)}</small></label>
      </div><button className="primary" disabled={busy}>{busy?'Submitting…':'Submit request'}</button>
    </form>
  </section>;
}
export default function RequestsPage({role,requests,volunteers,loading,onEdit,onCancel,onStatus,onAssign,busy}){
  const [filters,setFilters]=useState(defaultRequestFilters),[choices,setChoices]=useState({}),[copyStatus,setCopyStatus]=useState({});
  const copyTimers=useRef({});
  useEffect(()=>()=>{Object.values(copyTimers.current).forEach(clearTimeout);},[]);
  const handleCopyId=async id=>{
    const copied=await copyRequestId(id),key=String(id);
    if(copyTimers.current[key])clearTimeout(copyTimers.current[key]);
    setCopyStatus(v=>({...v,[key]:copied?'copied':'failed'}));
    copyTimers.current[key]=setTimeout(()=>{
      setCopyStatus(v=>{if(!(key in v))return v;const next={...v};delete next[key];return next;});
      delete copyTimers.current[key];
    },2000);
  };
  const matching=filterRequests(requests,filters),change=e=>setFilters(v=>({...v,[e.target.name]:e.target.value}));
  const isNgo=role==='NGO',isAdmin=role==='ADMIN';
  return <section className="panel"><div className="panel-heading"><div><h2>{role==='USER'?'My help requests':'Community help requests'}</h2><p>{matching.length} of {requests.length} requests</p></div><button className="secondary" onClick={()=>setFilters(defaultRequestFilters)}>Reset filters</button></div>
    <div className="filter-toolbar"><label>Search<input type="search" name="query" value={filters.query} placeholder="Find community requests…" onChange={change}/></label><label>Status<select name="status" value={filters.status} onChange={change}>{['ALL','PENDING','APPROVED','COMPLETED','REJECTED','CANCELLED'].map(x=><option value={x} key={x}>{x==='ALL'?'All statuses':x}</option>)}</select></label>
      <label>Category<select name="category" value={filters.category} onChange={change}><option value="ALL">All categories</option>{categories.map(x=><option key={x}>{x}</option>)}</select></label><label>Priority<select name="priority" value={filters.priority} onChange={change}><option value="ALL">All priorities</option>{priorities.map(x=><option key={x}>{x}</option>)}</select></label><label>Location<input name="location" value={filters.location} onChange={change}/></label>
      <label>From<input type="date" name="start" value={filters.start} onChange={change}/></label><label>To<input type="date" name="end" value={filters.end} min={filters.start||undefined} onChange={change}/></label>
      <label>Sort<select name="sort" value={filters.sort} onChange={change}><option value="newest">Newest first</option><option value="oldest">Oldest first</option></select></label>
      <label>Priority sort<select name="prioritySort" value={filters.prioritySort} onChange={change}><option value="none">Date order only</option><option value="highest">Highest priority first</option><option value="lowest">Lowest priority first</option></select></label>
    </div>
    {filters.start&&filters.end&&filters.start>filters.end&&<p className="error" role="alert">End date must not precede the start date.</p>}
    {loading?<p role="status">Loading requests…</p>:matching.length===0?<div className="empty-state"><strong>No matching requests</strong><p>Requests will be shown here when available.</p></div>:matching.map(row=>{
      const canEdit=role==='USER'&&row.status==='PENDING'&&!row.managedByNgoEmail&&!row.assignedVolunteerEmail;
      const copyState=copyStatus[String(row.id)];
      return <article className="item request-row" key={row.id}><div><strong>{row.category} · {row.requesterName} <small>#{row.id}</small> <button type="button" className={`copy-id-button${copyState?' '+copyState:''}`} aria-label={copyState==='copied'?`Copied request ID ${row.id}`:copyState==='failed'?`Failed to copy request ID ${row.id}`:`Copy request ID ${row.id}`} onClick={()=>handleCopyId(row.id)}>{copyState==='copied'?'Copied!':copyState==='failed'?'Copy failed':'Copy ID'}</button></strong><p>{row.description}</p><p>{row.location} · {row.priority||'MEDIUM'} priority</p><small>{row.createdAt?new Date(row.createdAt).toLocaleDateString():'Date unavailable'}{isNgo&&row.requesterEmail?' · '+row.requesterEmail:''}</small>{row.assignedVolunteerEmail&&isNgo&&<p>Volunteer: {volunteers.find(v=>v.email===row.assignedVolunteerEmail)?.fullName||row.assignedVolunteerEmail}</p>}</div>
        <Status value={row.status}/>
        {canEdit&&<><RequestEditor request={row} onSave={onEdit}/><button type="button" disabled={busy} onClick={()=>{if(window.confirm('Cancel this pending request?'))onCancel(row.id)}}>Cancel request</button></>}
        {(isNgo||isAdmin)&&row.status==='PENDING'&&<div className="record-actions"><button disabled={busy} onClick={()=>onStatus(row.id,'APPROVED')}>Approve</button><button disabled={busy} onClick={()=>onStatus(row.id,'REJECTED')}>Reject</button></div>}
        {isNgo&&row.status==='APPROVED'&&!row.assignedVolunteerEmail&&<div className="ngo-assignment"><select aria-label={`Assign volunteer to request ${row.id}`} value={choices[row.id]||''} onChange={e=>setChoices(v=>({...v,[row.id]:e.target.value}))}><option value="">Select available volunteer</option>{volunteers.filter(v=>v.available).map(v=><option key={v.email} value={v.email}>{v.fullName}</option>)}</select><button disabled={busy||!choices[row.id]} onClick={()=>onAssign(row.id,choices[row.id])}>Assign</button></div>}
        {(isNgo||isAdmin)&&row.status==='APPROVED'&&<button disabled={busy} onClick={()=>onStatus(row.id,'COMPLETED')}>Complete request</button>}
      </article>;
    })}
  </section>;
}
