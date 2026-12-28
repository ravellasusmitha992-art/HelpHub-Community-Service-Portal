import React, {useState} from 'react';
import {donationHistory} from './donationHistory.js';

export default function DonationHistory({donations}) {
  const [query,setQuery] = useState('');
  const [status,setStatus] = useState('ALL');
  const [type,setType] = useState('ALL');
  const types = [...new Set(donations.map(row=>row.donationType).filter(Boolean))].sort();
  const statuses = [...new Set(donations.map(row=>row.status||'PENDING'))].sort();
  const rows = donationHistory(donations,{status,type,query});
  return <>
    <h2>Donation history</h2>
    <div className="history-filters">
      <label>Search<input type="search" value={query} onChange={e=>setQuery(e.target.value)} placeholder="Donation, item or reference"/></label>
      <label>Status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="ALL">All statuses</option>{statuses.map(s=><option key={s}>{s}</option>)}</select></label>
      <label>Type<select value={type} onChange={e=>setType(e.target.value)}><option value="ALL">All types</option>{types.map(t=><option key={t}>{t}</option>)}</select></label>
      <button type="button" onClick={()=>{setQuery('');setStatus('ALL');setType('ALL')}}>Reset</button>
    </div>
    <p aria-live="polite">{rows.length} of {donations.length} donations</p>
    <div className="panel">
      {!rows.length?<p>{donations.length?'No matching donations.':'No donations recorded yet.'}</p>:rows.map(row=><article className="item" key={row.id}>
        <div><b>#{row.id} · {row.donationType}</b><p>{row.itemOrAmount}</p><small>{row.createdAt?new Date(row.createdAt).toLocaleDateString():'Date unavailable'}{row.campaignId?' · Campaign #'+row.campaignId:''}</small></div>
        <span className="history-status">{row.status||'PENDING'}</span>
      </article>)}
    </div>
  </>;
}
