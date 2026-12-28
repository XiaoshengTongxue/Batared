// Reuse the existing DOM fixture suite on the exact transpiled build input without
// altering any checked-in modern sources. Child process replaces only the one
// adapter read; this is a test-only hook, never packaged or called by the app.
const fs=require('fs'),path=require('path'),cp=require('child_process');
const adapter=path.resolve(__dirname,'official-data.source.js');
if(process.env.BATARED_TEST_COMPILED==='1') {
 const output=require('./transpile-legacy.cjs')(fs.readFileSync(adapter,'utf8'));
 const original=fs.readFileSync;
 fs.readFileSync=function(file,options){
  if(typeof file==='string'&&path.resolve(file)===adapter) {
   return typeof options==='string'||(options&&options.encoding)?output:Buffer.from(output,'utf8');
  }
  return original.apply(this,arguments);
 };
} else {
 const fixtures=['test-adapter.cjs','test-chat.cjs','test-chat-nav-282.cjs',
  'test-discovery.cjs','test-filters.cjs','test-profile.cjs','test-sections.cjs',
  'test-relations.cjs','test-reply-276.cjs','test-reply-277.cjs','test-official-reply-278.cjs'];
 for(const name of fixtures) {
  console.log('ES2017 fixture: '+name);
  cp.execFileSync(process.execPath,['--require',__filename,path.join(__dirname,name)],{
   stdio:'inherit',env:{...process.env,BATARED_TEST_COMPILED:'1'}
  });
 }
 console.log('PASS '+fixtures.length+' existing fixture suites against transpiled adapter');
}
