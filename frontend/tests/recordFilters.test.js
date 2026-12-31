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
    sort:'newest'
  });
  const rows = [
    {id:1, status:'PENDING', category:'Food', location:'Guntur', createdAt:'2026-12-10T10:00:00Z'},
    {id:2, status:'COMPLETED', category:'Medical', location:'Nambur', createdAt:'2026-12-12T10:00:00Z'}
  ];
  const active = {query:'meal', category:'Food', priority:'HIGH', status:'PENDING', location:'Guntur', start:'2026-12-10', end:'2026-12-11', sort:'oldest'};
  assert.deepEqual(filterRequests(rows,active).map(x=>x.id),[]);
  const reset = {...defaultRequestFilters};
  assert.equal(reset.sort,'newest');
  assert.deepEqual(filterRequests(rows,reset).map(x=>x.id),[2,1]);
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
