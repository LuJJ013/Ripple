import {execFileSync} from 'node:child_process'
import {cpSync,copyFileSync,existsSync,mkdirSync,mkdtempSync,readFileSync,writeFileSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {fileURLToPath} from 'node:url'
import {join,relative,resolve} from 'node:path'

process.chdir(fileURLToPath(new URL('../',import.meta.url)))
const version=readFileSync('pom.xml','utf8').match(/<artifactId>whatif<\/artifactId>\s*<version>([0-9.]+)<\/version>/)?.[1]
if(!version) throw new Error('Expected a numbered version in pom.xml')
const name='WhatIf-'+version
const run=(file,args,extra={})=>execFileSync(file,args,{stdio:'inherit',...extra})
run(process.execPath,['frontend/prepare.mjs','--force'])

// Maven 在全新的目录中运行，避免旧项目遗留的 class、静态文件或本地配置混入。
mkdirSync('target',{recursive:true})
const stage=mkdtempSync('target/package-')
for(const item of ['pom.xml','src/main/java','src/test/java','src/main/resources/application.yml','frontend/dist']){
  cpSync(item,join(stage,item),{recursive:true})
}
const args=['-B','-f',join(stage,'pom.xml'),'package']
if(process.platform==='win32') run('cmd.exe',['/d','/c','mvnw.cmd',...args])
else run('sh',['mvnw',...args])

const portable=join(stage,name)
cpSync('scripts/portable',portable,{recursive:true})
const jar=join(stage,'target','whatif-'+version+'.jar')
if(!existsSync(jar)) throw new Error('Missing Spring Boot jar')
copyFileSync(jar,join(portable,'whatif.jar'))
const zip=resolve('target',name+'.zip')
run('jar',['--create','--no-manifest','--file',zip,'--no-compress','-C',stage,name])
const digest=createHash('sha256').update(readFileSync(zip)).digest('hex')
writeFileSync(zip+'.sha256',digest+'  '+name+'.zip\n')
console.log(relative('.',zip),digest)
