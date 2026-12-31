import {generateKeyPairSync,createPrivateKey,createPublicKey,randomBytes} from 'node:crypto';
import {existsSync,readFileSync,writeFileSync,mkdirSync} from 'node:fs';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
export const data=join(process.env.LOCALAPPDATA,'ExampleAdmin');
mkdirSync(data,{recursive:true});
const keyFile=join(data,'signing.pem'),codeFile=join(data,'admin-code.txt');
if(!existsSync(keyFile)){
 const pair=generateKeyPairSync('ed25519');
 writeFileSync(keyFile,pair.privateKey.export({type:'pkcs8',format:'pem'}),{flag:'wx',mode:0o600});
}
if(!existsSync(codeFile))writeFileSync(codeFile,randomBytes(24).toString('base64url'),{flag:'wx',mode:0o600});
export const key=createPrivateKey(readFileSync(keyFile));
export const code=readFileSync(codeFile,'utf8').trim();
export const pub=createPublicKey(key).export({format:'der',type:'spki'}).subarray(-32).toString('hex');
if(process.argv[2]==='--init'){
 writeFileSync(fileURLToPath(new URL('../launcher/public-key.txt',import.meta.url)),pub);
 console.log('Ключ проверки записан. Пересоберите лаунчер.');
}
