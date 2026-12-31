import React,{useState} from 'react';
import {REQUEST_DESCRIPTION_MAX_LENGTH, formatDescriptionCount} from './requestDescription.js';
export default function RequestEditor({request,onSave}){
  const [editing,setEditing]=useState(false),[busy,setBusy]=useState(false),[form,setForm]=useState({});
  if(!editing)return <button type="button" onClick={()=>{setForm({category:request.category,description:request.description??'',location:request.location,priority:request.priority||'MEDIUM'});setEditing(true)}}>Edit request</button>;
  const change=e=>setForm(value=>({...value,[e.target.name]:e.target.value}));
  const categories=[...new Set(['Food','Clothes','Medical','Education','Emergency','Other',form.category])];
  return <form className="request-editor" onSubmit={async e=>{e.preventDefault();setBusy(true);try{if(await onSave(request.id,form))setEditing(false)}finally{setBusy(false)}}}>
    <label>Category<select name="category" value={form.category} onChange={change}>{categories.map(category=><option key={category}>{category}</option>)}</select></label>
    <label>Description<textarea name="description" required maxLength={REQUEST_DESCRIPTION_MAX_LENGTH} value={form.description} onChange={change}/><small>{formatDescriptionCount(form.description)}</small></label>
    <label>Location<input name="location" required maxLength={255} value={form.location} onChange={change}/></label>
    <label>Priority<select name="priority" value={form.priority} onChange={change}>{['LOW','MEDIUM','HIGH'].map(priority=><option key={priority}>{priority}</option>)}</select></label>
    <div><button disabled={busy} className="primary">Update request</button><button type="button" onClick={()=>setEditing(false)}>Cancel</button></div>
  </form>;
}
