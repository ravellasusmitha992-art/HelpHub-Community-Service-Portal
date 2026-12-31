import test from 'node:test';
import assert from 'node:assert/strict';
import {completedVolunteerTasks,serviceSummary,volunteerCsv} from '../src/volunteerHistory.js';
const rows=[
 {id:1,title:'Food drive',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:2.25,completedAt:'2026-12-01T00:00:00Z'},
 {id:2,title:'=1+1',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:null,completedAt:'2026-12-02T00:00:00Z'},
 {id:3,volunteerEmail:'other@example.test',status:'COMPLETED',serviceHours:100},
 {id:4,volunteerEmail:'v@example.test',status:'ASSIGNED',serviceHours:1}
];
test('activity report includes only completed tasks owned by volunteer',()=>{
 const owned=completedVolunteerTasks(rows,'v@example.test');
 assert.deepEqual(owned.map(x=>x.id),[2,1]);
 assert.deepEqual(serviceSummary(owned),{completed:2,tracked:1,hours:2.25});
});
test('missing and invalid hours remain untracked',()=>{
 assert.deepEqual(serviceSummary([{serviceHours:-1},{serviceHours:Infinity},{serviceHours:'2'},{serviceHours:0}]),{completed:4,tracked:1,hours:0});
});
test('activity report supports sorting by serviceHours without mutating input',()=>{
 const records=[
  {id:1,title:'Food drive',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:2.5,completedAt:'2026-12-01T00:00:00Z'},
  {id:2,title:'Cleanup',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:null,completedAt:'2026-12-04T00:00:00Z'},
  {id:3,title:'Clinic',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:5,completedAt:'2026-12-02T00:00:00Z'},
  {id:4,title:'Books',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:0,completedAt:'2026-12-03T00:00:00Z'},
  {id:5,title:'Shelter',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:'3',completedAt:'2026-12-05T00:00:00Z'},
  {id:6,title:'Camp',volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:-2,completedAt:'2026-12-06T00:00:00Z'},
  {id:7,title:'Other',volunteerEmail:'other@example.test',status:'COMPLETED',serviceHours:99,completedAt:'2026-12-07T00:00:00Z'}
 ];
 const originalOrder=records.map(x=>x.id);
 assert.deepEqual(completedVolunteerTasks(records,'v@example.test').map(x=>x.id),[6,5,2,4,3,1]);
 assert.deepEqual(completedVolunteerTasks(records,'v@example.test','none').map(x=>x.id),[6,5,2,4,3,1]);
 assert.deepEqual(completedVolunteerTasks(records,'v@example.test','invalid').map(x=>x.id),[6,5,2,4,3,1]);
 assert.deepEqual(completedVolunteerTasks(records,'v@example.test','highest').map(x=>x.id),[3,1,4,2,5,6]);
 assert.deepEqual(completedVolunteerTasks(records,'v@example.test','lowest').map(x=>x.id),[4,1,3,2,5,6]);
 assert.deepEqual(records.map(x=>x.id),originalOrder);
});
test('activity report breaks equal serviceHours ties consistently by task ID',()=>{
 const firstOrder=[
  {id:10,volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:2},
  {id:2,volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:2},
  {id:7,volunteerEmail:'v@example.test',status:'COMPLETED',serviceHours:4}
 ];
 const reversedOrder=[firstOrder[1],firstOrder[2],firstOrder[0]];
 assert.deepEqual(completedVolunteerTasks(firstOrder,'v@example.test','highest').map(x=>x.id),[7,2,10]);
 assert.deepEqual(completedVolunteerTasks(reversedOrder,'v@example.test','highest').map(x=>x.id),[7,2,10]);
 assert.deepEqual(completedVolunteerTasks(firstOrder,'v@example.test','lowest').map(x=>x.id),[2,10,7]);
 assert.deepEqual(completedVolunteerTasks(reversedOrder,'v@example.test','lowest').map(x=>x.id),[2,10,7]);
});
test('activity CSV escapes formula titles and includes tracked time',()=>{
 const result=volunteerCsv(completedVolunteerTasks(rows,'v@example.test'));
 assert.ok(result.includes('"\'=1+1"'));assert.ok(result.includes('"2.25"'));assert.ok(!result.includes('100'));
});
