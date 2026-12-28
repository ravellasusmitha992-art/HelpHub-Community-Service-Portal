import test from 'node:test';
import assert from 'node:assert/strict';
import {validSession,loadSession,saveSession,clearSession} from '../src/session.js';

const account={token:'token-example',fullName:'Example',email:'user@example.test',role:'USER'};
function memory(){
  const data=new Map();
  return ()=>({getItem:k=>data.get(k)??null,setItem:(k,v)=>data.set(k,v),removeItem:k=>data.delete(k)});
}
test('sessions round trip and logout clears account details',()=>{
  const storage=memory();
  saveSession({...account,password:'not persisted'},storage);
  assert.deepEqual(loadSession(storage),account);
  clearSession(storage);
  assert.equal(loadSession(storage),null);
});
test('rejects malformed and unknown-role sessions',()=>{
  const storage=memory();
  storage().setItem('hh','not JSON');
  assert.equal(loadSession(storage),null);
  storage().setItem('hh',JSON.stringify({...account,role:'UNKNOWN'}));
  assert.equal(loadSession(storage),null);
  assert.equal(validSession({...account,token:' '}),false);
  assert.throws(()=>saveSession({token:'abc'},storage));
});
test('blocked storage does not prevent login or logout',()=>{
  const blocked=()=>{throw new Error('blocked')};
  assert.equal(loadSession(blocked),null);
  assert.doesNotThrow(()=>saveSession(account,blocked));
  assert.doesNotThrow(()=>clearSession(blocked));
});
