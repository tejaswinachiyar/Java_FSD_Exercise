import { endpoints, resetCsrf } from './api.js';
import { STATUSES, CATEGORIES, PRIORITIES, allowedActions, friendly } from './workflow.js';

const root=document.querySelector('#root');
const modal=document.querySelector('#modal');
const toast=document.querySelector('#toast');
const state={user:null,authMode:'login',authEmail:'',view:'requests',page:0,size:10,filters:{status:'',category:'',priority:'',scope:''},data:null,counts:null,error:'',loading:false,userPage:0,users:null,selected:null,modalUser:null,epoch:0};
let toastTimer;
const esc=value=>String(value??'').replace(/[&<>"']/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const fmt=value=>{if(!value)return '—';const date=new Date(value);return Number.isNaN(+date)?'—':new Intl.DateTimeFormat('en-IN',{dateStyle:'medium',timeStyle:'short'}).format(date)};
const initials=name=>String(name||'?').trim().split(/\s+/).slice(0,2).map(x=>x[0]?.toUpperCase()||'').join('');
const button=(label,action,cls='secondary',extra='')=>`<button type="button" class="${cls}" data-action="${esc(action)}" ${extra}>${esc(label)}</button>`;
const pill=(value)=>`<span class="pill ${esc(String(value??'').toLowerCase())}">${esc(friendly(value)||'—')}</span>`;
const options=(values,selected,allLabel)=>`${allLabel!==undefined?`<option value="">${esc(allLabel)}</option>`:''}${values.map(v=>`<option value="${esc(v)}" ${v===selected?'selected':''}>${esc(friendly(v))}</option>`).join('')}`;
const field=(label,name,input)=>`<div class="field"><label for="${name}">${esc(label)}</label>${input}</div>`;
const input=(name,type,value='',extras='')=>`<input id="${name}" name="${name}" type="${type}" value="${esc(value)}" ${extras}>`;
const msg=e=>[e.message,...Object.entries(e.details||{}).map(([k,v])=>k+': '+v)].filter(Boolean).join(' • ');
function notice(message,error=false){clearTimeout(toastTimer);toast.textContent=message;toast.className='toast'+(error?' error':'');toast.hidden=false;toastTimer=setTimeout(()=>toast.hidden=true,4500);}
function formError(form,message){let n=form.querySelector('.form-error');if(n){n.textContent=message;n.hidden=false;}}
function resetSession(message=''){
  state.epoch++;state.user=null;state.authMode='login';state.selected=null;state.data=null;state.counts=null;state.users=null;state.view='requests';state.page=0;state.userPage=0;state.filters={status:'',category:'',priority:'',scope:''};resetCsrf();closeModal();renderAuth(message);
}
function handleError(e){if(e.status===401){resetSession('Your session has ended. Sign in again.');return;}notice(msg(e),true);}
function renderAuth(message=''){
  const register=state.authMode==='register';
  root.innerHTML=`<div class="auth"><section class="auth-side"><div class="brand"><div class="brand-mark">✓</div><div>Approval Workflow<small>Java FSD workspace</small></div></div><div><h1>Requests.<br>Reviewed.<br>Resolved.</h1><p class="hero-copy">Create a request, track its approval status, and manage decisions in one workspace.</p></div><div class="auth-foot">Spring Boot · MongoDB · Secure cookie authentication</div></section><section class="auth-form-wrap"><div class="auth-form"><h2>${register?'Create your account':'Welcome back'}</h2><p class="muted">${register?'Register as a requester.':'Sign in to your approval workspace.'}</p><form data-form="auth">
  ${register?field('Full name','name',input('name','text','','required maxlength="100" autocomplete="name"')):''}
  ${field('Email address','email',input('email','email',state.authEmail,'required maxlength="180" autocomplete="username" placeholder="you@example.com"'))}
  ${field('Password','password',input('password','password','','required maxlength="100" '+(register?'minlength="8" autocomplete="new-password"':'autocomplete="current-password"')))}
  <div class="form-error" role="alert" ${message?'':'hidden'}>${esc(message)}</div><button class="primary full" type="submit">${register?'Register account':'Sign in'}</button></form><p class="auth-action">${register?'Already registered?':'New to the workspace?'} ${button(register?'Sign in':'Create account','toggle-auth','text-button')}</p>
  ${!register?`<div class="auth-demo"><p class="small muted">Use an imported sample account for a local demonstration.</p><div class="sample-row"><button type="button" class="demo" data-action="demo" data-role="USER">Requester</button><button type="button" class="demo" data-action="demo" data-role="REVIEWER">Reviewer</button><button type="button" class="demo" data-action="demo" data-role="ADMIN">Admin</button></div></div>`:''}
  </div></section></div>`;
}
function sidebar(){const u=state.user;return `<aside class="sidebar"><div class="brand"><div class="brand-mark">✓</div><div>Approval Flow<small>Workflow workspace</small></div></div><nav class="nav"><span class="nav-label">Workspace</span><button type="button" class="${state.view==='requests'?'active':''}" data-action="nav-requests"><span class="nav-icon">▤</span>Requests</button>${u.role==='ADMIN'?`<button type="button" class="${state.view==='users'?'active':''}" data-action="nav-users"><span class="nav-icon">♙</span>Users</button>`:''}</nav><div class="sidebar-footer"><div class="person"><div class="avatar">${esc(initials(u.name))}</div><div><strong>${esc(u.name)}</strong><small>${esc(friendly(u.role))}</small></div></div><button type="button" data-action="logout">↪ Sign out</button></div></aside>`;}
function renderShell(){
  if(!state.user)return;
  root.innerHTML=`<div class="shell">${sidebar()}<section class="workspace"><header class="top"><div><h1>${state.view==='users'?'Users':state.user.role==='USER'?'My requests':'Approval requests'}</h1><p>${state.view==='users'?'Manage requester and reviewer accounts.':state.user.role==='USER'?'Create and track your requests.':'Review, assign and resolve requests.'}</p></div><div class="right"><span class="status-online"><i class="dot"></i> ${esc(friendly(state.user.role))} workspace</span>${state.view==='requests'?button('+ New request','new','primary'):''}</div></header><div id="view"></div></section></div>`;
  renderView();
}
function metric(label,key,style,note){return `<div class="metric ${style}"><small>${label}</small><strong>${state.counts?.[key]??'—'}</strong><div class="metric-note">${note}</div></div>`;}
function filters(){
  return `<div class="filters"><div class="filter"><label for="status">Status</label><select id="status" data-filter="status">${options(STATUSES,state.filters.status,'All statuses')}</select></div><div class="filter"><label for="category">Category</label><select id="category" data-filter="category">${options(CATEGORIES,state.filters.category,'All categories')}</select></div><div class="filter"><label for="priority">Priority</label><select id="priority" data-filter="priority">${options(PRIORITIES,state.filters.priority,'All priorities')}</select></div>${state.user.role!=='USER'?`<div class="filter"><label for="scope">Scope</label><select id="scope" data-filter="scope"><option value="">All requests</option><option value="mine" ${state.filters.scope==='mine'?'selected':''}>Created by me</option>${state.user.role==='REVIEWER'?`<option value="assigned" ${state.filters.scope==='assigned'?'selected':''}>Assigned to me</option>`:''}</select></div>`:''}${button('Clear','clear-filters','secondary')}</div>`;
}
function row(r){const overdue=r.status==='PENDING'&&r.sla?.dueAt&&Date.parse(r.sla.dueAt)<=Date.now();return `<tr><td class="title-cell"><button class="request-link" type="button" data-action="open-request" data-id="${esc(r.id)}"><strong>${esc(r.title)}</strong><span class="sub">${esc(r.requestNo||r.id)}</span></button></td><td>${esc(friendly(r.category))}</td><td>${pill(r.priority)}</td><td>${pill(r.status)}${r.archived?'<span class="sub">Archived</span>':''}</td><td>${esc(r.createdBy?.name||'—')}</td><td>${esc(r.assignedReviewer?.name||'Unassigned')}</td><td class="${overdue?'sla-overdue':''}">${esc(r.sla?.dueAt?fmt(r.sla.dueAt):'—')}${overdue?'<span class="sub">Overdue</span>':''}</td><td>${button('View →','open-request','text-button',`data-id="${esc(r.id)}"`)}</td></tr>`;}
function pager(d,pageAction){
  const page=d?.page??0;const pages=d?.totalPages??0;
  const first=d?.totalElements? page*d.size+1:0;
  const last=Math.min((page+1)*(d?.size??10),d?.totalElements??0);
  return `<div class="page-footer"><span>${first}–${last} of ${d?.totalElements??0}</span><div class="pager">${button('Previous',pageAction,'secondary',`data-page="${page-1}" ${page<=0?'disabled':''}`)}<span>Page ${page+1} / ${Math.max(1,pages)}</span>${button('Next',pageAction,'secondary',`data-page="${page+1}" ${!d||d.last?'disabled':''}`)}</div></div>`;
}
function empty(title,text){return `<div class="empty"><h3>${esc(title)}</h3><p>${esc(text)}</p></div>`;}
function renderView(){
  const v=document.querySelector('#view');if(!v||!state.user)return;
  const err=state.error?`<div class="banner" role="alert"><span>${esc(state.error)}</span>${button('Retry','refresh','secondary')}</div>`:'';
  if(state.view==='users'){
    const d=state.users;
    v.innerHTML=err+`<div class="panel"><div class="panel-heading"><div><h2>All accounts</h2><p>Read and update names, emails, or access status.</p></div>${button('Refresh','refresh')}</div>
    ${state.loading?empty('Loading accounts','Please wait.'):d?.content?.length?`<div class="table-wrap"><table><thead><tr><th scope="col">Name / email</th><th scope="col">Role</th><th scope="col">Status</th><th scope="col">Active requests</th><th scope="col">Actions</th></tr></thead><tbody>${d.content.map(u=>`<tr><td><strong>${esc(u.name)}</strong><span class="sub">${esc(u.email)}</span></td><td>${pill(u.role)}</td><td>${pill(u.active?'ACTIVE':'INACTIVE')}</td><td>${esc(u.activeRequestCount??0)}</td><td>${button('Edit','edit-user','secondary',`data-id="${esc(u.id)}"`)} ${button(u.active?'Deactivate':'Activate','toggle-user','secondary',`data-id="${esc(u.id)}" ${u.id===state.user.id?'disabled':''}`)}</td></tr>`).join('')}</tbody></table></div>`:empty('No accounts found','Refresh to try again.')}${pager(d,'user-page')}</div>`;
    return;
  }
  const d=state.data;
  v.innerHTML=err+`<div class="metrics">${metric('All requests','all','','Visible to your role')}${metric('Pending review','pending','pending','Awaiting a decision')}${metric('Approved','approved','approved','Approved, not closed')}${metric('Escalated','escalated','escalated','SLA escalations')}</div><div class="panel"><div class="panel-heading"><div><h2>Request register</h2><p>${d?.totalElements??0} matching requests</p></div>${button('Refresh','refresh')}</div>
  ${filters()}${state.loading?empty('Loading requests','Please wait.'):d?.content?.length?`<div class="table-wrap"><table><thead><tr><th scope="col">Request</th><th scope="col">Category</th><th scope="col">Priority</th><th scope="col">Status</th><th scope="col">Creator</th><th scope="col">Reviewer</th><th scope="col">SLA deadline</th><th scope="col"><span class="sr-only">Open</span></th></tr></thead><tbody>${d.content.map(row).join('')}</tbody></table></div>`:empty('No requests found','Change your filters or create a new request.')}${pager(d,'request-page')}</div>`;
}
async function loadRequests(){
  const epoch=++state.epoch;state.loading=true;state.error='';renderView();
  const q={status:state.filters.status,category:state.filters.category,priority:state.filters.priority,page:state.page,size:state.size};
  if(state.filters.scope==='mine')q.createdByUserId=state.user.id;
  if(state.filters.scope==='assigned')q.assignedReviewerId=state.user.id;
  try{
    const [data,...metrics]=await Promise.all([endpoints.list(q),...['','PENDING','APPROVED','ESCALATED'].map(status=>endpoints.list({status,size:1,page:0}))]);
    if(epoch!==state.epoch)return;
    state.data=data;
    state.counts=Object.fromEntries(['all','pending','approved','escalated'].map((k,i)=>[k,metrics[i].totalElements]));
    if(data.totalPages>0&&data.page>=data.totalPages){state.page=data.totalPages-1;return loadRequests();}
  }catch(e){if(epoch!==state.epoch)return;if(e.status===401){resetSession('Your session has ended. Sign in again.');return;}state.error=msg(e);state.data=null;state.counts=null;}
  finally{if(epoch===state.epoch){state.loading=false;renderView();}}
}
async function loadUsers(){
  const epoch=++state.epoch;state.loading=true;state.error='';renderView();
  try{const data=await endpoints.users(state.userPage,10);if(epoch!==state.epoch)return;state.users=data;if(data.totalPages>0&&data.page>=data.totalPages){state.userPage=data.totalPages-1;return loadUsers();}}
  catch(e){if(epoch!==state.epoch)return;if(e.status===401){resetSession('Your session has ended. Sign in again.');return;}state.error=msg(e);state.users=null;}
  finally{if(epoch===state.epoch){state.loading=false;renderView();}}
}
function refresh(){return state.view==='users'?loadUsers():loadRequests();}
function setModal(title,body,actions=''){
  modal.innerHTML=`<div class="dialog-head"><h2 id="modal-title">${esc(title)}</h2>${button('×','close-modal','close-button','aria-label="Close dialog"')}</div>${body}${actions}`;
  if(!modal.open)modal.showModal();
}
function closeModal(){if(modal.open)modal.close();state.selected=null;state.modalUser=null;}
const detail=(label,value)=>`<div class="detail"><label>${esc(label)}</label><strong>${esc(value||'—')}</strong></div>`;
async function openRequest(id){
  try{const r=await endpoints.request(id);if(!state.user)return;state.selected=r;showRequest(r);}
  catch(e){handleError(e);}
}
function showRequest(r){
  state.selected=r;
  const actions=allowedActions(state.user,r);
  const history=(r.history||[]).map(h=>`<li><strong>${esc(friendly(h.action))}</strong><div class="meta">${esc(h.performedBy?.name||'System')} · ${esc(fmt(h.at))}</div>${h.fromStatus||h.toStatus?`<p>${esc(friendly(h.fromStatus)||'New')} → ${esc(friendly(h.toStatus)||'—')}</p>`:''}${h.remarks?`<p>${esc(h.remarks)}</p>`:''}</li>`).join('');
  const actionLabels={edit:'Edit draft',submit:'Submit for review',delete:'Delete draft',assign:'Assign reviewer',approve:'Approve',reject:'Reject',escalate:'Escalate',close:'Close request',archive:'Archive'};
  setModal(r.requestNo||'Request details',`<div class="dialog-body"><div class="small muted">${esc(friendly(r.category))} · ${esc(r.id)}</div><h2>${esc(r.title)}</h2><div class="sample-row">${pill(r.status)}${pill(r.priority)}${r.archived?pill('ARCHIVED'):''}</div><div class="details-grid">${detail('Creator',r.createdBy?.name)}${detail('Reviewer',r.assignedReviewer?.name||'Unassigned')}${detail('Created',fmt(r.createdAt))}${detail('SLA due',fmt(r.sla?.dueAt))}</div><h3>Description</h3><p class="description">${esc(r.description)}</p>
  ${r.decision?`<div class="detail"><label>Decision · ${esc(fmt(r.decision.at))}</label><strong>${esc(friendly(r.decision.outcome))} by ${esc(r.decision.by?.name||'—')}</strong><p class="description">${esc(r.decision.reason||'No remarks')}</p></div>`:''}<h3>Activity history</h3><ul class="timeline">${history||'<li>No history entries.</li>'}</ul></div>`,`<div class="actions">${actions.map(a=>button(actionLabels[a],'request-action',a==='reject'||a==='delete'?'danger':a==='submit'||a==='approve'?'primary':'secondary',`data-operation="${a}"`)).join('')||'<span class="muted">No actions available for your role and this status.</span>'}</div>`);
}
function requestEditor(r=null){
  state.selected=r;
  setModal(r?'Edit draft':'New request',`<form data-form="request-editor"><div class="dialog-body">${field('Request title','title',input('title','text',r?.title,'required maxlength="120" placeholder="e.g. New laptop for the design team"'))}
  ${field('Description','description',`<textarea id="description" name="description" required maxlength="2000" placeholder="Explain the request and why it is needed.">${esc(r?.description)}</textarea>`)}
  <div class="two-col">${field('Category','editor-category',`<select id="editor-category" name="category" required>${options(CATEGORIES,r?.category??'GENERAL')}</select>`)}${field('Priority','editor-priority',`<select id="editor-priority" name="priority" required>${options(PRIORITIES,r?.priority??'MEDIUM')}</select>`)}</div><div class="form-error" role="alert" hidden></div></div><div class="actions"><button class="primary" type="submit">${r?'Save changes':'Create draft'}</button>${button('Cancel',r?'back-request':'close-modal')}</div></form>`);
}
async function requestAction(operation){
  const r=state.selected;if(!r)return;
  if(!allowedActions(state.user,r).includes(operation))return notice('This action is not available.',true);
  if(operation==='edit')return requestEditor(r);
  if(operation==='assign'){
    setModal('Assign reviewer',`<div class="dialog-body"><p>Loading active reviewers…</p></div>`);
    try{
      let reviewers=[],page=0,last=false;
      while(!last){const d=await endpoints.users(page++,100);reviewers.push(...d.content.filter(u=>u.role==='REVIEWER'&&u.active));last=d.last;}
      if(!modal.open||state.selected?.id!==r.id)return;
      setModal('Assign reviewer',`<form data-form="assign"><div class="dialog-body"><p class="muted">Choose who should review ${esc(r.requestNo)}.</p><div class="field"><label for="reviewerId">Reviewer</label><select id="reviewerId" name="reviewerId" required><option value="">Select reviewer</option>${reviewers.map(x=>`<option value="${esc(x.id)}" ${x.id===r.assignedReviewer?.userId?'selected':''}>${esc(x.name)} · ${esc(x.email)}</option>`).join('')}</select></div>${reviewers.length?'':'<p>No active reviewers are available.</p>'}<div class="form-error" role="alert" hidden></div></div><div class="actions"><button class="primary" type="submit" ${reviewers.length?'':'disabled'}>Assign reviewer</button>${button('Back','back-request')}</div></form>`);
    }catch(e){handleError(e);if(state.user&&modal.open)showRequest(r);}
    return;
  }
  const labels={submit:'Submit request',approve:'Approve request',reject:'Reject request',escalate:'Escalate request',close:'Close request',archive:'Archive request',delete:'Delete draft'};
  const remarks=['approve','reject'].includes(operation);
  setModal(labels[operation],`<form data-form="confirm-action" data-operation="${esc(operation)}"><div class="dialog-body"><p>Confirm ${esc(labels[operation].toLowerCase())} for <strong>${esc(r.requestNo)}</strong>.</p>${remarks?field('Decision remarks (optional)','reason',`<textarea id="reason" name="reason" maxlength="1000" placeholder="Add a reason for this decision"></textarea>`):''}<div class="form-error" role="alert" hidden></div></div><div class="actions"><button class="${operation==='delete'||operation==='reject'?'danger':'primary'}" type="submit">Confirm</button>${button('Back','back-request')}</div></form>`);
}
function userEditor(u){state.modalUser=u;setModal('Edit account',`<form data-form="edit-user"><div class="dialog-body">${field('Full name','name',input('name','text',u.name,'required maxlength="100"'))}${field('Email address','email',input('email','email',u.email,'required maxlength="180"'))}<div class="form-error" role="alert" hidden></div></div><div class="actions"><button class="primary" type="submit">Save account</button>${button('Cancel','close-modal')}</div></form>`);}
function userToggle(u){state.modalUser=u;setModal(u.active?'Deactivate account':'Activate account',`<form data-form="toggle-user"><div class="dialog-body"><p>${u.active?'Deactivate':'Activate'} <strong>${esc(u.name)}</strong>?</p><div class="form-error" role="alert" hidden></div></div><div class="actions"><button class="primary" type="submit">Confirm</button>${button('Cancel','close-modal')}</div></form>`);}
async function submitForm(e){
  const form=e.target;if(!(form instanceof HTMLFormElement)||!form.dataset.form)return;e.preventDefault();
  const submit=form.querySelector('[type=submit]');if(submit?.disabled)return;if(submit)submit.disabled=true;
  const values=Object.fromEntries(new FormData(form));
  try{
    switch(form.dataset.form){
      case 'auth':
        if(state.authMode==='register'){await endpoints.register(values);state.authEmail=values.email;state.authMode='login';renderAuth();notice('Account created. Sign in with your new password.');}
        else{const result=await endpoints.login(values);state.user=result.user;state.view='requests';state.page=0;state.counts=null;state.data=null;renderShell();await loadRequests();notice('Signed in successfully.');}
        break;
      case 'request-editor':{
        const selected=state.selected;const r=selected?await endpoints.update(selected.id,values):await endpoints.create(values);
        state.selected=r;notice(selected?'Draft updated.':'Draft created.');await refresh();if(state.user)showRequest(r);break;
      }
      case 'assign':{
        const r=await endpoints.assign(state.selected.id,values.reviewerId);notice('Reviewer assigned.');await refresh();if(state.user)showRequest(r);break;
      }
      case 'confirm-action':{
        const op=form.dataset.operation;const id=state.selected.id;
        if(op==='delete'){await endpoints.remove(id);closeModal();notice('Draft deleted.');await refresh();}
        else{const r=await endpoints.act(id,op,['approve','reject'].includes(op)?{reason:values.reason||''}:undefined);notice(friendly(op)+' completed.');await refresh();if(state.user)showRequest(r);}break;
      }
      case 'edit-user':{
        await endpoints.editUser(state.modalUser.id,values);closeModal();notice('Account updated.');state.user=await endpoints.me();renderShell();await refresh();break;
      }
      case 'toggle-user':{
        await endpoints.setActive(state.modalUser.id,!state.modalUser.active);closeModal();notice('Account status updated.');await refresh();break;
      }
    }
  }catch(e){if(e.status===401&&form.dataset.form!=='auth')resetSession('Your session has ended. Sign in again.');else formError(form,msg(e));}
  finally{if(submit)submit.disabled=false;}
}
async function click(e){
  const b=e.target.closest('[data-action]');if(!b||b.disabled)return;
  switch(b.dataset.action){
    case 'toggle-auth':state.authMode=state.authMode==='login'?'register':'login';renderAuth();break;
    case 'demo':{
      const samples={USER:'asha@approvalflow.test',REVIEWER:'ravi.reviewer@approvalflow.test',ADMIN:'admin@approvalflow.test'};
      document.querySelector('#email').value=samples[b.dataset.role];document.querySelector('#password').value='Password@123';break;
    }
    case 'nav-requests':state.view='requests';state.error='';renderShell();await loadRequests();break;
    case 'nav-users':if(state.user.role==='ADMIN'){state.view='users';state.error='';renderShell();await loadUsers();}break;
    case 'logout':b.disabled=true;try{await endpoints.logout();resetSession();notice('Signed out.');}catch(e){if(e.status===401)resetSession();else handleError(e);}finally{b.disabled=false;}break;
    case 'refresh':await refresh();break;
    case 'clear-filters':state.filters={status:'',category:'',priority:'',scope:''};state.page=0;await loadRequests();break;
    case 'request-page':state.page=Math.max(0,Number(b.dataset.page));await loadRequests();break;
    case 'user-page':state.userPage=Math.max(0,Number(b.dataset.page));await loadUsers();break;
    case 'new':requestEditor();break;
    case 'open-request':await openRequest(b.dataset.id);break;
    case 'close-modal':closeModal();break;
    case 'back-request':if(state.selected)showRequest(state.selected);else closeModal();break;
    case 'request-action':await requestAction(b.dataset.operation);break;
    case 'edit-user':{const u=state.users?.content.find(u=>u.id===b.dataset.id);if(u)userEditor(u);break;}
    case 'toggle-user':{const u=state.users?.content.find(u=>u.id===b.dataset.id);if(u&&u.id!==state.user.id)userToggle(u);break;}
  }
}
root.addEventListener('submit',submitForm);modal.addEventListener('submit',submitForm);
root.addEventListener('click',click);modal.addEventListener('click',click);
root.addEventListener('change',e=>{const filter=e.target.dataset.filter;if(filter){state.filters[filter]=e.target.value;state.page=0;loadRequests();}});
modal.addEventListener('close',()=>{state.selected=null;state.modalUser=null;});
async function init(){
  try{state.user=await endpoints.me();renderShell();await loadRequests();}
  catch(e){renderAuth(e.status===401?'':msg(e));}
}
init();
