import {csvField} from "./donationHistory.js";

export function completedVolunteerTasks(tasks,email){
  return tasks.filter(task=>task.status==='COMPLETED'&&task.volunteerEmail===email)
    .sort((a,b)=>(Date.parse(b.completedAt)||0)-(Date.parse(a.completedAt)||0)||(Number(b.id)||0)-(Number(a.id)||0));
}
export function validHours(task){
  return typeof task.serviceHours==='number'&&Number.isFinite(task.serviceHours)&&task.serviceHours>=0?task.serviceHours:null;
}
export function serviceSummary(rows){
  const tracked=rows.map(validHours).filter(hours=>hours!==null);
  return {completed:rows.length,tracked:tracked.length,hours:tracked.reduce((sum,hours)=>sum+hours,0)};
}

export function volunteerCsv(rows){
  const columns=['Task','Title','Location','Assigned','Started','Completed','Service hours'];
  const values=rows.map(row=>[row.id,row.title,row.location,row.assignedAt,row.startedAt,row.completedAt,validHours(row)===null?'':validHours(row).toFixed(2)]);
  return [columns,...values].map(row=>row.map(csvField).join(',')).join('\r\n')+'\r\n';
}
