import React from 'react';
import {Distribution} from './OverviewContent.jsx';
import {csvField} from './donationHistory.js';

export default function ReportsPage({requests,donations,tasks}){
  const received=donations.filter(d=>['RECEIVED','COMPLETED'].includes(d.status)&&d.donationType==='Money').reduce((sum,d)=>{const amount=Number(d.amount??d.itemOrAmount);return Number.isFinite(amount)&&amount>0?sum+amount:sum},0);
  const tracked=tasks.filter(t=>t.status==='COMPLETED'&&Number.isFinite(t.serviceHours)&&t.serviceHours>=0).reduce((sum,t)=>sum+t.serviceHours,0);
  const datasets=[['Requests',requests,'requests'],['Donations',donations,'donations'],['Volunteer tasks',tasks,'tasks']];
  function exportReport(){
    const rows=[['Area','Status','Count']];
    for(const [name,items] of datasets)for(const status of [...new Set(items.map(row=>row.status||'PENDING'))].sort())rows.push([name,status,items.filter(row=>(row.status||'PENDING')===status).length]);
    rows.push(['Donations','Received monetary total',received.toFixed(2)],['Volunteers','Tracked completed hours',tracked.toFixed(2)]);
    const url=URL.createObjectURL(new Blob([rows.map(r=>r.map(csvField).join(',')).join('\r\n')+'\r\n'],{type:'text/csv;charset=utf-8'}));
    const link=document.createElement('a');link.href=url;link.download='helphub-platform-report.csv';document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
  }
  return <>
    <div className="panel-heading"><div><h2>Community activity report</h2><p>Counts reflect all records visible to administrators.</p></div><button className="primary" onClick={exportReport}>Download CSV</button></div>
    <div className="stats">{datasets.map(([name,items])=><article key={name}><small>{name}</small><b>{items.length}</b></article>)}<article><small>Recorded service hours</small><b>{tracked.toFixed(2)}</b></article></div>
    <div className="report-grid">{datasets.map(([name,items,type])=><section className="panel" key={name}><h3>{name}</h3><Distribution items={items} type={type}/></section>)}<section className="panel"><h3>Donation receipts</h3><p>Monetary contributions marked received or completed.</p><strong className="large-number">{received.toFixed(2)}</strong><p>Records only; HelpHub does not process payments.</p></section></div>
  </>;
}
