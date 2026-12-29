import test from 'node:test';
import assert from 'node:assert/strict';
import {publicRoute,registrationError} from '../src/publicRoutes.js';

test('public navigation opens landing or selected role registration',()=>{
  assert.deepEqual(publicRoute('#roles'),{page:'home',role:'USER'});
  assert.deepEqual(publicRoute('#login'),{page:'login',role:'USER'});
  assert.deepEqual(publicRoute('#register/DONOR'),{page:'register',role:'DONOR'});
  assert.deepEqual(publicRoute('#register/ADMIN'),{page:'register',role:'USER'});
});
test('registration validates confirmation, role and BCrypt byte limit',()=>{
  const input={fullName:'Community member',email:'member@example.test',password:'TestPass123',confirm:'TestPass123',role:'VOLUNTEER'};
  assert.equal(registrationError(input),'');
  assert.match(registrationError({...input,confirm:'wrong'}),/match/);
  assert.match(registrationError({...input,role:'ADMIN'}),/account type/);
  assert.match(registrationError({...input,password:'é'.repeat(37),confirm:'é'.repeat(37)}),/72/);
});
