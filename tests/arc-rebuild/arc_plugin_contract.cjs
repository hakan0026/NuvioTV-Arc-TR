// Synthetic JS API contract only: Node VM, no real extension or network.
const vm = require('node:vm');
const assert = require('node:assert/strict');
const context=vm.createContext(Object.create(null),{codeGeneration:{strings:false,wasm:false}});
const result=new vm.Script(`
  async function getStreams(tmdbId, mediaType, season, episode) {
    if (tmdbId !== '40075' || mediaType !== 'series' || season !== 2 || episode !== 1) return [];
    return [{title:'synthetic fixture',url:'https://example.invalid/fixture.mp4',language:'tr'}];
  }
  (async () => {
    const rows=await getStreams('40075','series',2,1);
    const wrong=await getStreams('40075','series',1,1);
    return JSON.stringify({rows,wrong,network:typeof fetch,host:typeof require});
  })()
`).runInContext(context,{timeout:1000});
result.then(raw=>{
 const r=JSON.parse(raw);
 assert.equal(r.network,'undefined'); assert.equal(r.host,'undefined');
 assert.equal(r.rows.length,1); assert.equal(r.rows[0].title,'synthetic fixture');
 assert.equal(r.rows[0].language,'tr'); assert.equal(r.wrong.length,0);
 console.log('Synthetic JS contract: PASS (Node VM, not Android QuickJS)');
}).catch(e=>{console.error('Synthetic JS contract: FAIL');process.exitCode=1;});
