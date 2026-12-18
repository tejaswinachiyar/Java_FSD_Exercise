import http from 'node:http';
import https from 'node:https';
import { createReadStream, statSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { resolve, dirname } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const publicDir = resolve(here, 'public');
const files = new Map([
  ['/', ['index.html', 'text/html; charset=utf-8']],
  ['/index.html', ['index.html', 'text/html; charset=utf-8']],
  ['/app.js', ['app.js', 'text/javascript; charset=utf-8']],
  ['/api.js', ['api.js', 'text/javascript; charset=utf-8']],
  ['/workflow.js', ['workflow.js', 'text/javascript; charset=utf-8']],
  ['/style.css', ['style.css', 'text/css; charset=utf-8']]
]);
const hop = new Set(['connection','keep-alive','proxy-authenticate','proxy-authorization','te','trailer','transfer-encoding','upgrade']);
function json(res, status, message) {
  if (res.headersSent) return res.destroy();
  res.writeHead(status, {'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'});
  res.end(JSON.stringify({success:false,message,status,errors:{}}));
}

export function createServer(backend = process.env.BACKEND_URL || 'http://localhost:8081') {
  const target = new URL(backend);
  if (!['http:','https:'].includes(target.protocol) || target.username || target.password || target.pathname !== '/' || target.search || target.hash)
    throw new Error('BACKEND_URL must be an HTTP(S) origin, without a path or credentials.');
  const transport = target.protocol === 'https:' ? https : http;
  return http.createServer((req,res) => {
    let url;
    try { url = new URL(req.url,'http://localhost'); }
    catch {return json(res,400,'Malformed URL');}
    if (url.pathname.startsWith('/api/')) {
      const unsafe=!['GET','HEAD','OPTIONS'].includes(req.method);
      // The local proxy only accepts write requests from its own browser origin.
      if (unsafe && req.headers.origin && req.headers.origin !== 'http://' + req.headers.host)
        return json(res,403,'Cross-origin modification blocked');
      const headers={};
      for (const [key,value] of Object.entries(req.headers))
        if(!hop.has(key) && !['host','origin','referer'].includes(key)) headers[key]=value;
      headers.host=target.host;
      const request=transport.request(target,{
        method:req.method,path:url.pathname+url.search,headers,timeout:15000
      }, upstream => {
        const outputHeaders={};
        for(const [k,v] of Object.entries(upstream.headers))if(!hop.has(k))outputHeaders[k]=v;
        outputHeaders['cache-control']='no-store';
        res.writeHead(upstream.statusCode || 502, outputHeaders);
        upstream.pipe(res);
      });
      request.on('timeout',()=>request.destroy(new Error('Backend timed out')));
      request.on('error',()=>json(res,502,'Backend unavailable. Start Approval_workflow_JWT on port 8081 and try again.'));
      req.on('aborted',()=>request.destroy());
      req.pipe(request);
      return;
    }
    if (!['GET','HEAD'].includes(req.method)) return json(res,405,'Method not allowed');
    const entry=files.get(url.pathname);
    if (!entry) return json(res,404,'Page not found');
    const path=resolve(publicDir,entry[0]);
    res.writeHead(200,{
      'Content-Type':entry[1],
      'Content-Length':statSync(path).size,
      'Cache-Control':'no-cache',
      'X-Content-Type-Options':'nosniff',
      'Referrer-Policy':'same-origin',
      'X-Frame-Options':'DENY',
      'Content-Security-Policy':"default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'"
    });
    if(req.method==='HEAD')return res.end();
    createReadStream(path).pipe(res);
  });
}
if(process.argv[1] && resolve(process.argv[1])===fileURLToPath(import.meta.url)){
  const port=Number(process.env.PORT || 5173);
  createServer().listen(port,'127.0.0.1',()=>console.log('Approval Workflow Frontend: http://localhost:'+port+'\nAPI proxy: '+(process.env.BACKEND_URL||'http://localhost:8081')));
}
