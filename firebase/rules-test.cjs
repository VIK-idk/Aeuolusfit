const fs=require('fs');
const {initializeTestEnvironment,assertFails,assertSucceeds}=require('@firebase/rules-unit-testing');
const {setDoc,doc,getDoc,collection,getDocs,query,where,updateDoc,deleteDoc,runTransaction}=require('firebase/firestore');
(async()=>{
const env=await initializeTestEnvironment({projectId:'demo-aeolusfit',firestore:{rules:fs.readFileSync('../firestore.rules.template','utf8')}});
try {
const db=env.authenticatedContext('titular').firestore(),other=env.authenticatedContext('otra').firestore();
const anon=env.unauthenticatedContext().firestore();
const u='usuarios/titular',pr='prendas/uno',p=u+'/configuracion/perfiles',s=u+'/configuracion/estado_actual';
await assertSucceeds(setDoc(doc(db,u),{nombre:'Prueba',edad:20,onboardingCompletado:true}));
await assertFails(getDoc(doc(anon,u)));
await assertFails(getDoc(doc(other,u)));
await assertFails(updateDoc(doc(other,u),{edad:42}));
await assertSucceeds(runTransaction(db,async tx=>{await tx.get(doc(db,p));await tx.get(doc(db,s));tx.set(doc(db,p),{versionPerfiles:2,perfil_5:{nombre:'Perfil',ajuste:-2}});tx.set(doc(db,s),{perfilActivo:'perfil_5'});}));
await assertSucceeds(setDoc(doc(db,pr),{nombre:'Jersey',categoria:'Jersey',uidUsuario:'titular',fotoMiniatura:'miniatura'}));
await assertSucceeds(getDocs(query(collection(db,'prendas'),where('uidUsuario','==','titular'),where('categoria','==','Jersey'))));
await assertFails(getDocs(collection(db,'prendas')));
await assertFails(updateDoc(doc(db,pr),{uidUsuario:'otra'}));
await assertFails(deleteDoc(doc(other,pr)));
await assertSucceeds(setDoc(doc(db,u+'/moviles/m1'),{token:'prueba',puerta:true}));
await assertSucceeds(setDoc(doc(db,u+'/familiares/perfil_5/mensajesChat/uno'),{texto:'Hola',esUsuario:true,timestamp:123}));
await assertFails(setDoc(doc(db,'dispositivos_iot/M001'),{humedad:40}));
await assertFails(getDoc(doc(other,'dispositivos_iot/M001')));
await assertSucceeds(getDoc(doc(env.authenticatedContext('__M001_UID__').firestore(),'dispositivos_iot/M001')));
await assertSucceeds(deleteDoc(doc(db,pr)));
console.log('OK: 16 comprobaciones');
}finally{await env.cleanup()}
})().catch(err=>{console.error(err);process.exitCode=1})
