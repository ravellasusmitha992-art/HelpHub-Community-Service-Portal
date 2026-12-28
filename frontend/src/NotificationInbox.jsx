import React,{useState} from 'react';
import {visibleNotifications} from './notificationFilters.js';

export default function NotificationInbox({notifications,busy,markRead,markAll}){
  const [status,setStatus]=useState('ALL'),[query,setQuery]=useState('');
  const unread=notifications.filter(row=>!row.read).length;
  const rows=visibleNotifications(notifications,{status,query});
  return <>
    <div className="notification-toolbar"><h2>Notifications</h2><button disabled={busy||!unread} onClick={markAll}>Mark all as read ({unread})</button></div>
    <div className="history-filters">
      <label>Search notifications<input type="search" value={query} onChange={e=>setQuery(e.target.value)}/></label>
      <label>Read status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="ALL">All</option><option value="UNREAD">Unread</option><option value="READ">Read</option></select></label>
      <button onClick={()=>{setQuery('');setStatus('ALL')}}>Clear filters</button>
    </div>
    <p aria-live="polite">{rows.length} of {notifications.length} notifications</p>
    <div className="panel">{busy?<p>Loading notifications…</p>:rows.length===0?<p>No matching notifications.</p>:rows.map(n=><article className={`item ngo-notification-item ${n.read?'read':''}`} key={n.id}>
      <div><b>{n.title}</b><p>{n.message}</p><small>{n.createdAt?new Date(n.createdAt).toLocaleString():'Date unavailable'}</small></div>
      {n.read?<small>Read</small>:<button disabled={busy} onClick={()=>markRead(n.id)}>Mark as read</button>}
    </article>)}</div>
  </>;
}
