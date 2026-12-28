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
test('csv quotes values, protects formulas and defaults status',()=>{
  const csv=donationCsv(rows);
  assert.ok(csv.includes('"Rice","PENDING"'));
  assert.ok(csv.includes('"\'=HYPERLINK(""x"")"'));
  assert.ok(csv.endsWith('\r\n'));
  assert.ok(donationCsv([{itemOrAmount:'  +12'}]).includes('"\'  +12"'));
});
