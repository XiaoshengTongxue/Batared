// Deterministically lower modern syntax for WebViews which can execute ES2017.
// Use the exact package version from tools/package-lock.json. No runtime polyfills
// or protection changes; the result is the normal existing packer's source input.
const ts=require(process.env.TYPESCRIPT_DIR||'typescript');
if(ts.version!=='5.8.3')throw new Error('Expected TypeScript 5.8.3, got '+ts.version);
module.exports=function transpile(source){
 const result=ts.transpileModule(source,{fileName:'official-data.source.js',compilerOptions:{
  target:ts.ScriptTarget.ES2017,module:ts.ModuleKind.None,allowJs:true,removeComments:false,
  sourceMap:false,inlineSourceMap:false,newLine:ts.NewLineKind.LineFeed
 },reportDiagnostics:true});
 const errors=(result.diagnostics||[]).filter(d=>d.category===ts.DiagnosticCategory.Error);
 if(errors.length)throw new Error(ts.formatDiagnosticsWithColorAndContext(errors,{
  getCurrentDirectory:()=>process.cwd(),getCanonicalFileName:f=>f,getNewLine:()=> '\n'
 }));
 return result.outputText;
};
