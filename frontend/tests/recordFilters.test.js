import test from 'node:test';
import assert from 'node:assert/strict';
import {defaultRequestFilters, filterRequests, filterVolunteerTasks} from '../src/recordFilters.js';

const requests = [
  {id:1, status:'PENDING', category:'Food', location:' Guntur ', description:'Meal support', createdAt:'2026-12-10T10:15:00Z'},
  {id:2, status:'COMPLETED', category:'Medical', location:'Nambur', priority:'HIGH', createdAt:'2026-12-12T10:15:00Z'},
  {id:3, status:'PENDING', category:'Food', location:'Guntur'}
];
test('request filters normalize search, match default priority and date inclusively', () => {
  assert.deepEqual(filterRequests(requests,{query:' MEAL ', location:' guntur ', priority:'MEDIUM',start:'2026-12-10',end:'2026-12-10'}).map(x=>x.id),[1]);
});
test('invalid date ranges and unrecorded dates do not match', () => {
  assert.deepEqual(filterRequests(requests,{start:'2026-12-12',end:'2026-12-10'}),[]);
  assert.deepEqual(filterRequests(requests,{end:'2026-12-12'}).map(x=>x.id),[2,1]);
});
test('request date sorting defaults to newest first and supports oldest first', () => {
  const dated = [
    {id:1, status:'PENDING', category:'Food', location:'Guntur', description:'First', createdAt:'2026-12-10T10:15:00Z'},
    {id:2, status:'PENDING', category:'Food', location:'Guntur', description:'Newest', createdAt:'2026-12-14T08:00:00Z'},
    {id:3, status:'PENDING', category:'Food', location:'Guntur', description:'Middle', createdAt:'2026-12-12T12:30:00Z'}
  ];
  assert.deepEqual(filterRequests(dated).map(x=>x.id),[2,3,1]);
  assert.deepEqual(filterRequests(dated,{sort:'newest'}).map(x=>x.id),[2,3,1]);
  assert.deepEqual(filterRequests(dated,{sort:'oldest'}).map(x=>x.id),[1,3,2]);
  assert.deepEqual(filterRequests(dated,{sort:'unknown'}).map(x=>x.id),[2,3,1]);
});
test('request date sorting preserves existing filters and does not mutate input', () => {
  const rows = [
    {id:1, status:'PENDING', category:'Food', priority:'HIGH', location:'Guntur', description:'Meal pack', createdAt:'2026-12-09T09:00:00Z'},
    {id:2, status:'COMPLETED', category:'Food', priority:'HIGH', location:'Guntur', description:'Meal pack', createdAt:'2026-12-15T09:00:00Z'},
    {id:3, status:'PENDING', category:'Food', priority:'HIGH', location:'Guntur', description:'Meal pack', createdAt:'2026-12-11T09:00:00Z'},
    {id:4, status:'PENDING', category:'Medical', priority:'HIGH', location:'Guntur', description:'Meal pack', createdAt:'2026-12-12T09:00:00Z'},
    {id:5, status:'PENDING', category:'Food', priority:'LOW', location:'Guntur', description:'Meal pack', createdAt:'2026-12-12T09:00:00Z'},
    {id:6, status:'PENDING', category:'Food', priority:'HIGH', location:'Nambur', description:'Meal pack', createdAt:'2026-12-12T09:00:00Z'},
    {id:7, status:'PENDING', category:'Food', priority:'HIGH', location:'Guntur', description:'Meal pack', createdAt:'2026-12-13T09:00:00Z'}
  ];
  const inputOrder = rows.map(x=>x.id);
  const filters = {query:'meal', status:'PENDING', category:'Food', priority:'HIGH', location:'guntur', start:'2026-12-09', end:'2026-12-13'};
  assert.deepEqual(filterRequests(rows,{...filters, sort:'newest'}).map(x=>x.id),[7,3,1]);
  assert.deepEqual(filterRequests(rows,{...filters, sort:'oldest'}).map(x=>x.id),[1,3,7]);
  assert.deepEqual(rows.map(x=>x.id),inputOrder);
});
test('request date sorting handles equal dates consistently regardless of input order', () => {
  const firstOrder = [
    {id:1, createdAt:'2026-12-10T10:00:00Z'},
    {id:2, createdAt:'2026-12-10T10:00:00Z'},
    {id:3, createdAt:'2026-12-12T10:00:00Z'}
  ];
  const reversedOrder = [firstOrder[1], firstOrder[2], firstOrder[0]];
  assert.deepEqual(filterRequests(firstOrder,{sort:'newest'}).map(x=>x.id),[3,2,1]);
  assert.deepEqual(filterRequests(reversedOrder,{sort:'newest'}).map(x=>x.id),[3,2,1]);
  assert.deepEqual(filterRequests(firstOrder,{sort:'oldest'}).map(x=>x.id),[1,2,3]);
  assert.deepEqual(filterRequests(reversedOrder,{sort:'oldest'}).map(x=>x.id),[1,2,3]);
});
test('request date sorting handles missing and invalid dates safely at the end', () => {
  const rows = [
    {id:1, createdAt:undefined},
    {id:2, createdAt:'not-a-date'},
    {id:3, createdAt:'2026-12-10T10:00:00Z'},
    {id:4, createdAt:null},
    {id:5, createdAt:''},
    {id:6, createdAt:'2026-12-12T10:00:00Z'}
  ];
  assert.deepEqual(filterRequests(rows,{sort:'newest'}).map(x=>x.id),[6,3,5,4,2,1]);
  assert.deepEqual(filterRequests(rows,{sort:'oldest'}).map(x=>x.id),[3,6,1,2,4,5]);
});
test('defaultRequestFilters resets all filters and restores newest-first sort', () => {
  assert.deepEqual(defaultRequestFilters,{
    query:'',
    category:'ALL',
    priority:'ALL',
    status:'ALL',
    location:'',
    start:'',
    end:'',
    sort:'newest',
    prioritySort:'none'
  });
  const rows = [
    {id:1, status:'PENDING', category:'Food', location:'Guntur', createdAt:'2026-12-10T10:00:00Z'},
    {id:2, status:'COMPLETED', category:'Medical', location:'Nambur', createdAt:'2026-12-12T10:00:00Z'}
  ];
  const active = {query:'meal', category:'Food', priority:'HIGH', status:'PENDING', location:'Guntur', start:'2026-12-10', end:'2026-12-11', sort:'oldest', prioritySort:'highest'};
  assert.deepEqual(filterRequests(rows,active).map(x=>x.id),[]);
  const reset = {...defaultRequestFilters};
  assert.equal(reset.sort,'newest');
  assert.equal(reset.prioritySort,'none');
  assert.deepEqual(filterRequests(rows,reset).map(x=>x.id),[2,1]);
});
test('request priority sorting supports highest and lowest first without mutating input', () => {
  const rows = [
    {id:1, priority:'LOW', createdAt:'2026-12-12T10:00:00Z'},
    {id:2, priority:'HIGH', createdAt:'2026-12-10T10:00:00Z'},
    {id:3, priority:'MEDIUM', createdAt:'2026-12-11T10:00:00Z'}
  ];
  const inputOrder = rows.map(x=>x.id);
  assert.deepEqual(filterRequests(rows,{prioritySort:'highest'}).map(x=>x.id),[2,3,1]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'lowest'}).map(x=>x.id),[1,3,2]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'invalid'}).map(x=>x.id),[1,3,2]);
  assert.deepEqual(rows.map(x=>x.id),inputOrder);
});
test('request priority sorting keeps missing and unrecognized priorities at the end', () => {
  const rows = [
    {id:1, priority:undefined, createdAt:'2026-12-14T10:00:00Z'},
    {id:2, priority:'MEDIUM', createdAt:'2026-12-10T10:00:00Z'},
    {id:3, priority:'UNKNOWN', createdAt:'2026-12-13T10:00:00Z'},
    {id:4, priority:'LOW', createdAt:'2026-12-12T10:00:00Z'},
    {id:5, priority:null, createdAt:'2026-12-15T10:00:00Z'},
    {id:6, priority:'HIGH', createdAt:'2026-12-09T10:00:00Z'},
    {id:7, priority:'', createdAt:'2026-12-11T10:00:00Z'}
  ];
  assert.deepEqual(filterRequests(rows,{prioritySort:'highest'}).map(x=>x.id),[6,2,4,5,1,3,7]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'lowest'}).map(x=>x.id),[4,2,6,5,1,3,7]);
});
test('request priority sorting breaks equal priority ties using request date sorting', () => {
  const rows = [
    {id:1, priority:'HIGH', createdAt:'2026-12-10T10:00:00Z'},
    {id:2, priority:'HIGH', createdAt:'2026-12-12T10:00:00Z'},
    {id:3, priority:'MEDIUM', createdAt:'2026-12-11T10:00:00Z'},
    {id:4, priority:'MEDIUM', createdAt:'2026-12-13T10:00:00Z'},
    {id:5, priority:'LOW', createdAt:'2026-12-09T10:00:00Z'},
    {id:6, priority:'LOW', createdAt:'2026-12-14T10:00:00Z'}
  ];
  assert.deepEqual(filterRequests(rows,{prioritySort:'highest', sort:'newest'}).map(x=>x.id),[2,1,4,3,6,5]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'highest', sort:'oldest'}).map(x=>x.id),[1,2,3,4,5,6]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'lowest', sort:'newest'}).map(x=>x.id),[6,5,4,3,2,1]);
  assert.deepEqual(filterRequests(rows,{prioritySort:'lowest', sort:'oldest'}).map(x=>x.id),[5,6,3,4,1,2]);
});
test('request priority sorting preserves existing filters', () => {
  const rows = [
    {id:1, status:'PENDING', category:'Food', location:'Guntur', description:'Meal pack', priority:'LOW', createdAt:'2026-12-11T10:00:00Z'},
    {id:2, status:'COMPLETED', category:'Food', location:'Guntur', description:'Meal pack', priority:'HIGH', createdAt:'2026-12-12T10:00:00Z'},
    {id:3, status:'PENDING', category:'Food', location:'Guntur', description:'Meal pack', priority:'HIGH', createdAt:'2026-12-10T10:00:00Z'},
    {id:4, status:'PENDING', category:'Medical', location:'Guntur', description:'Meal pack', priority:'MEDIUM', createdAt:'2026-12-12T10:00:00Z'},
    {id:5, status:'PENDING', category:'Food', location:'Guntur', description:'Meal pack', priority:'MEDIUM', createdAt:'2026-12-13T10:00:00Z'}
  ];
  const filters = {query:'meal', status:'PENDING', category:'Food', location:'guntur', start:'2026-12-10', end:'2026-12-13'};
  assert.deepEqual(filterRequests(rows,{...filters, prioritySort:'highest'}).map(x=>x.id),[3,5,1]);
  assert.deepEqual(filterRequests(rows,{...filters, prioritySort:'lowest'}).map(x=>x.id),[1,5,3]);
});
const tasks = [
  {id:1,status:'AVAILABLE',title:'Food drive',location:'Guntur'},
  {id:2,status:'ASSIGNED',title:'Food drive',location:'Nambur'},
  {id:3,status:'IN_PROGRESS',title:'Cleanup',location:'Guntur'},
  {id:4,status:'COMPLETED',title:'Cleanup',location:'Nambur'}
];
test('task tabs and status filters only expose relevant rows', () => {
  assert.deepEqual(filterVolunteerTasks(tasks,'Available Tasks','ASSIGNED',' FOOD ').map(x=>x.id),[1]);
  assert.deepEqual(filterVolunteerTasks(tasks,'My Tasks','ASSIGNED','').map(x=>x.id),[2]);
  assert.deepEqual(filterVolunteerTasks(tasks,'Activity History','ASSIGNED','food').map(x=>x.id),[4]);
});
test('volunteer task name sorting preserves default order and supports A-Z and Z-A without mutating input', () => {
  const rows = [
    {id:1,status:'AVAILABLE',title:'Medical camp',location:'Guntur'},
    {id:2,status:'AVAILABLE',title:'Book drive',location:'Nambur'},
    {id:3,status:'AVAILABLE',title:'Food distribution',location:'Guntur'},
    {id:4,status:'AVAILABLE',title:'Cleanup',location:'Nambur'}
  ];
  const originalOrder = rows.map(x=>x.id);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','').map(x=>x.id),[1,2,3,4]);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','none').map(x=>x.id),[1,2,3,4]);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','invalid').map(x=>x.id),[1,2,3,4]);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','asc').map(x=>x.id),[2,4,3,1]);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','desc').map(x=>x.id),[1,3,4,2]);
  assert.deepEqual(rows.map(x=>x.id),originalOrder);
});
test('volunteer task name sorting places missing and empty names at the end', () => {
  const rows = [
    {id:1,status:'AVAILABLE',title:'',location:'Guntur'},
    {id:2,status:'AVAILABLE',title:'Food drive',location:'Guntur'},
    {id:3,status:'AVAILABLE',title:undefined,location:'Guntur'},
    {id:4,status:'AVAILABLE',title:'Book drive',location:'Nambur'},
    {id:5,status:'AVAILABLE',title:null,location:'Guntur'},
    {id:6,status:'AVAILABLE',title:'   ',location:'Guntur'}
  ];
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','asc').map(x=>x.id),[4,2,1,3,5,6]);
  assert.deepEqual(filterVolunteerTasks(rows,'Available Tasks','ALL','','desc').map(x=>x.id),[2,4,1,3,5,6]);
});
test('volunteer task name sorting breaks equal name ties consistently by task ID', () => {
  const firstOrder = [
    {id:10,status:'AVAILABLE',title:'Food drive',location:'Guntur'},
    {id:2,status:'AVAILABLE',title:'food drive',location:'Nambur'},
    {id:5,status:'AVAILABLE',title:'Cleanup',location:'Guntur'}
  ];
  const reversedOrder = [firstOrder[1],firstOrder[2],firstOrder[0]];
  assert.deepEqual(filterVolunteerTasks(firstOrder,'Available Tasks','ALL','','asc').map(x=>x.id),[5,2,10]);
  assert.deepEqual(filterVolunteerTasks(reversedOrder,'Available Tasks','ALL','','asc').map(x=>x.id),[5,2,10]);
  assert.deepEqual(filterVolunteerTasks(firstOrder,'Available Tasks','ALL','','desc').map(x=>x.id),[2,10,5]);
  assert.deepEqual(filterVolunteerTasks(reversedOrder,'Available Tasks','ALL','','desc').map(x=>x.id),[2,10,5]);
});
test('volunteer task name sorting applies after existing tab, status and search filters', () => {
  const rows = [
    {id:1,status:'ASSIGNED',title:'Shelter meal',location:'Guntur'},
    {id:2,status:'IN_PROGRESS',title:'Ambulance meal',location:'Guntur'},
    {id:3,status:'ASSIGNED',title:'Community meal',location:'Guntur'},
    {id:4,status:'AVAILABLE',title:'Aid meal',location:'Guntur'},
    {id:5,status:'ASSIGNED',title:'Cleanup',location:'Nambur'}
  ];
  assert.deepEqual(filterVolunteerTasks(rows,'My Tasks','ASSIGNED','meal','asc').map(x=>x.id),[3,1]);
  assert.deepEqual(filterVolunteerTasks(rows,'My Tasks','ASSIGNED','meal','desc').map(x=>x.id),[1,3]);
  assert.deepEqual(filterVolunteerTasks(rows,'My Tasks','ALL','meal','asc').map(x=>x.id),[2,3,1]);
});
test('volunteer activity history sorts by serviceHours after filtering without mutating input', () => {
  const rows = [
    {id:1,status:'COMPLETED',title:'Food drive',serviceHours:1.5},
    {id:2,status:'COMPLETED',title:'Cleanup',serviceHours:null},
    {id:3,status:'ASSIGNED',title:'Pending',serviceHours:10},
    {id:4,status:'COMPLETED',title:'Medical camp',serviceHours:4},
    {id:5,status:'COMPLETED',title:'Book drive',serviceHours:'bad'},
    {id:6,status:'COMPLETED',title:'Relief',serviceHours:0},
    {id:7,status:'COMPLETED',title:'Shelter',serviceHours:1.5}
  ];
  const originalOrder = rows.map(x=>x.id);
  assert.deepEqual(filterVolunteerTasks(rows,'Activity History','ALL','','none','none').map(x=>x.id),[1,2,4,5,6,7]);
  assert.deepEqual(filterVolunteerTasks(rows,'Activity History','ALL','','none','highest').map(x=>x.id),[4,1,7,6,2,5]);
  assert.deepEqual(filterVolunteerTasks(rows,'Activity History','ALL','','none','lowest').map(x=>x.id),[6,1,7,4,2,5]);
  assert.deepEqual(rows.map(x=>x.id),originalOrder);
});
