import DOMPurify from 'dompurify'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import { marked } from 'marked'
import { resolveUploadUrl } from '@/utils/upload'

hljs.registerLanguage('javascript', javascript)

const SANITIZE_OPTIONS = {
  USE_PROFILES: { html: true },
  FORBID_TAGS: ['script', 'iframe', 'object', 'embed'],
  FORBID_ATTR: ['onerror', 'onclick'],
  ALLOW_UNKNOWN_PROTOCOLS: false
}

const URI_ATTRIBUTES = new Set(['href', 'src', 'xlink:href'])
const URI_SCHEME = /^\s*([a-z][a-z0-9+.-]*):/i
const renderer = new marked.Renderer()

renderer.code = ({ text, lang }) => {
  const language = lang?.match(/^[a-z0-9_-]+/i)?.[0]
  const highlighted = language && hljs.getLanguage(language)
    ? hljs.highlight(text, { language }).value
    : hljs.highlightAuto(text).value
  const languageClass = language ? ` language-${language}` : ''
  return `<pre><code class="hljs${languageClass}">${highlighted}</code></pre>\n`
}

DOMPurify.addHook('uponSanitizeAttribute', (_node, data) => {
  if (/^on/i.test(data.attrName)) {
    data.keepAttr = false
    return
  }

  if (URI_ATTRIBUTES.has(data.attrName.toLowerCase())) {
    if (data.attrName.toLowerCase() === 'src') {
      data.attrValue = resolveUploadUrl(data.attrValue)
    }
    const scheme = data.attrValue.match(URI_SCHEME)?.[1]?.toLowerCase()
    if (scheme && scheme !== 'http' && scheme !== 'https') {
      data.keepAttr = false
    }
  }
})

/**
 * Render stored Markdown as sanitized HTML suitable for Vue v-html.
 * Raw content remains unchanged in the database.
 */
export function renderMarkdown(markdown) {
  const html = marked.parse(String(markdown ?? ''), {
    gfm: true,
    renderer
  })
  return DOMPurify.sanitize(html, SANITIZE_OPTIONS)
}
