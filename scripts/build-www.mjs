// Copia a versão web (index.html + vendor + ícones) para www/, que vai dentro do app Android.
import {cpSync,rmSync,mkdirSync,readFileSync,writeFileSync} from 'node:fs';
rmSync('www',{recursive:true,force:true});mkdirSync('www');
for(const f of ['index.html','manifest.webmanifest','vendor','icons'])cpSync(f,'www/'+f,{recursive:true});
const v='1.'+(process.env.GITHUB_RUN_NUMBER||'dev');
writeFileSync('www/index.html',readFileSync('www/index.html','utf8').replace("'__TV_VERSION__'",`'${v}'`));
console.log('www/ pronto · versão '+v);
