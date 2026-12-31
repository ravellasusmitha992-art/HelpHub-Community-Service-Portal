import React, {useState} from 'react';
import CopyIdButton from './CopyIdButton.jsx';
import DonationStatusSummary from './DonationStatusSummary.jsx';
import {copyDonationId} from './copyDonationId.js';
import {donationHistory,donationCsv} from './donationHistory.js';

export default function DonationHistory({donations,onWithdraw,busy=false}) {
  const [query,setQuery] = useState('');
  const [status,setStatus] = useState('ALL');
  const [type,setType] = useState('ALL');
  const [typeSort,setTypeSort] = useState('none');
  const types = [...new Set(donations.map(row=>row.donationType).filter(Boolean))].sort();
  const statuses = [...new Set(donations.map(row=>row.status||'PENDING'))].sort();
  const rows = donationHistory(donations,{status,type,query,typeSort});
  function download() {
    const url = URL.createObjectURL(new Blob([donationCsv(rows)],{type:'text/csv;charset=utf-8'}));
    const link = document.createElement('a');
    link.href = url;
    link.download = 'helphub-donations.csv';
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(()=>URL.revokeObjectURL(url),1000);
  }
  return <>
    <h2>My donation history</h2>
    <div className="history-filters">
      <label>Search<input type="search" value={query} onChange={e=>setQuery(e.target.value)} placeholder="Donation, item or reference"/></label>
      <label>Status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="ALL">All statuses</option>{statuses.map(s=><option key={s}>{s}</option>)}</select></label>
      <label>Type<select value={type} onChange={e=>setType(e.target.value)}><option value="ALL">All types</option>{types.map(t=><option key={t}>{t}</option>)}</select></label>
      <label>Type sort<select value={typeSort} onChange={e=>setTypeSort(e.target.value)}><option value="none">Default (newest)</option><option value="asc">Type: A–Z</option><option value="desc">Type: Z–A</option></select></label>
      <button type="button" onClick={()=>{setQuery('');setStatus('ALL');setType('ALL');setTypeSort('none')}}>Reset</button>
    </div>
    <div className="notification-toolbar"><p aria-live="polite">{rows.length} of {donations.length} donations</p><button type="button" disabled={!rows.length} onClick={download}>Export CSV</button></div>
    <DonationStatusSummary donations={rows}/>
    <div className="panel">
      {!rows.length?<p>{donations.length?'No matching donations.':'No donations recorded yet.'}</p>:rows.map(row=><article className="item" key={row.id}>
        <div><b>#{row.id} <CopyIdButton id={row.id} label="donation ID" onCopy={copyDonationId}/> · {row.donationType}</b><p>{row.itemOrAmount}</p><small>{row.createdAt?new Date(row.createdAt).toLocaleDateString():'Date unavailable'}{row.campaignId?' · Campaign #'+row.campaignId:''}</small></div>
        <div className="history-actions"><span className="history-status">{row.status||'PENDING'}</span>
        {row.status==='PENDING'&&onWithdraw&&<button disabled={busy} onClick={()=>{if(window.confirm('Withdraw this pending donation?'))onWithdraw(row.id)}}>Withdraw</button>}</div>
      </article>)}
    </div>
  </>;
}
