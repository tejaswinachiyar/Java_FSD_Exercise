import { test } from 'node:test';
import assert from 'node:assert/strict';
import { endpoints, api, ApiError, resetCsrf } from '../public/api.js';

test('API client obtains CSRF then logs in using same-origin cookies',async()=>{
  const originalFetch=globalThis.fetch, originalDocument=globalThis.document;
  const sent=[];
  globalThis.document={cookie:''};
  globalThis.fetch=async(path,opts)=>{
    sent.push({path,opts});
    if(path==='/api/auth/csrf'){
      document.cookie='XSRF-TOKEN=local-test-csrf';
      return new Response(JSON.stringify({headerName:'X-XSRF-TOKEN',token:'local-test-csrf'}),{status:200});
    }
    return new Response(JSON.stringify({success:true,data:{user:{id:'u',role:'USER'}}}),{status:200});
  };
  try{
    const result=await endpoints.login({email:'asha@approvalflow.test',password:'Password@123'});
    assert.deepEqual(result.user,{id:'u',role:'USER'});
    assert.equal(sent.length,2);assert.equal(sent[0].path,'/api/auth/csrf');assert.equal(sent[1].path,'/api/auth/login');
    assert.equal(sent[1].opts.headers['X-XSRF-TOKEN'],'local-test-csrf');assert.equal(sent[1].opts.credentials,'same-origin');
    assert.equal(sent[1].opts.method,'POST');assert(!('Authorization' in sent[1].opts.headers));
    assert.deepEqual(JSON.parse(sent[1].opts.body),{email:'asha@approvalflow.test',password:'Password@123'});
  }finally{globalThis.fetch=originalFetch;globalThis.document=originalDocument;resetCsrf();}
});
test('all request lifecycle and admin calls match the Spring Boot routes and methods',async()=>{
  const originalFetch=globalThis.fetch,originalDocument=globalThis.document;const calls=[];
  globalThis.document={cookie:'XSRF-TOKEN=abc%2B123'};
  globalThis.fetch=async(path,opts)=>{calls.push({path,method:opts.method,csrf:opts.headers['X-XSRF-TOKEN'],body:opts.body&&JSON.parse(opts.body)});return new Response(JSON.stringify({success:true,data:{}}),{status:200});};
  try{
    const dto={title:'Laptop',description:'Replacement',category:'IT',priority:'HIGH'};
    await endpoints.me();await endpoints.list({status:'PENDING',page:0,size:10,priority:''});await endpoints.request('id');
    await endpoints.create(dto);await endpoints.update('id',dto);await endpoints.act('id','submit');await endpoints.assign('id','r');
    await endpoints.act('id','approve',{reason:'Reviewed'});await endpoints.act('id','reject',{reason:'Rejected'});
    for(const a of ['escalate','close','archive'])await endpoints.act('id',a);
    await endpoints.remove('id');await endpoints.users(0,10);await endpoints.editUser('u',{name:'Test',email:'test@example.com'});
    await endpoints.setActive('u',false);await endpoints.logout();
    assert.deepEqual(calls.map(x=>[x.method,x.path]),[
      ['GET','/api/users/me'],['GET','/api/requests?status=PENDING&page=0&size=10'],['GET','/api/requests/id'],
      ['POST','/api/requests'],['PUT','/api/requests/id'],['POST','/api/requests/id/submit'],['PATCH','/api/requests/id/assign/r'],
      ['POST','/api/requests/id/approve'],['POST','/api/requests/id/reject'],['POST','/api/requests/id/escalate'],
      ['POST','/api/requests/id/close'],['POST','/api/requests/id/archive'],['DELETE','/api/requests/id'],
      ['GET','/api/users?page=0&size=10'],['PUT','/api/users/u'],['PATCH','/api/users/u/active'],['POST','/api/auth/logout']
    ]);
    for(const c of calls)assert.equal(c.csrf,c.method==='GET'?undefined:'abc+123');
    assert.deepEqual(calls[3].body,dto);assert.deepEqual(calls[7].body,{reason:'Reviewed'});assert.deepEqual(calls[15].body,{active:false});
  }finally{globalThis.fetch=originalFetch;globalThis.document=originalDocument;resetCsrf();}
});
test('validation and login errors retain HTTP status and field-level details',async()=>{
  const originalFetch=globalThis.fetch;
  globalThis.fetch=async()=>new Response(JSON.stringify({success:false,message:'Validation failed',errors:{title:'must not be blank'}}),{status:400});
  try{await assert.rejects(api('/api/requests'),e=>e instanceof ApiError&&e.status===400&&e.details.title==='must not be blank');}
  finally{globalThis.fetch=originalFetch;}
});
