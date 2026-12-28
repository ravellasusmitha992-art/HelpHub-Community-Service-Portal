import React from 'react';
import {dashboardMetrics} from './dashboardMetrics.js';

export default function DashboardOverview({role,requests,donations,tasks,notifications,navigate}){
  const metrics=dashboardMetrics(role,{requests,donations,tasks,notifications});
  return <div className="stats overview-stats">
    {metrics.map(item=><button className="overview-stat" key={item.label} onClick={()=>navigate(item.tab)}>
      <small>{item.label}</small><b>{item.value}</b><span>View {item.tab.toLowerCase()}</span>
    </button>)}
  </div>;
}
