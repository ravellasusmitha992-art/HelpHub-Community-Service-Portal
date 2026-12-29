import React from 'react';
import DashboardOverview from './DashboardOverview.jsx';
import {roleNames} from './PortalShell.jsx';

const paths={
 USER:{title:'Your support journey',copy:'Raise a request and follow its progress, from review to resolution.',cta:'Raise Request',actions:['My Requests','Account'],rowType:'requests'},
 DONOR:{title:'Make giving meaningful',copy:'Record donations, support campaigns, and keep track of item pickups.',cta:'Make Donation',actions:['Donation History','Campaigns','Pickup Scheduling'],rowType:'donations'},
 VOLUNTEER:{title:'Give your time, make a difference',copy:'Discover opportunities, manage assignments and track completed work.',cta:'Available Tasks',actions:['My Tasks','Activity History'],rowType:'tasks'},
 NGO:{title:'Coordinate community impact',copy:'Review requests, organize volunteers, manage donations and campaigns.',cta:'Community Requests',actions:['Programs','Donations','Reports'],rowType:'requests'},
 ADMIN:{title:'Manage the HelpHub platform',copy:'Monitor requests, donations and volunteer activity across the community.',cta:'Help Requests',actions:['Create Task','Volunteer Tasks','Reports'],rowType:'requests'}
};
const groups={requests:['PENDING','APPROVED','COMPLETED','REJECTED','CANCELLED'],donations:['PENDING','APPROVED','RECEIVED','COMPLETED','CANCELLED'],tasks:['AVAILABLE','ASSIGNED','IN_PROGRESS','COMPLETED']};
export const humanStatus=status=>String(status||'PENDING').toLowerCase().replaceAll('_',' ').replace(/^./,s=>s.toUpperCase());
export function Status({value}){return <span className={`status-pill ${String(value||'PENDING').toLowerCase()}`}>{humanStatus(value)}</span>}
export function Distribution({items,type}){
  const statuses=groups[type]||[];
  return <div className="distribution">
    {statuses.map(status=>{const count=items.filter(item=>(item.status||'PENDING')===status).length;return <div className="distribution-row" key={status}><div><span>{humanStatus(status)}</span><b>{count}</b></div><div className="bar-track"><span className={`bar-fill ${status.toLowerCase()}`} style={{width:(items.length?count/items.length*100:0)+'%'}}/></div></div>})}
  </div>;
}
export default function OverviewContent({user,requests,donations,tasks,notifications,navigate,loading}){
  const role=user.role,config=paths[role]||paths.USER;
  const data={requests,donations,tasks},items=data[config.rowType];
  const recent=[...items].sort((a,b)=>Number(b.id||0)-Number(a.id||0)).slice(0,5);
  return <>
    <section className={`overview-welcome welcome-${role.toLowerCase()}`}>
      <div><span className="welcome-role">{roleNames[role]} workspace</span><h2>Hello, {user.fullName.split(/\s+/)[0]}.</h2><p>{config.copy}</p><button className="primary" onClick={()=>navigate(config.cta)}>{config.cta} <span>→</span></button></div>
      <div className="welcome-decoration" aria-hidden="true"><span>♥</span><span>✳</span><span>♡</span></div>
    </section>
    {loading&&<p className="loading-text" role="status">Loading your latest workspace data…</p>}
    <DashboardOverview role={role} requests={requests} donations={donations} tasks={tasks} notifications={notifications} navigate={navigate}/>
    <div className="overview-grid">
      <section className="panel overview-panel"><div className="panel-heading"><div><h2>{config.title}</h2><p>Status breakdown</p></div><span className="total-chip">{items.length} records</span></div><Distribution items={items} type={config.rowType}/></section>
      <section className="panel overview-panel"><div className="panel-heading"><div><h2>Quick actions</h2><p>Go straight to your next step.</p></div></div>
        <div className="action-list">{[config.cta,...config.actions].map(action=><button key={action} onClick={()=>navigate(action)}>{action}<span aria-hidden="true">↗</span></button>)}</div>
      </section>
    </div>
    <section className="panel overview-panel"><div className="panel-heading"><div><h2>Recent {config.rowType}</h2><p>Latest records in your workspace</p></div><button className="secondary" onClick={()=>navigate(config.rowType==='requests'?(role==='USER'?'My Requests':config.cta):config.rowType==='donations'?'Donation History':'Available Tasks')}>View all →</button></div>
      {recent.length===0?<div className="empty-state"><span>◎</span><strong>No records yet</strong><p>New activity will appear here.</p><button className="primary" onClick={()=>navigate(config.cta)}>{config.cta}</button></div>:<div className="recent-list">{recent.map(row=><article className="item" key={row.id}><div><strong>{row.title||row.category||row.donationType||'Record'} <small>#{row.id}</small></strong><p>{row.description||row.itemOrAmount||row.location||'Community activity'}</p></div><Status value={row.status}/></article>)}</div>}
    </section>
  </>;
}
