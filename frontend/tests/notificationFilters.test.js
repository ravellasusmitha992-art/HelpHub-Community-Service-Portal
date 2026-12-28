import test from 'node:test';
import assert from 'node:assert/strict';
import {visibleNotifications} from '../src/notificationFilters.js';
const rows=[
 {id:1,title:'Task update',message:'Food drive',read:false,createdAt:'2026-12-01T00:00Z'},
 {id:2,title:'Donation',message:'Food contribution',read:true,createdAt:'2026-12-02T00:00Z'},
 {id:3,title:'Campaign',message:'Closing soon',read:false,createdAt:'2026-12-03T00:00Z'}
];
test('inbox newest first without mutating input',()=>{
 assert.deepEqual(visibleNotifications(rows).map(x=>x.id),[3,2,1]);assert.deepEqual(rows.map(x=>x.id),[1,2,3]);
});
test('inbox combines read state and normalized search',()=>{
 assert.deepEqual(visibleNotifications(rows,{status:'UNREAD',query:' FOOD '}).map(x=>x.id),[1]);
 assert.deepEqual(visibleNotifications(rows,{status:'READ',query:'food'}).map(x=>x.id),[2]);
 assert.deepEqual(visibleNotifications(rows,{status:'READ',query:'missing'}),[]);
});
