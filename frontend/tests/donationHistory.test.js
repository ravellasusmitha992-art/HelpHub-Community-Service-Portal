import test from 'node:test';
import assert from 'node:assert/strict';
import {donationHistory,donationCsv} from '../src/donationHistory.js';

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
test('csv quotes values, protects formulas and defaults status',()=>{
  const csv=donationCsv(rows);
  assert.ok(csv.includes('"Rice","PENDING"'));
  assert.ok(csv.includes('"\'=HYPERLINK(""x"")"'));
  assert.ok(csv.endsWith('\r\n'));
  assert.ok(donationCsv([{itemOrAmount:'  +12'}]).includes('"\'  +12"'));
});
