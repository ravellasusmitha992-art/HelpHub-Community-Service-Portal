import React,{useState,useEffect,useRef}from'react';
import DonorFeatures from './DonorFeatures.jsx';
import PublicSite from './PublicSite.jsx';
import AuthPage from './AuthPage.jsx';
import {publicRoute} from './publicRoutes.js';
import DonationHistory from './DonationHistory.jsx';
import NgoPickups from './NgoPickups.jsx';
import AccountSettings from './AccountSettings.jsx';
import InsightsPage from './insights/InsightsPage.jsx';
import CampaignContributions from './CampaignContributions.jsx';
import NotificationInbox from './NotificationInbox.jsx';
import PortalShell from './PortalShell.jsx';
import OverviewContent from './OverviewContent.jsx';
import ReportsPage from './ReportsPage.jsx';
import ProgramsPage from './ProgramsPage.jsx';
import RequestsPage,{RaiseRequest} from './RequestsPage.jsx';
import DonationsPage,{DonationForm} from './DonationsPage.jsx';
import VolunteerActivity from './VolunteerActivity.jsx';
import {loadSession,saveSession,clearSession} from './session.js';
import {filterVolunteerTasks} from './recordFilters.js';
import {apiBase,requestJson} from './api.js';
const API=apiBase(import.meta.env.VITE_API_URL);
export default function App() {
  const [user,U]=useState(loadSession),[sessionMessage,SM]=useState(''),[route,setRoute]=useState(()=>publicRoute(window.location.hash));
  useEffect(()=>{const changed=()=>setRoute(publicRoute(window.location.hash));window.addEventListener('hashchange',changed);return()=>window.removeEventListener('hashchange',changed)},[]);
  function navigate(page,role='USER'){const hash=page==='register'?'#register/'+role:page==='login'?'#login':'';if(window.location.hash!==hash)window.location.hash=hash;setRoute(publicRoute(hash));window.scrollTo(0,0)}
  const activeToken=useRef(user?.token);
  function login(d){saveSession(d);activeToken.current=d.token;SM('');window.history.replaceState(null,'',window.location.pathname+window.location.search);U(d);window.scrollTo(0,0)}
  function logout(token,message=''){
    if(activeToken.current!==token)return;
    activeToken.current=undefined;clearSession();SM(message);U(null);navigate(message?'login':'home');
  }
  function onProfile(profile){
    if(activeToken.current!==user?.token||!user||profile.email!==user.email||profile.role!==user.role)throw Error('Invalid account response.');
    const updated={...user,fullName:profile.fullName};saveSession(updated);U(updated);
  }
  if(user)return <Workspace key={user.token} user={user} logout={message=>logout(user.token,message)} onProfile={onProfile}/>;
  if(route.page==='home')return <PublicSite navigate={navigate}/>;
  return <AuthPage key={route.page+route.role} mode={route.page} role={route.role} navigate={navigate} onLogin={login} sessionMessage={sessionMessage} authenticate={(mode,body)=>requestJson(API,'/auth/'+mode,{method:'POST',body:JSON.stringify(body)})}/>;
}
function Workspace({user,logout,onProfile}) {
  const role=user.role;
  const navigation={ADMIN:['Overview','Help Requests','Donations','Volunteer Tasks','Create Task','Reports'],USER:['Overview','Raise Request','My Requests'],DONOR:['Overview','Make Donation','Donation History','Recurring Donations','Campaigns','Pickup Scheduling'],VOLUNTEER:['Overview','Available Tasks','My Tasks','Activity History'],NGO:['Overview','Community Requests','Donations','Pickups','Volunteers','Programs','Campaigns','Reports','Notifications']};
  const nav=[...(navigation[role]||['Overview']), 'Insights'];
  const [tab,T]=useState('Overview');
  const [req,R]=useState([]),[don,D]=useState([]),[tasks,Q]=useState([]);
  const [campaigns,CAM]=useState([]),[campaignMetrics,CM]=useState([]),[volunteers,VOL]=useState([]),[ngoReport,NR]=useState(null),[ngoNotifications,NN]=useState([]),[ngoPickups,NP]=useState([]);
  const [recurringDonations,RD]=useState([]),[activeCampaigns,AC]=useState([]),[donorPickups,DP]=useState([]);
  const [loading,setLoading]=useState(true),[loadError,setLoadError]=useState(''),[busy,setBusy]=useState(false),[notice,setNotice]=useState(null);
  const loadSequence=useRef(0),mutationLock=useRef(false);
  const [ngoChoices,NC]=useState({}),[campaignForm,CF]=useState({title:'',description:'',location:'',startDate:'',endDate:''});
  const [tf,TF]=useState({title:'',description:'',volunteerName:'',location:''});
  const [volunteerTaskStatus,VTS]=useState('ALL'),[volunteerTaskSearch,VTSR]=useState(''),[volunteerTaskSort,VTSS]=useState('none'),[volunteerTaskHoursSort,VTHS]=useState('none');
  const [recurringForm,RF]=useState({donationType:'Food',itemOrAmount:'',frequency:'WEEKLY',startDate:'',anonymous:false}),[donorAnonymous,DA]=useState(false),[campaignAmounts,CA]=useState({}),[pickupForms,PF]=useState({});
  const taskLoading=loading,ngoLoading=loading,donorLoading=loading||busy;
  const volunteerBusy=tasks.some(task=>task.volunteerEmail===user.email&&['ASSIGNED','IN_PROGRESS'].includes(task.status));
  const matchingTasks=role==='VOLUNTEER'?filterVolunteerTasks(tasks,tab,volunteerTaskStatus,volunteerTaskSearch,volunteerTaskSort,tab==='Activity History'?volunteerTaskHoursSort:'none'):tasks;
  const unreadNgoCount=ngoNotifications.filter(x=>!x.read).length;
  function navigate(page){T(nav.includes(page)||page==='Account'?page:'Overview');window.scrollTo(0,0)}
  function message(text,kind='error'){setNotice(text?{message:text,kind}:null)}
  async function call(path,opts={}) {
    try{return await requestJson(API,path,opts,user.token)}
    catch(error){if(error.status===401)logout('Your session expired. Please sign in again.');throw error}
  }
  async function load(){
    const sequence=++loadSequence.current;
    setLoading(true);
    const sources=[];
    if(['USER','ADMIN','NGO'].includes(role))sources.push(['/requests',R]);
    if(['DONOR','ADMIN','NGO'].includes(role))sources.push(['/donations',D]);
    if(['VOLUNTEER','ADMIN','NGO'].includes(role))sources.push(['/tasks',Q]);
    if(role==='NGO')sources.push(['/ngo/campaigns',CAM],['/ngo/campaigns/contributions',CM],['/ngo/volunteers',VOL],['/ngo/reports',NR],['/ngo/notifications',NN],['/ngo/pickups',NP]);
    if(role==='DONOR')sources.push(['/donor/recurring',RD],['/donor/campaigns',AC],['/donor/pickups',DP]);
    const results=await Promise.allSettled(sources.map(([path])=>call(path)));
    if(sequence!==loadSequence.current)return;
    const errors=[];
    results.forEach((result,index)=>{if(result.status==='fulfilled')sources[index][1](result.value);else errors.push(result.reason.message||'Request failed.')});
    setLoadError(errors.length?'Some workspace data could not be loaded. '+errors[0]:'');setLoading(false);
  }
  useEffect(()=>{load();return()=>{loadSequence.current++}},[user.token]);
  useEffect(()=>{
    if(role!=='NGO')return undefined;
    let active=true;const refresh=async()=>{try{const rows=await call('/ngo/notifications');if(active)NN(rows)}catch{/* Manual refresh reports errors. */}};
    const timer=setInterval(refresh,30000);return()=>{active=false;clearInterval(timer)};
  },[user.token]);
  async function mutate(path,opts,success,reset){
    if(mutationLock.current)return false;
    mutationLock.current=true;setBusy(true);message('');
    try{
      await call(path,opts);await load();if(reset)reset();message(success,'success');return true;
    }catch(error){message(error.message);return false}
    finally{mutationLock.current=false;setBusy(false)}
  }
  function patch(path,success='Record updated.'){return mutate(path,{method:'PATCH'},success)}
  function taskAction(path,success,method='PATCH'){return mutate(path,{method},success)}
  function ngoAction(path,success,method='PATCH',body){return mutate(path,{method,body:body?JSON.stringify(body):undefined},success)}
  function submit(event,path,data,reset){event.preventDefault();return mutate(path,{method:'POST',body:JSON.stringify(data)},'Record created.',reset)}
  function saveRequest(id,details){return mutate(`/requests/${id}/details`,{method:'PATCH',body:JSON.stringify(details)},'Request updated.')}
  function raiseRequest(form,reset){return mutate('/requests',{method:'POST',body:JSON.stringify(form)},'Request submitted.',()=>{reset();navigate('My Requests')})}
  function recordDonation(form,reset){return mutate('/donations',{method:'POST',body:JSON.stringify({...form,anonymous:donorAnonymous})},'Donation recorded as pending.',()=>{reset();navigate('Donation History')})}
  function createCampaign(event){event.preventDefault();return mutate('/ngo/campaigns',{method:'POST',body:JSON.stringify(campaignForm)},'Campaign created.',()=>CF({title:'',description:'',location:'',startDate:'',endDate:''}))}
  function createProgram(form){return ngoAction('/ngo/programs','Program published.','POST',form)}
  async function assignVolunteer(path,key){
    const email=ngoChoices[key];if(!email){message('Select an available volunteer.');return}
    if(await ngoAction(path,'Volunteer assigned.','POST',{volunteerEmail:email}))NC(v=>({...v,[key]:''}));
  }
  function createRecurring(event){event.preventDefault();return mutate('/donor/recurring',{method:'POST',body:JSON.stringify(recurringForm)},'Recurring donation scheduled. No payment will be charged.',()=>RF({donationType:'Food',itemOrAmount:'',frequency:'WEEKLY',startDate:'',anonymous:false}))}
  function changeRecurring(id,status){return patch(`/donor/recurring/${id}/status?status=${status}`,'Recurring donation updated.')}
  function contributeToCampaign(id,event){event.preventDefault();return mutate(`/donor/campaigns/${id}/contributions`,{method:'POST',body:JSON.stringify({amount:campaignAmounts[id],anonymous:donorAnonymous})},'Campaign contribution recorded as pending.',()=>CA(v=>({...v,[id]:''})))}
  function createPickup(id,event){event.preventDefault();return mutate(`/donor/donations/${id}/pickup`,{method:'POST',body:JSON.stringify(pickupForms[id])},'Pickup scheduled.',()=>PF(v=>({...v,[id]:{address:'',preferredDate:'',preferredTime:''}})))}
  function reschedulePickup(id,form){return mutate(`/donor/pickups/${id}/reschedule`,{method:'PATCH',body:JSON.stringify(form)},'Pickup rescheduled.')}
  function withdrawDonation(id){return patch(`/donor/donations/${id}/withdraw`,'Donation withdrawn.')}
  function cancelPickup(id){return patch(`/donor/pickups/${id}/cancel`,'Pickup cancelled.')}
  async function downloadCertificate(id){
    try{
      const response=await fetch(`${API}/tasks/${id}/certificate`,{headers:{Authorization:'Bearer '+user.token}});
      if(response.status===401){logout('Your session expired. Please sign in again.');return}
      if(!response.ok){const details=await response.json().catch(()=>({}));throw Error(details.message||'Unable to download certificate.')}
      const url=URL.createObjectURL(await response.blob()),link=document.createElement('a');link.href=url;link.download=`helphub-certificate-task-${id}.pdf`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);message('Certificate downloaded.','success');
    }catch(error){message(error.message)}
  }
  return <PortalShell user={user} tab={tab} nav={nav} navigate={navigate} logout={logout} unread={unreadNgoCount} refresh={load} loading={loading} notice={notice} clearNotice={()=>message('')} loadError={loadError}>
    {tab==='Overview'&&<OverviewContent user={user} requests={req} donations={don} tasks={tasks} notifications={ngoNotifications} navigate={navigate} loading={loading}/>}
    {tab==='Raise Request'&&<RaiseRequest busy={busy} onSubmit={raiseRequest}/>}
    {['Help Requests','Community Requests','My Requests'].includes(tab)&&<RequestsPage role={role} requests={req} volunteers={volunteers} busy={busy} loading={loading} onEdit={saveRequest} onCancel={id=>patch(`/requests/${id}/cancel`,'Request cancelled.')} onStatus={(id,status)=>patch(`/requests/${id}/status?status=${status}`,'Request status updated.')} onAssign={(id,email)=>ngoAction(`/ngo/requests/${id}/assign-volunteer`,'Volunteer assigned.','POST',{volunteerEmail:email})}/>}
    {tab==='Make Donation'&&<DonationForm onSubmit={recordDonation} busy={busy} anonymous={donorAnonymous} setAnonymous={DA}/>}
    {tab==='Donations'&&<DonationsPage role={role} rows={don} busy={busy} loading={loading} onStatus={(id,status)=>patch(`/donations/${id}/status?status=${status}`,'Donation status updated.')} onClaim={id=>patch(`/donations/${id}/claim`,'Donation assigned to your organization.')}/>}
    {role==='DONOR'&&tab==='Donation History'&&<DonationHistory donations={don} busy={donorLoading} onWithdraw={withdrawDonation}/>}
    {role==='VOLUNTEER'&&['Overview','Activity History'].includes(tab)&&<VolunteerActivity tasks={tasks} email={user.email} exportEnabled={tab==='Activity History'} hoursSort={tab==='Activity History'?volunteerTaskHoursSort:'none'}/>}
    {role==='NGO'&&tab==='Programs'&&<ProgramsPage tasks={tasks} email={user.email} onCreate={createProgram} navigate={navigate} loading={loading}/>}
    {role==='ADMIN'&&tab==='Reports'&&<ReportsPage requests={req} donations={don} tasks={tasks}/>}
    {tab==='Insights'&&<InsightsPage user={user} snapshot={{requests:req,donations:don,tasks,campaigns:role==='DONOR'?activeCampaigns:campaigns,recurring:recurringDonations,pickups:role==='DONOR'?donorPickups:ngoPickups,notifications:ngoNotifications,volunteers}} loading={loading} loadError={loadError}/>}
    {tab==='Account'&&<AccountSettings user={user} call={call} onProfile={onProfile}/>}
    {role==='NGO'&&tab==='Pickups'&&<NgoPickups call={call} onCollected={load}/>}
    {role==='NGO'&&tab==='Notifications'&&<NotificationInbox notifications={ngoNotifications} busy={loading||busy} markRead={id=>patch(`/ngo/notifications/${id}/read`,'Notification marked as read.')} markAll={()=>patch('/ngo/notifications/read-all','Notifications marked as read.')}/>}

    {['Volunteer Tasks','Available Tasks','My Tasks','Activity History'].includes(tab)&&<><h2>{role==='VOLUNTEER'?(tab==='My Tasks'?'My Assigned Tasks':tab==='Activity History'?'Activity history':'Volunteer opportunities'):'Volunteer opportunities'}</h2>{role==='VOLUNTEER'&&tab==='My Tasks'&&<select aria-label='Filter my tasks by status' value={volunteerTaskStatus} onChange={e=>VTS(e.target.value)}><option value='ALL'>All Tasks</option><option value='ASSIGNED'>Assigned</option><option value='IN_PROGRESS'>In Progress</option></select>}{role==='VOLUNTEER'&&['Available Tasks','My Tasks'].includes(tab)&&<><input placeholder='Search tasks by title or location' aria-label='Search volunteer tasks' value={volunteerTaskSearch} onChange={e=>VTSR(e.target.value)}/><select aria-label='Sort volunteer tasks by name' value={volunteerTaskSort} onChange={e=>VTSS(e.target.value)}><option value='none'>Default order</option><option value='asc'>Name: A–Z</option><option value='desc'>Name: Z–A</option></select>{volunteerTaskSearch&&<button onClick={()=>VTSR('')}>Clear search</button>}{(volunteerTaskSearch||volunteerTaskStatus!=='ALL'||volunteerTaskSort!=='none')&&<button type='button' onClick={()=>{VTSR('');VTS('ALL');VTSS('none')}}>Reset filters</button>}</>}{role==='VOLUNTEER'&&tab==='Activity History'&&<><select aria-label='Sort activity history by hours' value={volunteerTaskHoursSort} onChange={e=>VTHS(e.target.value)}><option value='none'>Default order</option><option value='highest'>Highest hours first</option><option value='lowest'>Lowest hours first</option></select>{volunteerTaskHoursSort!=='none'&&<button type='button' onClick={()=>VTHS('none')}>Reset filters</button>}</>}{role==='VOLUNTEER'&&['Available Tasks','My Tasks'].includes(tab)&&<small>{matchingTasks.length} matching tasks found</small>}<div className='panel'>{role==='VOLUNTEER'&&taskLoading?<p className="task-empty">Loading your tasks…</p>:(matchingTasks.length===0&&role==='VOLUNTEER'?<p className="task-empty">{volunteerTaskSearch?'No matching volunteer tasks found.':tab==='Activity History'?'No completed tasks yet.':tab==='Available Tasks'?'No tasks are currently available.':'No tasks have been assigned to you yet.'}</p>:matchingTasks.map(x=><div className="item" key={x.id}><div className={role==='VOLUNTEER'?'volunteer-task-details':''}>{role==='VOLUNTEER'?<><b>{x.title}</b><p>{x.description||'No description provided.'}</p><p>{x.location}</p><small className="volunteer-task-meta">Status: {x.status}{x.assignedAt?' · Assigned: '+new Date(x.assignedAt).toLocaleDateString():''}{tab==='Activity History'&&x.completedAt?' · Completed: '+new Date(x.completedAt).toLocaleDateString():''}{tab==='Activity History'?' · Service hours: '+(typeof x.serviceHours==='number'?x.serviceHours.toFixed(2):'unavailable'):''}</small></>:<><b>{x.title}</b><p>{x.location} · {x.status}</p></> }</div>{role==='VOLUNTEER'&&tab==='Available Tasks'&&<button disabled={taskLoading||busy||volunteerBusy} onClick={()=>taskAction(`/tasks/${x.id}/accept`,'Task accepted.','POST')}>{volunteerBusy?'Finish current task first':'Accept task'}</button>}{role==='VOLUNTEER'&&tab==='My Tasks'&&x.status==='ASSIGNED'&&<button disabled={taskLoading||busy} onClick={()=>taskAction(`/tasks/${x.id}/status?status=IN_PROGRESS`,'Task marked in progress.')}>Start task</button>}{role==='VOLUNTEER'&&tab==='My Tasks'&&x.status==='IN_PROGRESS'&&<button disabled={taskLoading||busy} onClick={()=>taskAction(`/tasks/${x.id}/status?status=COMPLETED`,'Task completed.')}>Complete task</button>}{role==='VOLUNTEER'&&tab==='Activity History'&&x.startedAt&&x.completedAt&&<button className="certificate-button" onClick={()=>downloadCertificate(x.id)}>Download certificate</button>}{role==='ADMIN'&&!x.volunteerEmail&&!x.assignedNgoEmail&&x.status==='AVAILABLE'&&<button disabled={busy} onClick={()=>patch(`/tasks/${x.id}/status?status=IN_PROGRESS`)}>Accept task</button>}{role==='ADMIN'&&!x.volunteerEmail&&!x.assignedNgoEmail&&x.status==='IN_PROGRESS'&&<button disabled={busy} onClick={()=>patch(`/tasks/${x.id}/status?status=COMPLETED`)}>Complete</button>}</div>))}</div></>}
    {role==='NGO'&&tab==='Volunteers'&&<><h2>Volunteer management</h2>{ngoLoading?<div className="panel"><p>Loading volunteers…</p></div>:<><div className="panel"><h3>Available volunteers</h3>{volunteers.length===0?<p>No volunteers are registered yet.</p>:volunteers.map(v=><div className="item" key={v.email}><div className="ngo-record-details"><b>{v.fullName}</b><p>{v.available?'Available':'Currently assigned'}</p><small>{v.assignedTasks.length?`Your assignments: ${v.assignedTasks.join(', ')}`:'No assignments for this NGO'}</small></div><span className={v.available?'ngo-availability available':'ngo-availability busy'}>{v.available?'Available':'Busy'}</span></div>)}</div><div className="panel"><h3>Available tasks</h3>{tasks.filter(x=>x.status==='AVAILABLE').length===0?<p>No unassigned tasks are available.</p>:tasks.filter(x=>x.status==='AVAILABLE').map(x=><div className="item" key={x.id}><div className="ngo-record-details"><b>{x.title}</b><p>{x.description||'No description provided.'} · {x.location}</p></div><div className="ngo-assignment"><select aria-label={`Assign volunteer to task ${x.id}`} value={ngoChoices['task-'+x.id]||''} onChange={e=>NC({...ngoChoices,['task-'+x.id]:e.target.value})}><option value="">Select available volunteer</option>{volunteers.filter(v=>v.available).map(v=><option key={v.email} value={v.email}>{v.fullName}</option>)}</select><button disabled={busy||!ngoChoices['task-'+x.id]||!volunteers.some(v=>v.available)} onClick={()=>assignVolunteer(`/ngo/tasks/${x.id}/assign-volunteer`,'task-'+x.id)}>Assign</button></div></div>)}</div><div className="panel"><h3>Tasks assigned by this NGO</h3>{tasks.filter(x=>x.assignedNgoEmail===user.email).length===0?<p>No volunteer assignments yet.</p>:tasks.filter(x=>x.assignedNgoEmail===user.email).map(x=><div className="item" key={x.id}><b>{x.title} · {x.volunteerName||"Unassigned"}</b><span>{x.status}</span></div>)}</div></>}</>}
    {role==='NGO'&&tab==='Campaigns'&&<><h2>Community campaigns</h2><form onSubmit={createCampaign}><input placeholder="Campaign title" required maxLength="150" value={campaignForm.title} onChange={e=>CF({...campaignForm,title:e.target.value})}/><textarea placeholder="Campaign description" required maxLength="4000" value={campaignForm.description} onChange={e=>CF({...campaignForm,description:e.target.value})}/><input placeholder="Location" required maxLength={255} value={campaignForm.location} onChange={e=>CF({...campaignForm,location:e.target.value})}/><label>Start date<input type="date" required value={campaignForm.startDate} onChange={e=>CF({...campaignForm,startDate:e.target.value})}/></label><label>End date<input type="date" required min={campaignForm.startDate||undefined} value={campaignForm.endDate} onChange={e=>CF({...campaignForm,endDate:e.target.value})}/></label><button disabled={busy} className="primary">Create campaign</button></form>{ngoLoading?<div className="panel"><p>Loading campaigns…</p></div>:<div className="panel">{campaigns.length===0?<p>No campaigns created yet.</p>:campaigns.map(c=><div className="item" key={c.id}><div className="ngo-record-details"><b>{c.title}</b><p>{c.description}</p><p>{c.location}</p><small>{c.startDate} – {c.endDate} · {c.status}</small><CampaignContributions summary={campaignMetrics.find(item=>item.campaignId===c.id)}/></div>{c.status==='UPCOMING'&&c.startDate<=new Date().toLocaleDateString("sv-SE")&&<button disabled={busy} onClick={()=>ngoAction(`/ngo/campaigns/${c.id}/status?status=ACTIVE`,'Campaign activated.')}>Activate</button>}{c.status==='ACTIVE'&&<button disabled={busy} onClick={()=>ngoAction(`/ngo/campaigns/${c.id}/status?status=COMPLETED`,'Campaign completed.')}>Complete</button>}</div>)}</div>}</>}
    {role==='NGO'&&tab==='Reports'&&<><h2>NGO reports & analytics</h2>{ngoLoading||!ngoReport?<div className="panel"><p>{ngoLoading?'Loading reports…':'Report data is unavailable.'}</p></div>:<><div className="stats ngo-report-stats">{[['Total Requests',ngoReport.totalRequests],['Approved',ngoReport.approvedRequests],['Pending',ngoReport.pendingRequests],['Completed',ngoReport.completedRequests],['Rejected',ngoReport.rejectedRequests]].map(x=><article key={x[0]}><small>{x[0]}</small><b>{x[1]}</b><small>Current records</small></article>)}</div><div className="panel"><h3>Donation summary</h3><p>Total donations: <b>{ngoReport.totalDonations}</b></p><p>Monetary contributions: <b>{Number(ngoReport.monetaryDonations).toFixed(2)}</b></p>{Object.entries(ngoReport.donationsByCategory||{}).length===0?<p>No donation categories recorded.</p>:Object.entries(ngoReport.donationsByCategory).map(([category,count])=><p key={category}>{category}: {count}</p>)}</div><div className="panel"><h3>Volunteer participation</h3><p>Participating volunteers: <b>{ngoReport.volunteerParticipants}</b></p><p>Tasks assigned by this NGO: <b>{ngoReport.assignedVolunteerTasks}</b></p><p>Completed volunteer tasks: <b>{ngoReport.completedVolunteerTasks}</b></p></div></>}</>}
    {tab==='Create Task'&&<><h2>Create volunteer task</h2><form onSubmit={e=>submit(e,'/tasks',tf,()=>TF({title:'',description:'',volunteerName:'',location:''}))}><input placeholder="Task title" required maxLength={255} value={tf.title} onChange={e=>TF({...tf,title:e.target.value})}/><textarea placeholder="Task description (optional)" maxLength={2000} value={tf.description} onChange={e=>TF({...tf,description:e.target.value})}/><input placeholder="Volunteer name (optional)" maxLength={255} value={tf.volunteerName} onChange={e=>TF({...tf,volunteerName:e.target.value})}/><input placeholder="Location" maxLength={100} required value={tf.location} onChange={e=>TF({...tf,location:e.target.value})}/><button disabled={busy} className="primary">Create task</button></form></>}
    {role==='DONOR'&&['Recurring Donations','Campaigns','Pickup Scheduling'].includes(tab)&&<DonorFeatures role={role} tab={tab} donorLoading={donorLoading} recurringDonations={recurringDonations} activeCampaigns={activeCampaigns} donorPickups={donorPickups} donations={don} recurringForm={recurringForm} setRecurringForm={RF} donorAnonymous={donorAnonymous} setDonorAnonymous={DA} campaignAmounts={campaignAmounts} setCampaignAmounts={CA} pickupForms={pickupForms} setPickupForms={PF} createRecurring={createRecurring} changeRecurring={changeRecurring} contributeToCampaign={contributeToCampaign} createPickup={createPickup} cancelPickup={cancelPickup} reschedulePickup={reschedulePickup}/>}
  </PortalShell>;
}
