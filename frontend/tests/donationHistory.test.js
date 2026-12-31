import test from 'node:test';
import assert from 'node:assert/strict';
import {DONATION_STATUSES,donationHistory,donationStatusSummary,donationCsv} from '../src/donationHistory.js';

const rows=[
  {id:1,donationType:'Food',itemOrAmount:'Rice',createdAt:'2026-12-01T00:00:00Z'},
  {id:2,donationType:'Money',itemOrAmount:'500',status:'COMPLETED',createdAt:'2026-12-02T00:00:00Z'},
  {id:3,donationType:'Food',itemOrAmount:'=HYPERLINK("x")',createdAt:'2026-12-02T00:00:00Z'}
];
test('history orders recent donations without mutating input',()=>{
  assert.deepEqual(donationHistory(rows).map(x=>x.id),[3,2,1]);
  assert.deepEqual(rows.map(x=>x.id),[1,2,3]);
});
test('history handles default status and normalized queries',()=>{
  assert.deepEqual(donationHistory(rows,{status:'PENDING',type:'Food',query:' RICE '}).map(x=>x.id),[1]);
});
test('donation type sorting orders A-Z and Z-A without mutating input',()=>{
  const records=[
    {id:1,donationType:'Money',itemOrAmount:'500',createdAt:'2026-12-01T00:00:00Z'},
    {id:2,donationType:'Books',itemOrAmount:'Notebooks',createdAt:'2026-12-02T00:00:00Z'},
    {id:3,donationType:'Medical supplies',itemOrAmount:'First aid',createdAt:'2026-12-03T00:00:00Z'},
    {id:4,donationType:'Clothes',itemOrAmount:'Jackets',createdAt:'2026-12-04T00:00:00Z'},
    {id:5,donationType:'Food',itemOrAmount:'Rice',createdAt:'2026-12-05T00:00:00Z'}
  ];
  const originalOrder=records.map(x=>x.id);
  assert.deepEqual(donationHistory(records,{typeSort:'asc'}).map(x=>x.id),[2,4,5,3,1]);
  assert.deepEqual(donationHistory(records,{typeSort:'desc'}).map(x=>x.id),[1,3,5,4,2]);
  assert.deepEqual(donationHistory(records,{typeSort:'invalid'}).map(x=>x.id),[5,4,3,2,1]);
  assert.deepEqual(records.map(x=>x.id),originalOrder);
});
test('donation type sorting places missing and empty types at the end',()=>{
  const records=[
    {id:1,donationType:'',createdAt:'2026-12-05T00:00:00Z'},
    {id:2,donationType:'Money',createdAt:'2026-12-01T00:00:00Z'},
    {id:3,donationType:undefined,createdAt:'2026-12-06T00:00:00Z'},
    {id:4,donationType:'Books',createdAt:'2026-12-02T00:00:00Z'},
    {id:5,donationType:null,createdAt:'2026-12-04T00:00:00Z'},
    {id:6,donationType:'   ',createdAt:'2026-12-03T00:00:00Z'}
  ];
  assert.deepEqual(donationHistory(records,{typeSort:'asc'}).map(x=>x.id),[4,2,3,1,5,6]);
  assert.deepEqual(donationHistory(records,{typeSort:'desc'}).map(x=>x.id),[2,4,3,1,5,6]);
});
test('donation type sorting breaks equal type ties by newest date then id',()=>{
  const records=[
    {id:1,donationType:'Food',createdAt:'2026-12-01T00:00:00Z'},
    {id:2,donationType:'food',createdAt:'2026-12-03T00:00:00Z'},
    {id:3,donationType:'Food',createdAt:'2026-12-03T00:00:00Z'},
    {id:4,donationType:'Clothes',createdAt:'2026-12-02T00:00:00Z'}
  ];
  assert.deepEqual(donationHistory(records,{typeSort:'asc'}).map(x=>x.id),[4,3,2,1]);
  assert.deepEqual(donationHistory(records,{typeSort:'desc'}).map(x=>x.id),[3,2,1,4]);
});
test('donation type sorting preserves existing filters',()=>{
  const records=[
    {id:1,donationType:'Money',itemOrAmount:'500',status:'PENDING',createdAt:'2026-12-01T00:00:00Z'},
    {id:2,donationType:'Books',itemOrAmount:'500 books',status:'COMPLETED',createdAt:'2026-12-02T00:00:00Z'},
    {id:3,donationType:'Clothes',itemOrAmount:'500 shirts',status:'PENDING',createdAt:'2026-12-03T00:00:00Z'},
    {id:4,donationType:'Food',itemOrAmount:'Rice',status:'PENDING',createdAt:'2026-12-04T00:00:00Z'}
  ];
  assert.deepEqual(donationHistory(records,{status:'PENDING',query:'500',typeSort:'asc'}).map(x=>x.id),[3,1]);
  assert.deepEqual(donationHistory(records,{status:'PENDING',query:'500',typeSort:'desc'}).map(x=>x.id),[1,3]);
  assert.deepEqual(donationHistory(records,{type:'Money',typeSort:'asc'}).map(x=>x.id),[1]);
});
test('donation status summary totals all existing statuses and handles empty lists',()=>{
  assert.deepEqual(DONATION_STATUSES,['PENDING','APPROVED','RECEIVED','COMPLETED','CANCELLED']);
  assert.deepEqual(donationStatusSummary([]),{
    total:0,
    counts:{PENDING:0,APPROVED:0,RECEIVED:0,COMPLETED:0,CANCELLED:0},
    other:0
  });
  const records=[
    {id:1,status:'PENDING'},
    {id:2,status:'APPROVED'},
    {id:3,status:'RECEIVED'},
    {id:4,status:'COMPLETED'},
    {id:5,status:'CANCELLED'},
    {id:6,status:'approved'}
  ];
  assert.deepEqual(donationStatusSummary(records),{
    total:6,
    counts:{PENDING:1,APPROVED:2,RECEIVED:1,COMPLETED:1,CANCELLED:1},
    other:0
  });
});
test('donation status summary defaults missing statuses to PENDING and counts unknown statuses safely',()=>{
  const records=[
    {id:1,status:undefined},
    {id:2,status:null},
    {id:3,status:''},
    {id:4,status:'   '},
    {id:5,status:'UNKNOWN'},
    {id:6,status:'COMPLETED'}
  ];
  assert.deepEqual(donationStatusSummary(records),{
    total:6,
    counts:{PENDING:4,APPROVED:0,RECEIVED:0,COMPLETED:1,CANCELLED:0},
    other:1
  });
  assert.deepEqual(donationStatusSummary(null),{
    total:0,
    counts:{PENDING:0,APPROVED:0,RECEIVED:0,COMPLETED:0,CANCELLED:0},
    other:0
  });
});
test('donation status summary updates when displayed donation records change',()=>{
  const records=[
    {id:1,donationType:'Food',itemOrAmount:'Rice',status:'PENDING',createdAt:'2026-12-01T00:00:00Z'},
    {id:2,donationType:'Food',itemOrAmount:'Bread',status:'APPROVED',createdAt:'2026-12-02T00:00:00Z'},
    {id:3,donationType:'Money',itemOrAmount:'500',status:'COMPLETED',createdAt:'2026-12-03T00:00:00Z'}
  ];
  const filtered=donationHistory(records,{type:'Food'});
  assert.deepEqual(donationStatusSummary(filtered),{
    total:2,
    counts:{PENDING:1,APPROVED:1,RECEIVED:0,COMPLETED:0,CANCELLED:0},
    other:0
  });
  const pendingOnly=donationHistory(records,{status:'PENDING'});
  assert.deepEqual(donationStatusSummary(pendingOnly),{
    total:1,
    counts:{PENDING:1,APPROVED:0,RECEIVED:0,COMPLETED:0,CANCELLED:0},
    other:0
  });
});
test('csv quotes values, protects formulas and defaults status',()=>{
  const csv=donationCsv(rows);
  assert.ok(csv.includes('"Rice","PENDING"'));
  assert.ok(csv.includes('"\'=HYPERLINK(""x"")"'));
  assert.ok(csv.endsWith('\r\n'));
  assert.ok(donationCsv([{itemOrAmount:'  +12'}]).includes('"\'  +12"'));
});
