import {readFileSync,writeFileSync,existsSync} from 'node:fs';
import {readdirSync,statSync,copyFileSync,mkdirSync as mk} from 'node:fs';
import {join,dirname} from 'node:path';
// Ajusta o projeto Android gerado pelo Capacitor: permissões de GPS em segundo plano, versão e assinatura.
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

// 3) notificação ao vivo na tela bloqueada: plugin nativo TrackNotify + ícone da barra de status
const findMain=d=>{for(const f of readdirSync(d)){const q=join(d,f);if(statSync(q).isDirectory()){const r=findMain(q);if(r)return r}else if(f==='MainActivity.java')return q}return null};
const mainPath=findMain('android/app/src/main/java');if(!mainPath)throw new Error('MainActivity.java não encontrado');
const pkg=(readFileSync(mainPath,'utf8').match(/package\s+([\w.]+);/)||[])[1];if(!pkg)throw new Error('pacote não encontrado');
let plugin=readFileSync('native/TrackNotifyPlugin.java','utf8').replace(/^package\s+[\w.]+;/m,`package ${pkg};`);
writeFileSync(join(dirname(mainPath),'TrackNotifyPlugin.java'),plugin);
writeFileSync(mainPath,`package ${pkg};

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(TrackNotifyPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
`);
mk('android/app/src/main/res/drawable',{recursive:true});
copyFileSync('native/ic_stat_trackvibe.xml','android/app/src/main/res/drawable/ic_stat_trackvibe.xml');
const sp='android/app/src/main/res/values/strings.xml';let st=readFileSync(sp,'utf8');
if(!st.includes('capacitor_background_geolocation_notification_icon'))st=st.replace('</resources>','    <string name="capacitor_background_geolocation_notification_icon">drawable/ic_stat_trackvibe</string>\n    <string name="capacitor_background_geolocation_notification_channel_name">Percurso em andamento</string>\n</resources>');
writeFileSync(sp,st);
console.log('notificação ao vivo: plugin TrackNotify registrado em '+pkg);
console.log('android ajustado · versão 1.'+run);
