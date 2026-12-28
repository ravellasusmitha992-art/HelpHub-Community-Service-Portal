import test from 'node:test';
import assert from 'node:assert/strict';
import {apiBase} from '../src/api.js';

test('defaults to the Spring Boot configured port',()=>{
  assert.equal(apiBase(), 'http://localhost:8080/api');
  assert.equal(apiBase('   '), 'http://localhost:8080/api');
});

test('supports configurable deployed and proxy URLs',()=>{
  assert.equal(apiBase(' https://example.test/helphub/api/// '), 'https://example.test/helphub/api');
  assert.equal(apiBase('/api/'), '/api');
});
