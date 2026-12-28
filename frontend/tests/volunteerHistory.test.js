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
test('activity CSV escapes formula titles and includes tracked time',()=>{
 const result=volunteerCsv(completedVolunteerTasks(rows,'v@example.test'));
 assert.ok(result.includes('"\'=1+1"'));assert.ok(result.includes('"2.25"'));assert.ok(!result.includes('100'));
});
