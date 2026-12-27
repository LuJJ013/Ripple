import { createHash } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync, readdirSync } from 'node:fs'
import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

process.chdir(fileURLToPath(new URL('.', import.meta.url)))

function digest(files) {
  const hash = createHash('sha256').update(process.version)
  for (const file of files) hash.update(file).update(readFileSync(file))
  return hash.digest('hex')
}
function sources(dir) {
  return readdirSync(dir, {recursive:true,withFileTypes:true})
    .filter(item => item.isFile()).map(item => item.parentPath + '/' + item.name).sort()
}

function buildUi() {
  const packages = ['package.json', 'package-lock.json']
  const deps = digest(packages)
  const stamp = 'node_modules/.whatif-deps'
  const windows=process.platform==='win32'
  const npm=windows?'npm.cmd':'npm'
  const vite='node_modules/.bin/'+(windows?'vite.cmd':'vite')
  const options = {stdio:'inherit',shell:true}
  if (!existsSync(stamp) || readFileSync(stamp,'utf8') !== deps || !existsSync(vite)) {
    execFileSync(npm+' ci --no-audit --no-fund', options)
    writeFileSync(stamp,deps)
  }
  const build = digest([...packages, 'index.html','tsconfig.json','vite.config.ts', ...sources('src'), ...sources('public')])
  if (process.argv.includes('--force') || !existsSync('dist/index.html') || !existsSync('.build-hash') || readFileSync('.build-hash','utf8') !== build) {
    execFileSync(npm+' run build', options)
    writeFileSync('.build-hash',build)
  } else console.log('Vue build is up to date.')
}

try {
  buildUi()
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
}
