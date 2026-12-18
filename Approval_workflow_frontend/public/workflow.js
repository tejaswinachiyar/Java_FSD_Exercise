export const STATUSES=['DRAFT','PENDING','ESCALATED','APPROVED','REJECTED','CLOSED'];
export const CATEGORIES=['IT','HR','PROCUREMENT','FINANCE','GENERAL'];
export const PRIORITIES=['LOW','MEDIUM','HIGH','CRITICAL'];

export function allowedActions(user, request, now=Date.now()) {
  if(!user||!request||request.deleted)return [];
  const admin=user.role==='ADMIN';
  const owner=request.createdBy?.userId===user.id;
  const reviewer=user.role==='REVIEWER' && (!request.assignedReviewer || request.assignedReviewer.userId===user.id);
  const actions=[];
  if(request.status==='DRAFT'){
    if(owner)actions.push('edit','submit');
    if(owner||admin)actions.push('delete');
  }
  if(admin&&!request.archived) actions.push('assign');
  if((admin||reviewer)&&['PENDING','ESCALATED'].includes(request.status)){
    actions.push('approve','reject');
    if(request.status==='PENDING'&&request.sla?.dueAt&&Date.parse(request.sla.dueAt)<=now)actions.push('escalate');
  }
  if(admin&&['APPROVED','REJECTED'].includes(request.status))actions.push('close');
  if(admin&&request.status==='CLOSED'&&!request.archived)actions.push('archive');
  return actions;
}
export function friendly(value){return String(value??'').replaceAll('_',' ').toLowerCase().replace(/\b\w/g,x=>x.toUpperCase());}
