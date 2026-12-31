import React from 'react';
import {completedVolunteerTasks,serviceSummary,volunteerCsv} from './volunteerHistory.js';

export default function VolunteerActivity({tasks,email,exportEnabled=false,hoursSort='none'}){
  const rows=completedVolunteerTasks(tasks,email,hoursSort),summary=serviceSummary(rows);
  function download(){
    const href=URL.createObjectURL(new Blob([volunteerCsv(rows)],{type:'text/csv;charset=utf-8'}));
    const link=document.createElement('a');link.href=href;link.download='helphub-volunteer-history.csv';
    document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(href),1000);
  }
  return <section className="panel">
    <h2>My volunteer activity</h2>
    <div className="campaign-contributions">
      <div><small>Completed tasks</small><h3>{summary.completed}</h3></div>
      <div><small>Recorded hours</small><h3>{summary.hours.toFixed(2)}</h3></div>
      <div><small>Tasks with tracking</small><h3>{summary.tracked}</h3></div>
    </div>
    {exportEnabled&&<button disabled={!rows.length} onClick={download}>Download activity CSV</button>}
  </section>;
}
