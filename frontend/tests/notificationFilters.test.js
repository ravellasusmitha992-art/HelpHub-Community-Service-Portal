import test from 'node:test';
import assert from 'node:assert/strict';
import {formatNotificationDate,visibleNotifications} from '../src/notificationFilters.js';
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
test('formatNotificationDate formats valid timestamps consistently with date and time',()=>{
 assert.equal(formatNotificationDate('2026-12-31T10:30:00Z','UTC'),'31 Dec 2026, 10:30 AM');
 assert.equal(formatNotificationDate('2026-12-01T15:05:00Z','UTC'),'01 Dec 2026, 3:05 PM');
 assert.equal(formatNotificationDate(new Date('2026-12-31T00:15:00Z'),'UTC'),'31 Dec 2026, 12:15 AM');
 const original='2026-12-31T10:30:00Z';
 const formatted=formatNotificationDate(original);
 assert.ok(formatted.includes('2026'));
 assert.equal(original,'2026-12-31T10:30:00Z');
});
test('formatNotificationDate falls back safely for missing, null and invalid timestamps',()=>{
 assert.equal(formatNotificationDate(undefined),'Date unavailable');
 assert.equal(formatNotificationDate(null),'Date unavailable');
 assert.equal(formatNotificationDate(''),'Date unavailable');
 assert.equal(formatNotificationDate('not-a-date'),'Date unavailable');
 assert.equal(formatNotificationDate(new Date('invalid')),'Date unavailable');
});
