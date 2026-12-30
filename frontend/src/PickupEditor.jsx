import React,{useState} from 'react';

export function localDate(date=new Date()) {
  return [date.getFullYear(),String(date.getMonth()+1).padStart(2,'0'),String(date.getDate()).padStart(2,'0')].join('-');
}

export default function PickupEditor({pickup,onSave,busy}) {
  const [editing,setEditing]=useState(false);
  const [form,setForm]=useState({address:pickup.address,preferredDate:pickup.preferredDate,preferredTime:pickup.preferredTime});
  if(!editing)return <button type="button" disabled={busy} onClick={()=>{setForm({address:pickup.address,preferredDate:pickup.preferredDate,preferredTime:pickup.preferredTime});setEditing(true)}}>Reschedule</button>;
  const change=event=>setForm(value=>({...value,[event.target.name]:event.target.value}));
  return <form onSubmit={async event=>{event.preventDefault();if(await onSave(pickup.id,form))setEditing(false)}}>
    <label>Pickup address<input name="address" maxLength={500} required value={form.address} onChange={change}/></label>
    <label>Preferred date<input name="preferredDate" type="date" min={localDate()} required value={form.preferredDate} onChange={change}/></label>
    <label>Preferred time<input name="preferredTime" type="time" required value={form.preferredTime} onChange={change}/></label>
    <button disabled={busy}>Update pickup</button><button type="button" onClick={()=>setEditing(false)}>Cancel</button>
  </form>;
}
