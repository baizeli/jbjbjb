// Static inventory only: matching names/IDs are evidence, not proof of behavior.
const fs = require('node:fs');
const path = require('node:path');
const cp = require('node:child_process');
const root = path.resolve(__dirname, '../../..');
const out = path.join(root, 'neo/docs/audit');
fs.mkdirSync(out, { recursive: true });
const repos = { old: 'old/src', main: 'neo/src', lib: 'neo/src-lib' };
const read = p => fs.readFileSync(path.join(root, p), 'utf8');
function walk(dir) {
  if (!fs.existsSync(path.join(root, dir))) return [];
  return fs.readdirSync(path.join(root, dir), { withFileTypes: true }).flatMap(e => {
    const p = `${dir}/${e.name}`;
    return e.isDirectory() ? walk(p) : [p];
  });
}
const source = Object.fromEntries(Object.entries(repos).map(([k,p]) => [k,walk(`${p}/main`).filter(f=> /\.(java|kt)$/.test(f))]));
const strip = s => s.replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '');
const norm = f => path.basename(f).replace(/\.java$|\.kt$|Mixin|Accessor/g, '').toLowerCase();
function csv(name, rows, cols) {
  fs.writeFileSync(path.join(out, name), '\ufeff'+[cols,...rows.map(r=>cols.map(c=>r[c]??''))].map(r=>r.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n'));
}
const codeRows = source.old.map(old => {
  const matches = ['main','lib'].flatMap(repo=>source[repo].filter(n=>norm(n)===norm(old)).map(n=>({repo,file:n})));
  return { old, status:matches.length?'same-name-candidate':'unmatched-review', destinations:matches.map(m=>m.file).join('; ') };
});
csv('source-candidates.csv', codeRows, ['old','status','destinations']);
function spells(repo, registry) {
  const registered = [...strip(read(registry)).matchAll(/(?:registerSpell|register)\(new\s+(\w+)\(/g)].map(m=>m[1]);
  return registered.map(cls=> {
    const file = source[repo].find(f=>path.basename(f)===`${cls}.java`);
    if (!file) throw new Error(`Missing registered spell source: ${cls}`);
    const text=strip(read(file));
    const id=text.match(/(?:spellId|SPELL_ID)\s*=\s*[^;]*?["']([a-z0-9_]+)["']/)?.[1] || text.match(/Genesis\.(?:id|rl)\("([a-z0-9_]+)"\)/)?.[1];
    if (!id) throw new Error(`Cannot extract spell ID: ${file}`);
    return {cls,file,id,school:file.split('/').at(-2)};
  });
}
const oldSpells=spells('old','old/src/main/java/miku/united_as_one/genesis/registries/item/CreativeTabRegistry.java');
const mainSpells=spells('main','neo/src/main/java/miku/united_as_one/genesis/registries/SpellRegistry.java');
const spellRows=oldSpells.map(s=>({...s,status:mainSpells.some(n=>n.id===s.id)?'registered-in-new':'not-registered-in-new',destination:mainSpells.find(n=>n.id===s.id)?.file}));
csv('spells.csv',spellRows,['id','school','status','cls','file','destination']);
// Registry literals on active declarations; factories producing variants require manual review.
const registrySpecs={
  items:['old/src/main/java/miku/united_as_one/genesis/registries/item/ItemRegistry.java','neo/src/main/java/miku/united_as_one/genesis/registries/ItemRegistry.java',/\b(?:item|epic|epic16|simple|noModel|rare|common|uncommon|material|armor|chaosArmor|sword|axe|pickaxe|shovel|hoe|bow|runePlus|runePlusNoModel|spellBook|tool|weapon|curio|ink)\s*\(\s*"([a-z0-9_]+)"/g],
  blocks:['old/src/main/java/miku/united_as_one/genesis/registries/block/BlockRegistry.java','neo/src/main/java/miku/united_as_one/genesis/registries/BlockRegistry.java',/\b(?:block|crystalBlock|ore|buildStone|buildLog|buildPlanks|buildDirt|buildSimple)\s*\(\s*"([a-z0-9_]+)"/g],
  effects:['old/src/main/java/miku/united_as_one/genesis/registries/effect/EffectRegistry.java','neo/src/main/java/miku/united_as_one/genesis/registries/EffectRegistry.java',/\.register\s*\(\s*"([a-z0-9_]+)"/g],
  entities:['old/src/main/java/miku/united_as_one/genesis/registries/entity/EntityRegistry.java','neo/src/main/java/miku/united_as_one/genesis/registries/EntityRegistry.java',/\b(?:register|fastMisc|misc|entity)\s*\(\s*"([a-z0-9_]+)"/g],
};
const registries={};
for (const [kind,[oldFile,newFile,re]] of Object.entries(registrySpecs)) {
  const extract=f=>[...new Set([...strip(read(f)).matchAll(re)].map(m=>m[1]).concat(kind==='items'?[...strip(read(f)).matchAll(/\bupgradeOrb\s*\(\s*"([a-z0-9_]+)"/g)].map(m=>m[1]):[]))].sort();
  const a=extract(oldFile),b=extract(newFile);
  registries[kind]={old:a.length,new:b.length,missing:a.filter(id=>!b.includes(id)),added:b.filter(id=>!a.includes(id)),oldFile,newFile};
}
// Merge main/generated paths and normalize only the mod namespace directory.
function resources(repo) {
  return [...new Set(['main/resources','generated/resources'].flatMap(d=>walk(`${repos[repo]}/${d}`).map(f=>f.split('/resources/')[1])).map(f=>f.replace(/^(assets|data)\/(genesis_magic|genius_genesis|genesis_api)\//,'$1/<mod>/')))];
}
const oldRes=resources('old'),newRes=new Set([...resources('main'),...resources('lib')]);
const resourceRows=oldRes.filter(p=>!newRes.has(p)).map(p=>({path:p,status:'missing-path-review'}));
csv('resource-paths-missing.csv',resourceRows,['path','status']);
const summary={
  revisions:{
    old:{repository:'old',commit:cp.execFileSync('git',['-C',path.join(root,'old'),'rev-parse','HEAD'],{encoding:'utf8'}).trim()},
    main:{directory:repos.main,upstreamBase:'24676fa951b9ab271c0315f4b26010df5a0e2132'},
    lib:{directory:repos.lib,upstreamBase:'b4ad3d25a1d614f7619fad6ec033e3bfc8c9ee3d'}
  },
  sources:Object.fromEntries(Object.entries(source).map(([k,v])=>[k,v.length])),
  unmatchedSources:codeRows.filter(r=>r.status==='unmatched-review').length,
  spells:{old:oldSpells.length,new:mainSpells.length,missing:spellRows.filter(s=>s.status==='not-registered-in-new'),added:mainSpells.filter(n=>!oldSpells.some(s=>s.id===n.id))},
  registries,
  resources:{old:oldRes.length,new:newRes.size,missingPaths:resourceRows.length},
  limitations:['Source matching uses normalized file names, not semantic equivalence.','Registry inventory covers literal factory calls only; generated variants and aliases need manual review.','Resource comparison normalizes namespace directories; absent paths can be intentional replacements.','A matching spell path does not establish old-save compatibility after the mod ID change.']
};
fs.writeFileSync(path.join(out,'summary.json'),JSON.stringify(summary,null,2));
console.log(JSON.stringify(summary,null,2));
