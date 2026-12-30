import React,{useState,useEffect} from 'react';

export default function NgoPickups({call,onCollected}) {
  const [rows,setRows]=useState([]),[busy,setBusy]=useState(true),[message,setMessage]=useState('');
  async function refresh(){
    setBusy(true);
    try{setRows(await call('/ngo/pickups'));setMessage('')}catch(error){setMessage(error.message)}finally{setBusy(false)}
  }
  useEffect(()=>{refresh()},[]);
  async function collect(row){
    setBusy(true);
    try{
      await call(`/ngo/pickups/${row.donationId}/${row.id}/collect`,{method:'PATCH'});
      await refresh();await onCollected();
    }catch(error){setMessage(error.message);setBusy(false)}
  }
  return <><div className="notification-toolbar"><h2>My assigned donation pickups</h2><button disabled={busy} onClick={refresh}>Refresh</button></div>
    {message&&<p role="alert">{message}</p>}
    <div className="panel">{busy?<p>Loading pickups…</p>:rows.length===0?<p>No pickups for approved donations.</p>:rows.map(row=><article key={row.id} className="item">
      <div><b>Donation #{row.donationId}</b><p>{row.address}</p><small>{row.preferredDate} · {row.preferredTime} · {row.status}</small></div>
      {row.status==='SCHEDULED'&&<button disabled={busy} onClick={()=>collect(row)}>Mark collected</button>}
    </article>)}</div></>;
}
