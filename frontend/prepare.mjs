import { createHash } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync, readdirSync } from 'node:fs'
import { execFileSync } from 'node:child_process'
import { connect } from 'node:net'
import { fileURLToPath } from 'node:url'

process.chdir(fileURLToPath(new URL('.', import.meta.url)))

function mysqlReady() {
  return new Promise(resolve => {
    const socket = connect(3306, '127.0.0.1')
    function done(ok) { socket.destroy(); resolve(ok) }
    socket.once('connect', () => done(true))
    socket.once('error', () => done(false))
    socket.setTimeout(1200, () => done(false))
  })
}

async function ensureMysql() {
  if (process.env.DB_URL || await mysqlReady()) return
  const service = process.env.MYSQL_SERVICE || 'MySQL80'
  console.log('Starting Windows service ' + service)
  try {
    execFileSync('net.exe', ['start', service], { stdio: 'inherit' })
  } catch {
    if (!await mysqlReady()) throw new Error('Start MySQL manually in Services or set DB_URL for another database.')
  }
  for (let i=0; i<20; i++) {
    if (await mysqlReady()) return
    await new Promise(resolve => setTimeout(resolve, 500))
  }
  throw new Error('MySQL is not listening on localhost:3306.')
}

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
  const stamp = 'node_modules/.assistant-deps'
  const options = {stdio:'inherit',shell:true}
  if (!existsSync(stamp) || readFileSync(stamp,'utf8') !== deps || !existsSync('node_modules/.bin/vite.cmd')) {
    execFileSync('npm.cmd ci --no-audit --no-fund', options)
    writeFileSync(stamp,deps)
  }
  const build = digest([...packages, 'index.html','tsconfig.json','vite.config.ts', ...sources('src'), ...sources('public')])
  if (!existsSync('dist/index.html') || !existsSync('.build-hash') || readFileSync('.build-hash','utf8') !== build) {
    execFileSync('npm.cmd run build', options)
    writeFileSync('.build-hash',build)
  } else console.log('Vue build is up to date.')
}

try {
  await ensureMysql()
  buildUi()
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
}
