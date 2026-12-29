import test from 'node:test';
import assert from 'node:assert/strict';
import {apiBase} from '../src/api.js';

test('defaults to the Vite same-origin proxy',()=>{
  assert.equal(apiBase(), '/api');
  assert.equal(apiBase('   '), '/api');
});

test('supports configurable deployed and proxy URLs',()=>{
  assert.equal(apiBase(' https://example.test/helphub/api/// '), 'https://example.test/helphub/api');
  assert.equal(apiBase('/api/'), '/api');
});
