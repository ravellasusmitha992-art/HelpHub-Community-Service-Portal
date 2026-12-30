const count=(rows,...statuses)=>rows.filter(row=>statuses.includes(row.status)).length;
const card=(label,value,tab)=>({label,value,tab});

export function dashboardMetrics(role,{requests=[],donations=[],tasks=[],notifications=[]}={}){
  switch(role){
    case 'USER':
      return [card('My requests',requests.length,'My Requests'),card('Pending',count(requests,'PENDING'),'My Requests'),card('Approved',count(requests,'APPROVED'),'My Requests'),card('Completed',count(requests,'COMPLETED'),'My Requests')];
    case 'DONOR':
      return [card('My donations',donations.length,'Donation History'),card('Pending',count(donations,'PENDING'),'Donation History'),card('Received',count(donations,'RECEIVED','COMPLETED'),'Donation History'),card('Withdrawn',count(donations,'CANCELLED'),'Donation History')];
    case 'VOLUNTEER':
      return [card('Available tasks',count(tasks,'AVAILABLE'),'Available Tasks'),card('Active assignments',count(tasks,'ASSIGNED','IN_PROGRESS'),'My Tasks'),card('Completed tasks',count(tasks,'COMPLETED'),'Activity History')];
    case 'NGO':
      return [card('Pending requests',count(requests,'PENDING'),'Community Requests'),card('Pending donations',count(donations,'PENDING'),'Donations'),card('Assigned work',count(tasks,'ASSIGNED','IN_PROGRESS'),'Volunteers'),card('Unread notifications',notifications.filter(row=>!row.read).length,'Notifications')];
    case 'ADMIN':
      return [card('Help requests',requests.length,'Help Requests'),card('Pending requests',count(requests,'PENDING'),'Help Requests'),card('Donations',donations.length,'Donations'),card('Volunteer tasks',tasks.length,'Volunteer Tasks'),card('Completed requests',count(requests,'COMPLETED'),'Help Requests')];
    default:return [];
  }
}
