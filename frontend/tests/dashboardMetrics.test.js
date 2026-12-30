import test from 'node:test';
import assert from 'node:assert/strict';
import {dashboardMetrics} from '../src/dashboardMetrics.js';
const data={requests:[{status:'PENDING'},{status:'COMPLETED'}],donations:[{status:'CANCELLED'},{status:'RECEIVED'}],tasks:[{status:'AVAILABLE'},{status:'ASSIGNED'},{status:'COMPLETED'}],notifications:[{read:true},{read:false}]};
const values=role=>dashboardMetrics(role,data).map(x=>x.value);
test('role summaries count only relevant records',()=>{
 assert.deepEqual(values('USER'),[2,1,0,1]);
 assert.deepEqual(values('DONOR'),[2,0,1,1]);
 assert.deepEqual(values('VOLUNTEER'),[1,1,1]);
 assert.deepEqual(values('NGO'),[1,0,1,1]);
 assert.deepEqual(values('ADMIN'),[2,1,2,3,1]);
});
test('empty and unknown role dashboards are safe',()=>{
 assert.deepEqual(dashboardMetrics('USER').map(x=>x.value),[0,0,0,0]);
 assert.deepEqual(dashboardMetrics('UNKNOWN'),[]);
});
