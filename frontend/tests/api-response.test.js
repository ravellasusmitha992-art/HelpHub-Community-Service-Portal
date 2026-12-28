import test from 'node:test';
import assert from 'node:assert/strict';
import {requestJson,readApiResponse} from '../src/api.js';

test('authenticated JSON calls merge headers without replacing the bearer token',async()=>{
  const mock=async(url,options)=>{
    assert.equal(url,'/api/requests');
    assert.equal(options.method,'POST');
    assert.equal(options.headers.get('Authorization'),'Bearer signed');
    assert.equal(options.headers.get('X-Trace'),'test');
    return new Response(JSON.stringify({id:1}),{status:200});
  };
  assert.deepEqual(await requestJson('/api','/requests',{method:'POST',headers:{Authorization:'wrong','X-Trace':'test'}},'signed',mock),{id:1});
});

test('preserves server error messages and handles non-JSON failures',async()=>{
  await assert.rejects(()=>readApiResponse(new Response('{"message":"Invalid input"}',{status:400})),/Invalid input/);
  await assert.rejects(()=>readApiResponse(new Response('<html>bad gateway</html>',{status:502})),/HTTP 502/);
});

test('handles no-content and rejects malformed successful responses',async()=>{
  assert.equal(await readApiResponse(new Response(null,{status:204})),null);
  await assert.rejects(()=>readApiResponse(new Response('not json',{status:200})),/invalid response/);
});

test('HTTP status distinguishes expired login from permission denial',async()=>{
  for(const status of [401,403,409]){
    await assert.rejects(()=>readApiResponse(new Response(JSON.stringify({message:'Denied'}),{status})),error=>{
      assert.equal(error.name,'ApiError');assert.equal(error.status,status);assert.equal(error.message,'Denied');return true;
    });
  }
});
