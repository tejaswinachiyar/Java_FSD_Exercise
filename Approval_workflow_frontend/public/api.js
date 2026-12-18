export class ApiError extends Error {
  constructor(message,status,details={}){super(message);this.name='ApiError';this.status=status;this.details=details;}
}
let csrf;
export function resetCsrf(){csrf=undefined;}
function tokenCookie(){
  try{const cookie=document.cookie.split(';').map(s=>s.trim()).find(s=>s.startsWith('XSRF-TOKEN='));
    return cookie?decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)):undefined;
  }catch{return undefined;}
}
export async function getCsrf(){
  const response=await fetch('/api/auth/csrf',{credentials:'same-origin',cache:'no-store',headers:{Accept:'application/json'}});
  const data=await response.json().catch(()=>({}));
  if(!response.ok||!data.token)throw new ApiError(data.message||'Unable to initialize the security token',response.status);
  csrf=data.token;return csrf;
}
export async function api(path,{method='GET',body}={}){
  method=method.toUpperCase();
  const headers={Accept:'application/json'};
  if(!['GET','HEAD','OPTIONS'].includes(method))headers['X-XSRF-TOKEN']=tokenCookie()||await getCsrf();
  if(body!==undefined)headers['Content-Type']='application/json';
  let response;
  try{response=await fetch(path,{method,credentials:'same-origin',cache:'no-store',headers,...(body===undefined?{}:{body:JSON.stringify(body)})});}
  catch{throw new ApiError('Could not connect to the frontend server.',0);}
  const data=await response.json().catch(()=>({}));
  if(!response.ok||data.success===false)throw new ApiError(data.message||`Request failed (${response.status})`,response.status,data.errors||{});
  return Object.hasOwn(data,'data')?data.data:data;
}
export const endpoints={
  me:()=>api('/api/users/me'),
  login:async(body)=>{await getCsrf();return api('/api/auth/login',{method:'POST',body});},
  register:async(body)=>{await getCsrf();return api('/api/auth/register',{method:'POST',body});},
  logout:()=>api('/api/auth/logout',{method:'POST'}),
  list:(filters={})=>api('/api/requests?'+new URLSearchParams(Object.entries(filters).filter(([,v])=>v!==''&&v!=null))),
  request:id=>api('/api/requests/'+encodeURIComponent(id)),
  create:body=>api('/api/requests',{method:'POST',body}),
  update:(id,body)=>api('/api/requests/'+encodeURIComponent(id),{method:'PUT',body}),
  act:(id,action,body)=>api('/api/requests/'+encodeURIComponent(id)+'/'+action,{method:'POST',body}),
  assign:(id,userId)=>api('/api/requests/'+encodeURIComponent(id)+'/assign/'+encodeURIComponent(userId),{method:'PATCH'}),
  remove:id=>api('/api/requests/'+encodeURIComponent(id),{method:'DELETE'}),
  users:(page=0,size=20)=>api('/api/users?'+new URLSearchParams({page,size})),
  editUser:(id,body)=>api('/api/users/'+encodeURIComponent(id),{method:'PUT',body}),
  setActive:(id,active)=>api('/api/users/'+encodeURIComponent(id)+'/active',{method:'PATCH',body:{active}})
};
