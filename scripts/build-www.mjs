// Copia a versão web (index.html + vendor + ícones) para www/, que vai dentro do app Android.
import {cpSync,rmSync,mkdirSync} from 'node:fs';
rmSync('www',{recursive:true,force:true});mkdirSync('www');
for(const f of ['index.html','manifest.webmanifest','vendor','icons'])cpSync(f,'www/'+f,{recursive:true});
console.log('www/ pronto');
