// Ajusta o projeto Android gerado pelo Capacitor: permissões de GPS em segundo plano, versão e assinatura.
import {readFileSync,writeFileSync,existsSync} from 'node:fs';
const run=process.env.GITHUB_RUN_NUMBER||'1';
// 1) permissões
const mf='android/app/src/main/AndroidManifest.xml';let m=readFileSync(mf,'utf8');
const perms=['ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION','FOREGROUND_SERVICE','FOREGROUND_SERVICE_LOCATION','POST_NOTIFICATIONS','WAKE_LOCK','VIBRATE'];
const add=perms.filter(p=>!m.includes(`android.permission.${p}"`)).map(p=>`    <uses-permission android:name="android.permission.${p}" />`).join('\n');
if(add)m=m.replace(/<application/,add+'\n\n    <application');
writeFileSync(mf,m);
// 2) versão + assinatura fixa (permite atualizar o app sem desinstalar)
const g='android/app/build.gradle';if(!existsSync(g))throw new Error('build.gradle não encontrado');
let b=readFileSync(g,'utf8');
b=b.replace(/versionCode\s+\d+/,`versionCode ${run}`).replace(/versionName\s+"[^"]*"/,`versionName "1.${run}"`);
// a chave fica num secret do GitHub (TRACKVIBE_KEYSTORE_B64 / TRACKVIBE_KEYSTORE_PASSWORD), nunca no repositório
if(process.env.KS_FILE&&existsSync(process.env.KS_FILE)&&!b.includes('signingConfigs')){
  b=b.replace(/buildTypes\s*\{/,`signingConfigs {
        release {
            storeFile file(System.getenv("KS_FILE"))
            storePassword System.getenv("KS_PASS")
            keyAlias "trackvibe"
            keyPassword System.getenv("KS_PASS")
        }
    }
    buildTypes {`);
  b=b.replace(/release\s*\{(\s*)minifyEnabled/,'release {$1signingConfig signingConfigs.release$1minifyEnabled');
  if(!b.includes('signingConfig signingConfigs.release'))throw new Error('não consegui configurar a assinatura');
  console.log('assinatura: chave do secret');
}else console.log('assinatura: sem secret, gerando APK de depuração');
writeFileSync(g,b);
console.log('android ajustado · versão 1.'+run);
