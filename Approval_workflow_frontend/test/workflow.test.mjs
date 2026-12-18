import test from 'node:test';
import assert from 'node:assert/strict';
import { allowedActions, STATUSES, CATEGORIES, PRIORITIES } from '../public/workflow.js';
const user={id:'u',role:'USER'}, reviewer={id:'r',role:'REVIEWER'}, admin={id:'a',role:'ADMIN'};
const draft={status:'DRAFT',createdBy:{userId:'u'}};
const pending={...draft,status:'PENDING',assignedReviewer:{userId:'r'},sla:{dueAt:'2020-01-01T00:00:00Z'}};
test('owner creates paths for draft edit, submit, delete',()=>assert.deepEqual(allowedActions(user,draft),['edit','submit','delete']));
test('non-owner cannot edit or delete draft',()=>assert.deepEqual(allowedActions({id:'other',role:'USER'},draft),[]));
test('only assigned reviewer or admin can decide a pending assigned request',()=>{
  assert.deepEqual(allowedActions(reviewer,pending),['approve','reject','escalate']);
  assert.deepEqual(allowedActions({...reviewer,id:'other'},pending),[]);
  assert.deepEqual(allowedActions(user,pending),[]);
  assert(allowedActions(admin,pending).includes('approve'));
});
test('escalation requires expired SLA',()=>assert.deepEqual(allowedActions(reviewer,{...pending,sla:{dueAt:'2099-01-01T00:00:00Z'}}),['approve','reject']));
test('reviewer can decide an unassigned pending request',()=>assert(allowedActions(reviewer,{...pending,assignedReviewer:null}).includes('approve')));
test('admin closes decided request and archives closed requests',()=>{
  assert(allowedActions(admin,{...pending,status:'APPROVED'}).includes('close'));
  assert(allowedActions(admin,{...pending,status:'REJECTED'}).includes('close'));
  assert(allowedActions(admin,{...pending,status:'CLOSED'}).includes('archive'));
  assert(!allowedActions(admin,{...pending,status:'CLOSED',archived:true}).includes('archive'));
});
test('deleted requests are inert',()=>assert.deepEqual(allowedActions(admin,{...draft,deleted:true}),[]));
test('enum lists match backend DTO values',()=>{
  assert.deepEqual(STATUSES,['DRAFT','PENDING','ESCALATED','APPROVED','REJECTED','CLOSED']);
  assert.deepEqual(CATEGORIES,['IT','HR','PROCUREMENT','FINANCE','GENERAL']);
  assert.deepEqual(PRIORITIES,['LOW','MEDIUM','HIGH','CRITICAL']);
});
