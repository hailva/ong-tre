import {test, before, after} from 'node:test';
import {readFileSync} from 'node:fs';
import {initializeTestEnvironment, assertFails, assertSucceeds} from '@firebase/rules-unit-testing';
import {collection, query, where, getDocs, getDoc, doc, setDoc, updateDoc, deleteDoc, Bytes, serverTimestamp} from 'firebase/firestore';

let env, alice, bob, eve, guest;
before(async () => {
  const host = '127.0.0.1';
  const port = Number(process.env.FIRESTORE_EMULATOR_HOST?.split(':').at(-1) || 8080);
  env = await initializeTestEnvironment({projectId:'demo-ongtre', firestore:{
    host, port, rules:readFileSync(new URL('../firestore.rules',import.meta.url),'utf8')
  }});
  await env.clearFirestore();
  alice=env.authenticatedContext('alice').firestore();
  bob=env.authenticatedContext('bob').firestore();
  eve=env.authenticatedContext('eve').firestore();
  guest=env.unauthenticatedContext().firestore();
});
after(async()=>{if(env) await env.cleanup()});

test('Only the owner may create or read their private ledger', async()=>{
  const path='users/alice';
  const data={schema:2,count:0,revision:1,payload:Bytes.fromUint8Array(new Uint8Array([1,2,3])),updatedAt:serverTimestamp()};
  await assertFails(setDoc(doc(guest,path),data));
  await assertFails(setDoc(doc(bob,path),data));
  await assertSucceeds(setDoc(doc(alice,path),data));
  await assertSucceeds(getDoc(doc(alice,path)));
  await assertFails(getDoc(doc(eve,path)));
  await assertFails(getDocs(collection(alice,'users')));
  await assertFails(setDoc(doc(alice,path),data));
  await assertSucceeds(setDoc(doc(alice,path),{...data,revision:2}));
  await assertFails(setDoc(doc(alice,path),{...data,revision:3,extra:'unexpected'}));
});

test('Membership controls reads and edits, only owners manage membership',async()=>{
  const path='groups/trip';
  const data={owner:'alice',members:['alice','bob'],book:'{}',version:1};
  await assertFails(setDoc(doc(eve,path),data));
  await assertSucceeds(setDoc(doc(alice,path),data));
  await assertFails(getDoc(doc(eve,path)));
  await assertFails(getDoc(doc(guest,path)));
  await assertSucceeds(getDocs(query(collection(bob,'groups'),where('members','array-contains','bob'))));
  await assertSucceeds(updateDoc(doc(bob,path),{version:2,book:'{"name":"Trip"}'}));
  await assertFails(updateDoc(doc(bob,path),{members:['alice','bob','eve'],version:3}));
  await assertFails(deleteDoc(doc(bob,path)));
  await assertSucceeds(updateDoc(doc(alice,path),{members:['alice'],version:3}));
  await assertFails(getDoc(doc(bob,path)));
  await assertSucceeds(deleteDoc(doc(alice,path)));
});
