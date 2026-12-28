import test from 'node:test';
import assert from 'node:assert/strict';
import {filterRequests, filterVolunteerTasks} from '../src/recordFilters.js';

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
  assert.deepEqual(filterRequests(requests,{end:'2026-12-12'}).map(x=>x.id),[1,2]);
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
