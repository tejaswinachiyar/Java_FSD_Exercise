import test from 'node:test';
import assert from 'node:assert/strict';

const pause=()=>new Promise(resolve=>setTimeout(resolve,20));
function setupDom(){
  const elem=()=>({innerHTML:'',hidden:false,open:false,addEventListener(){},showModal(){this.open=true},close(){this.open=false}});
  const root=elem(),view=elem(),modal=elem(),toast=elem();
  globalThis.document={cookie:'',querySelector(s){return {'#root':root,'#view':view,'#modal':modal,'#toast':toast}[s]||null}};
  return {root,view,modal,toast};
}
test('app renders a real sign-in screen if the backend returns 401',async()=>{
  const dom=setupDom(),original=globalThis.fetch;
  globalThis.fetch=async()=>new Response(JSON.stringify({success:false,message:'Not logged in'}),{status:401});
  try{await import('../public/app.js?login-test');await pause();assert.match(dom.root.innerHTML,/Welcome back/);assert.match(dom.root.innerHTML,/type="password"/);assert.match(dom.root.innerHTML,/data-form="auth"/);}
  finally{globalThis.fetch=original;}
});
test('app renders admin dashboard and escapes request titles from backend',async()=>{
  const dom=setupDom(),original=globalThis.fetch;
  const user={id:'u',name:'Admin',role:'ADMIN',email:'admin@example.org'};
  globalThis.fetch=async(path)=>{
    const data=path==='/api/users/me'?user:{content:[{id:'req',requestNo:'REQ-1',title:'<script>bad</script>',category:'IT',status:'PENDING',priority:'HIGH',createdBy:{name:'Asha'},sla:{dueAt:'2099-01-01T00:00:00Z'}}],page:0,size:10,totalElements:1,totalPages:1,last:true};
    return new Response(JSON.stringify({success:true,data}),{status:200});
  };
  try{await import('../public/app.js?admin-render-test');for(let i=0;i<10&&!dom.view.innerHTML.includes('REQ-1');i++)await pause();
    assert.match(dom.root.innerHTML,/Approval requests/);assert.match(dom.root.innerHTML,/nav-users/);
    assert.match(dom.view.innerHTML,/REQ-1/);assert.match(dom.view.innerHTML,/&lt;script&gt;bad&lt;\/script&gt;/);
    assert(!dom.view.innerHTML.includes('<script>bad</script>'));assert.match(dom.view.innerHTML,/Pending review/);
  }finally{globalThis.fetch=original;}
});
