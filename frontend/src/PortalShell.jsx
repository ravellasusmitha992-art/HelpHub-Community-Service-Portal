import React,{useState,useEffect} from 'react';
import {Brand} from './PublicSite.jsx';

export const roleNames={USER:'Community member',DONOR:'Donor',VOLUNTEER:'Volunteer',NGO:'Organization',ADMIN:'Administrator'};
const glyphs={'Overview':'⌂','Raise Request':'＋','My Requests':'▤','Help Requests':'▤','Community Requests':'▤','Make Donation':'♡','Donation History':'▤','Donations':'♡','Recurring Donations':'↻','Campaigns':'◉','Pickup Scheduling':'⇄','Pickups':'⇄','Available Tasks':'⚑','My Tasks':'☑','Activity History':'◷','Volunteer Tasks':'⚑','Create Task':'＋','Volunteers':'✳','Programs':'▦','Reports':'▥','Insights':'▥','Notifications':'●','Account':'⚙'};
export default function PortalShell({user,tab,nav,navigate,logout,unread,refresh,loading,notice,clearNotice,loadError,children}){
  const [menu,setMenu]=useState(false);
  useEffect(()=>{setMenu(false)},[tab]);
  function open(page){navigate(page);setMenu(false);window.scrollTo(0,0)}
  return <div className="portal-layout">
    {menu&&<button className="nav-overlay" aria-label="Close navigation" onClick={()=>setMenu(false)}/>}
    <aside className={`portal-sidebar ${menu?'sidebar-open':''}`} aria-label="Workspace navigation">
      <Brand onClick={()=>open('Overview')}/>
      <div className="sidebar-role">{roleNames[user.role]} workspace</div>
      <nav className="sidebar-nav" aria-label="Dashboard pages">
        {nav.map(page=><button key={page} className={`nav-item ${tab===page?'selected':''}`} aria-current={tab===page?'page':undefined} onClick={()=>open(page)}>
          <span aria-hidden="true" className="nav-glyph">{glyphs[page]||'•'}</span><span>{page}</span>{page==='Notifications'&&unread>0&&<span className="ngo-notification-count">{unread}</span>}
        </button>)}
      </nav>
      <div className="sidebar-bottom">
        <button className={`nav-item ${tab==='Account'?'selected':''}`} aria-current={tab==='Account'?'page':undefined} onClick={()=>open('Account')}><span className="nav-glyph">⚙</span> Account settings</button>
        <div className="sidebar-account"><span className="avatar">{user.fullName.charAt(0).toUpperCase()}</span><div><strong>{user.fullName}</strong><small>{user.email}</small></div></div>
        <button className="nav-item signout" onClick={()=>logout()}><span className="nav-glyph">↪</span> Sign out</button>
      </div>
    </aside>
    <div className="portal-content">
      <header className="portal-header"><div className="header-left"><button className="menu-toggle" aria-label="Open navigation" aria-expanded={menu} onClick={()=>setMenu(v=>!v)}>☰</button><div><small>{roleNames[user.role]} / Workspace</small><h1>{tab==='Overview'?'Dashboard':tab}</h1></div></div>
        <div className="header-actions"><button className="secondary refresh-button" disabled={loading} onClick={refresh}>{loading?'Refreshing…':'↻ Refresh'}</button><button className="account-avatar" aria-label="Account settings" onClick={()=>open('Account')}>{user.fullName.charAt(0).toUpperCase()}</button></div>
      </header>
      <main className="workspace-main" aria-busy={loading}>
        {loadError&&<div className="error load-alert" role="alert"><span>{loadError}</span><button type="button" onClick={refresh}>Retry</button></div>}
        {notice?.message&&<div className={`notice-box ${notice.kind==='success'?'success-box':'error'}`} role={notice.kind==='success'?'status':'alert'}><span>{notice.message}</span><button type="button" onClick={clearNotice} aria-label="Dismiss message">×</button></div>}
        {children}
      </main>
      <footer className="portal-footer">HelpHub <span>Community service made simple</span></footer>
    </div>
  </div>;
}
