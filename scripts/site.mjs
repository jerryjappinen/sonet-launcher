#!/usr/bin/env node
/*
 * Previews the GitHub Pages site on this computer, without Ruby or Jekyll.
 *
 *   node scripts/site.mjs [port]
 *
 * Open pages reload when a file in WATCHED is saved. This only does the parts of Jekyll and Markdown
 * that the site uses: see docs/DEVELOPING.md.
 */
import { watchFile } from 'node:fs'
import { createServer } from 'node:http'
import { readFile } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = fileURLToPath(new URL('..', import.meta.url))
const DOCS = join(ROOT, 'docs')
// The site is in a folder on GitHub Pages too, so links that only work at the top break here as well.
const BASE = '/sonet-launcher'
const PORT = Number(process.argv[2] ?? 4000)

// Open pages reload when one of these is saved.
const WATCHED = [
  'README.md',
  'PRIVACY.md',
  'docs/index.html',
  'docs/_config.yml',
  'docs/site/layouts/page.html',
  'docs/site/reel.js',
  'docs/site/style.css',
]

const TYPES = {
  '.css': 'text/css', '.gif': 'image/gif', '.html': 'text/html', '.ico': 'image/x-icon',
  '.jpg': 'image/jpeg', '.js': 'text/javascript', '.png': 'image/png', '.svg': 'image/svg+xml',
  '.webp': 'image/webp', '.woff2': 'font/woff2',
}

const read = (...path) => readFile(join(...path), 'utf8')

