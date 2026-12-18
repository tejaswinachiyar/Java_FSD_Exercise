import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { createServer } from '../server.mjs';
import { once } from 'node:events';
async function listen(server){server.listen(0,'127.0.0.1');await once(server,'listening');return 'http://127.0.0.1:'+server.address().port;}
async function close(server){server.closeAllConnections();await new Promise(resolve=>server.close(resolve));}
test('same-origin proxy preserves multiple cookies, CSRF header, request JSON, status and query',async()=>{
 const upstream=http.createServer(async(req,res)=>{
   let raw='';for await(const chunk of req)raw+=chunk;
   if(req.url==='/api/auth/csrf'){
     res.writeHead(200,{'Set-Cookie':['XSRF-TOKEN=sample; Path=/; SameSite=Lax','accessToken=samplejwt; HttpOnly; Path=/; SameSite=Lax'],'Content-Type':'application/json'});
     return res.end(JSON.stringify({headerName:'X-XSRF-TOKEN',token:'sample'}));
   }
   res.writeHead(201,{'Content-Type':'application/json'});res.end(JSON.stringify({url:req.url,method:req.method,csrf:req.headers['x-xsrf-token'],cookie:req.headers.cookie,body:raw}));
 });
 const target=await listen(upstream);const front=createServer(target);const url=await listen(front);
 try{
   const token=await fetch(url+'/api/auth/csrf');
   assert.equal(token.status,200);
   const cookies=token.headers.getSetCookie?.()||[token.headers.get('set-cookie')];
   assert(cookies.join(' ').includes('XSRF-TOKEN=sample'));
   assert(cookies.join(' ').includes('accessToken=samplejwt; HttpOnly'));
   const response=await fetch(url+'/api/requests?page=0',{method:'POST',headers:{'Content-Type':'application/json','X-XSRF-TOKEN':'sample','Cookie':'XSRF-TOKEN=sample; accessToken=samplejwt','Origin':url},body:'{"title":"Test"}'});
   assert.equal(response.status,201);
   assert.deepEqual(await response.json(),{url:'/api/requests?page=0',method:'POST',csrf:'sample',cookie:'XSRF-TOKEN=sample; accessToken=samplejwt',body:'{"title":"Test"}'});
   const rejected=await fetch(url+'/api/requests',{method:'POST',headers:{Origin:'https://untrusted.example'}});
   assert.equal(rejected.status,403);
   const page=await fetch(url);
   assert.equal(page.status,200);assert.match(await page.text(),/Approval Workflow/);
   assert.match(page.headers.get('content-security-policy'),/default-src 'self'/);
   assert.equal((await fetch(url+'/server.mjs')).status,404);
 }finally{await close(front);await close(upstream);}
});
test('offline backend produces friendly error',async()=>{
 const tmp=http.createServer();const target=await listen(tmp);await close(tmp);const front=createServer(target);const url=await listen(front);
 try {const response=await fetch(url+'/api/users/me');assert.equal(response.status,502);assert.match((await response.json()).message,/Start Approval_workflow_JWT/);}
 finally{await close(front);}
});
