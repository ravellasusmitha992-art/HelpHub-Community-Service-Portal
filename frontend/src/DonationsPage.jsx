import React,{useState} from 'react';
import {Status} from './OverviewContent.jsx';
import CopyIdButton from './CopyIdButton.jsx';
import DonationStatusSummary from './DonationStatusSummary.jsx';
import {copyDonationId} from './copyDonationId.js';
import {DONATION_STATUSES, donationHistory} from './donationHistory.js';
const types=['Food','Clothes','Money','Medical supplies','Books'];
export function DonationForm({onSubmit,busy,anonymous,setAnonymous}){
  const [form,setForm]=useState({donationType:'Food',itemOrAmount:''});
  return <section className="panel"><h2>Record a donation</h2><p className="muted">Record a pledged donation. No payment is processed here.</p>
    <form className="embedded-form" onSubmit={e=>{e.preventDefault();onSubmit(form,()=>setForm({donationType:'Food',itemOrAmount:''}))}}>
      <label>Donation type<select value={form.donationType} onChange={e=>setForm({donationType:e.target.value,itemOrAmount:''})}>{types.map(x=><option key={x}>{x}</option>)}</select></label>
      <label>{form.donationType==='Money'?'Amount':'Item details'}<input type={form.donationType==='Money'?'number':'text'} min={form.donationType==='Money'?'0.01':undefined} max={form.donationType==='Money'?'999999999.99':undefined} step={form.donationType==='Money'?'0.01':undefined} maxLength={255} required placeholder={form.donationType==='Money'?'Amount (e.g. 500.00)':'Describe the items you want to donate'} value={form.itemOrAmount} onChange={e=>setForm(v=>({...v,itemOrAmount:e.target.value}))}/></label>
      <label className="check-label"><input type="checkbox" checked={anonymous} onChange={e=>setAnonymous(e.target.checked)}/> Give anonymously in public displays</label><small>Authorized donation processors can view donor details.</small>
      <button className="primary" disabled={busy}>{busy?'Recording…':'Record donation'}</button>
    </form>
  </section>;
}
export default function DonationsPage({role,rows,busy,loading,onStatus,onClaim}){
  const [status,setStatus]=useState('ALL'),[type,setType]=useState('ALL'),[query,setQuery]=useState(''),[typeSort,setTypeSort]=useState('none');
  const matching=donationHistory(rows,{status,type,query,typeSort});
  return <section className="panel"><div className="panel-heading"><div><h2>{role==='NGO'?'Donation processing':'Donation records'}</h2><p>{matching.length} of {rows.length} records</p></div><button className="secondary" onClick={()=>{setStatus('ALL');setType('ALL');setQuery('');setTypeSort('none')}}>Reset</button></div>
    <div className="filter-toolbar"><label>Search<input type="search" value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search donations or items"/></label><label>Type<select value={type} onChange={e=>setType(e.target.value)}><option value="ALL">All donation types</option>{types.map(x=><option key={x}>{x}</option>)}</select></label><label>Status<select value={status} onChange={e=>setStatus(e.target.value)}>{['ALL',...DONATION_STATUSES].map(x=><option key={x}>{x}</option>)}</select></label><label>Type sort<select value={typeSort} onChange={e=>setTypeSort(e.target.value)}><option value="none">Default (newest)</option><option value="asc">Type: A–Z</option><option value="desc">Type: Z–A</option></select></label></div>
    <DonationStatusSummary donations={matching}/>
    {loading?<p role="status">Loading donations…</p>:!matching.length?<div className="empty-state"><strong>No matching donations</strong><p>Donation records will appear here.</p></div>:matching.map(row=><article key={row.id} className="item"><div><strong>{row.donationType} · #{row.id} <CopyIdButton id={row.id} label="donation ID" onCopy={copyDonationId}/></strong><p>{row.itemOrAmount}</p><p>{row.donorName}{row.donorEmail?' · '+row.donorEmail:''}</p><small>{row.createdAt?new Date(row.createdAt).toLocaleDateString():'Date unavailable'}</small></div><Status value={row.status}/>
      {role==='NGO'&&(!row.status||row.status==='PENDING')&&<button disabled={busy} onClick={()=>onStatus(row.id,'APPROVED')}>Approve</button>}
      {role==='NGO'&&row.status==='APPROVED'&&!row.ngoEmail&&<button disabled={busy} onClick={()=>onClaim(row.id)}>Claim donation</button>}
      {role==='NGO'&&row.status==='APPROVED'&&row.ngoEmail&&<button disabled={busy} onClick={()=>onStatus(row.id,'RECEIVED')}>Mark received</button>}
      {role==='NGO'&&row.status==='RECEIVED'&&<button disabled={busy} onClick={()=>onStatus(row.id,'COMPLETED')}>Complete</button>}
    </article>)}
  </section>;
}