// The same changes as in .github/workflows/pages.yml.
const PAGES = {
  '/guide/': async () => (await read(ROOT, 'README.md'))
    .replace(/^# .*/, '# Guide')
    .replaceAll('src="docs/', 'src="../')
    .replaceAll('](LICENSE)', '](https://github.com/jerryjappinen/sonet-launcher/blob/main/LICENSE)'),
  '/privacy/': () => read(ROOT, 'PRIVACY.md'),
}

/** The home page is HTML already. Jekyll takes the lines at its start off. */
const HOME = async () => (await read(DOCS, 'index.html')).replace(/^---\n---\n/, '')

/** The title and the excluded files in _config.yml. */
async function readConfig() {
  const yaml = await read(DOCS, '_config.yml')
  const list = yaml.match(/^exclude:\n((?:[ \t]+.*\n?|#.*\n?)*)/m)?.[1] ?? ''
  return {
    title: yaml.match(/^title: *(.+)$/m)?.[1].trim(),
    exclude: [...list.matchAll(/^ *- *(.+)$/gm)].map(match => match[1].trim()),
  }
}

// Markdown

const escape = text => text
  .replace(/&(?!#?\w+;)/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

function inline(text) {
  // Code and HTML are put aside, so that nothing in them is taken for Markdown.
  const kept = []
  const keep = html => `\0${kept.push(html) - 1}\0`
  return text
    .replace(/(`+)(.+?)\1/gs, (_, ticks, code) => keep(`<code>${escape(code.trim())}</code>`))
    .replace(/<(https?:[^>\s]+)>/g, (_, url) => keep(`<a href="${url}">${url}</a>`))
    .replace(/<\/?[a-z][^>]*>|<!--.*?-->/gis, keep)
    .replace(/!\[([^\]]*)\]\(([^)\s]+)\)/g, (_, alt, url) => keep(`<img src="${url}" alt="${alt}">`))
    .replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, (_, label, url) => `${keep(`<a href="${url}">`)}${label}${keep('</a>')}`)
    .replace(/&(?!#?\w+;)/g, '&amp;').replace(/</g, '&lt;')
    .replace(/\*\*(.+?)\*\*/gs, '<strong>$1</strong>')
    .replace(/\*(.+?)\*/gs, '<em>$1</em>')
    .replace(/(?: {2,}|\\)\n/g, '<br>\n')
    .replace(/\0(\d+)\0/g, (_, index) => kept[index])
}

function markdown(source) {
  const lines = source.replace(/\r/g, '').split('\n')
  const html = []
  const heading = /^(#{1,6}) +(.+?) *#*$/
  const item = /^ {0,3}([-*+]|\d+\.) +/
  const fence = /^```/
  const block = line => !line.trim() || heading.test(line) || fence.test(line) || /^>/.test(line)
  while (lines.length) {
    const line = lines[0]
    if (!line.trim()) {
      lines.shift()
    } else if (fence.test(line)) {
      lines.shift()
      const code = []
      while (lines.length && !fence.test(lines[0])) code.push(lines.shift())
      lines.shift()
      html.push(`<pre><code>${escape(code.join('\n'))}\n</code></pre>`)
    } else if (heading.test(line)) {
      const [, marks, text] = lines.shift().match(heading)
      const id = text.toLowerCase().replace(/[^\p{L}\p{N}\s_-]/gu, '').replace(/\s/g, '-')
      html.push(`<h${marks.length} id="${id}">${inline(text)}</h${marks.length}>`)
    } else if (/^(-{3,}|\*{3,})$/.test(line.trim())) {
      lines.shift()
      html.push('<hr>')
    } else if (/^>/.test(line)) {
      const quote = []
      while (lines.length && /^>/.test(lines[0])) quote.push(lines.shift().replace(/^> ?/, ''))
      html.push(`<blockquote>\n${markdown(quote.join('\n'))}\n</blockquote>`)
    } else if (item.test(line)) {
      const tag = /^\s*\d/.test(line) ? 'ol' : 'ul'
      const sameList = tag === 'ol' ? /^ {0,3}\d+\. +/ : /^ {0,3}[-*+] +/
      const items = []
      while (lines.length) {
        // Items can have empty lines between them.
        if (!lines[0].trim() && sameList.test(lines[1] ?? '')) lines.shift()
        if (sameList.test(lines[0])) items.push(lines.shift().replace(sameList, ''))
        else if (!block(lines[0]) && !item.test(lines[0])) items[items.length - 1] += `\n${lines.shift().trim()}`
        else break
      }
      html.push(`<${tag}>\n${items.map(text => `<li>${inline(text)}</li>`).join('\n')}\n</${tag}>`)
    } else {
      const text = [lines.shift()]
      while (lines.length && !block(lines[0]) && !item.test(lines[0])) text.push(lines.shift())
      const isBlock = /^<(?!(a|img|code|em|strong|br|span|kbd|https?:)\b)[a-z!/]/i.test(text[0])
      html.push(isBlock ? text.join('\n') : `<p>${inline(text.join('\n'))}</p>`)
    }
  }
  return html.join('\n\n')
}

// Templates

/** A value such as 'text' or page.title, with filters. */
function value(expression, data) {
  const [name, ...filters] = expression.split('|').map(part => part.trim())
  const text = name.match(/^(['"])(.*)\1$/)
  if (!text && !/^\w+(\.\w+)*$/.test(name)) throw new Error(`Can't read "${expression}"`)
  const start = text ? text[2] : name.split('.').reduce((from, key) => from?.[key], data)
  return filters.reduce((result, filter) => {
    if (filter === 'relative_url') return BASE + result
    throw new Error(`The preview doesn't know the filter "${filter}"`)
  }, start)
}

function isTrue(condition, data) {
  // As in Liquid, where the last "and" or "or" is worked out first.
  const [, first, operator, rest] = condition.match(/^(.+?)\s+(and|or)\s+(.+)$/s) ?? []
  if (operator === 'and') return isTrue(first, data) && isTrue(rest, data)
  if (operator === 'or') return isTrue(first, data) || isTrue(rest, data)
  const [left, comparison, right] = condition.split(/\s*(==|!=)\s*/)
  if (!comparison) return ![undefined, null, false].includes(value(left, data))
  return (value(left, data) === value(right, data)) === (comparison === '==')
}

function template(source, data) {
  const shown = [true]
  const taken = []
  return source.split(/(\{%.*?%\}|\{\{.*?\}\})/s).map(part => {
    const showing = shown.every(Boolean)
    if (part.startsWith('{{')) return showing ? value(part.slice(2, -2).trim(), data) ?? '' : ''
    if (!part.startsWith('{%')) return showing ? part : ''
    const tag = part.replace(/^\{%-?\s*|\s*-?%\}$/g, '')
    if (tag.startsWith('if ')) {
      const result = showing && isTrue(tag.slice(3).trim(), data)
      shown.push(result)
      taken.push(result)
    } else if (tag === 'else' && taken.length) {
      shown[shown.length - 1] = !taken.at(-1)
    } else if (tag === 'endif' && taken.length) {
      shown.pop()
      taken.pop()
    } else {
      throw new Error(`The preview doesn't know the tag "${part}"`)
    }
    return ''
  }).join('')
}

async function page(url) {
  const source = url === '/' ? await HOME() : await PAGES[url]()
  const { title } = await readConfig()
  return template(await read(DOCS, 'site/layouts/page.html'), {
    site: { title },
    // GitHub Pages takes the title from a heading at the start.
    page: { url, title: source.match(/^\s*#{1,3} +(.+)/)?.[1] },
    content: url === '/' ? source : markdown(source),
  })
}

// Live reload: pages keep a connection open, and reload when they hear something.

const RELOAD_PATH = '/live-reload'
const RELOAD_SCRIPT = `<script>new EventSource('${RELOAD_PATH}').onmessage = () => location.reload()</script>`
const openPages = new Set()

function keepOpen(response) {
  response.writeHead(200, { 'Content-Type': 'text/event-stream', 'Cache-Control': 'no-store' }).flushHeaders()
  openPages.add(response)
  response.on('close', () => openPages.delete(response))
}

function watch() {
  for (const file of WATCHED) {
    // Checks the file's time, which also works with editors that replace the file when saving.
    watchFile(join(ROOT, file), { interval: 300 }, (now, before) => {
      if (now.mtimeMs === before.mtimeMs) return
      console.log(`${file} changed`)
      openPages.forEach(response => response.write('data: reload\n\n'))
    })
  }
}

// Server

async function respond(path) {
  if (path === '/' || path === BASE) return [302, { Location: `${BASE}/` }]
  const url = path.startsWith(`${BASE}/`) ? normalize(path.slice(BASE.length)) : null
  if (url === '/' || (url && Object.hasOwn(PAGES, url))) return [200, { 'Content-Type': 'text/html; charset=utf-8' }, await page(url) + RELOAD_SCRIPT]
  const type = url && TYPES[extname(url)]
  const isPrivate = url?.split('/').some(part => /^[._]/.test(part)) || url?.startsWith('/site/layouts/')
  const { exclude } = await readConfig()
  if (type && !isPrivate && !exclude.some(name => url === `/${name}` || url.startsWith(`/${name}/`))) {
    const body = await readFile(join(DOCS, url)).catch(() => null)
    if (body) return [200, { 'Content-Type': type }, body]
  }
  return [404, { 'Content-Type': 'text/plain' }, 'Not on the site']
}

const server = createServer(async (request, response) => {
  if (request.url === RELOAD_PATH) return keepOpen(response)
  let result
  try {
    result = await respond(decodeURIComponent(new URL(request.url, 'http://localhost').pathname))
  } catch (error) {
    console.error(error.message)
    // Also reloads, once the mistake is fixed.
    result = [500, { 'Content-Type': 'text/html; charset=utf-8' }, `<pre>${escape(error.message)}</pre>${RELOAD_SCRIPT}`]
  }
  const [status, headers, body] = result
  response.writeHead(status, { ...headers, 'Cache-Control': 'no-store' }).end(body)
})
server.on('error', error => {
  console.error(error.code === 'EADDRINUSE'
    ? `Port ${PORT} is in use. Try another: node scripts/site.mjs ${PORT + 1}`
    : error.message)
  process.exit(1)
})
// Only this computer can open it.
server.listen(PORT, 'localhost', () => {
  watch()
  console.log(`http://localhost:${PORT}${BASE}/ (Ctrl+C to stop)`)
})
