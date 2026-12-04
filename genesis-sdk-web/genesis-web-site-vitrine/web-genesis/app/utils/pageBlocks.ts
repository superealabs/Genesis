/**
 * Éditeur de page sans code : conversion blocs <-> HTML.
 *
 * Ce fichier ne contient que la LOGIQUE. Toutes les DONNÉES sont dans config/editeur-blocs.json :
 * menu « + », valeurs de départ, préréglages, colonnes, composants, couleurs de boutons, limites,
 * liens autorisés, invite de commande, noms de classes / marqueurs / attributs du HTML, textes, icône.
 *
 * Ce qui reste ici, et pourquoi :
 *  - les TYPES de blocs (titre, paragraphe, code…) : chacun a son propre code de conversion ci-dessous,
 *    un nouveau type ne peut donc pas venir seulement du JSON (le JSON choisit ceux qui sont proposés) ;
 *  - la syntaxe du texte riche : **gras**  *italique*  `code`  [texte](lien) — c'est un format, pas une donnée.
 *
 * Forme du HTML produit (noms réels : config/editeur-blocs.json → html) :
 *  - bloc de code :  <div class="code-group" data-code-group> onglets, bouton Copier, <pre data-label="npm">… </div>
 *  - grille :        <!--grid:2--> <!--col--> …colonne 1… <!--col--> …colonne 2… <!--/grid-->
 *  - composant :     <!--component:TeamGrid/-->   ou   <!--component:X--> … <!--/component-->
 * Tout ce que l'éditeur ne sait pas représenter est gardé tel quel dans un bloc « HTML ».
 */

import config from '~/config/editeur-blocs.json'

// ─── Types ──────────────────────────────────────────────────────────────

/** Suffixe de la classe du bouton (btn-primary…) : config → stylesBoutons */
export type ButtonStyle = string
export interface PageButton { label: string; href: string; style: ButtonStyle; newTab: boolean }
/** Un onglet d'un bloc de code (label vide + un seul onglet = bloc de code simple, sans barre d'onglets) */
export interface CodeTab { label: string; code: string }
export type NbColonnes = number

export type Block =
  | { id: number; type: 'heading'; level: number; text: string; anchor: string }
  | { id: number; type: 'paragraph'; text: string; lead: boolean }
  | { id: number; type: 'list'; ordered: boolean; items: string[] }
  | { id: number; type: 'table'; header: boolean; rows: string[][] }
  | { id: number; type: 'buttons'; buttons: PageButton[] }
  | { id: number; type: 'image'; src: string; alt: string; caption: string }
  | { id: number; type: 'code'; tabs: CodeTab[]; actif: number }   // actif : onglet en cours d'édition (pas enregistré)
  | { id: number; type: 'component'; name: string; inner: string }
  | { id: number; type: 'grid'; cols: NbColonnes; columns: string[] }   // columns : HTML de chaque colonne
  | { id: number; type: 'html'; html: string }

export type BlockType = Block['type']

/** Types que ce fichier sait convertir (un type inconnu dans le JSON est ignoré) */
export const TYPES_BLOCS: BlockType[] = ['heading', 'paragraph', 'list', 'table', 'buttons', 'image', 'code', 'grid', 'component', 'html']

// ─── Configuration : config/editeur-blocs.json ──────────────────────────

export interface EntreeMenu { type: BlockType; label: string; hint: string; preset?: string }
export interface EditeurConfig {
  menu: EntreeMenu[]
  nouveau: Record<BlockType, Record<string, unknown>>
  presets: Record<string, Record<string, unknown>>
  colonnes: number[]
  composants: { nom: string; label: string }[]
  stylesBoutons: { value: ButtonStyle; label: string }[]
  limites: { colonnesMax: number; niveauxTitre: number[]; longueurAncre: number }
  styleBoutonParDefaut: ButtonStyle
  liens: { autorises: string[]; variableCharte: string; charteParDefaut: string }
  codeInvite: string
  html: {
    classes: Record<'introduction' | 'tableau' | 'rangeeBoutons' | 'bouton' | 'prefixeStyleBouton' | 'figure' | 'image'
      | 'code' | 'codeOnglets' | 'codeCopier' | 'codeInvite', string>
    marqueurs: Record<'grille' | 'colonne' | 'composant', string>
    attributs: Record<'blocCode' | 'copier' | 'nomOnglet' | 'texteCopie', string>
  }
  textes: Record<'ongletParDefaut' | 'copier' | 'copierAide' | 'copie' | 'confirmerColonnes' | 'questionLien' | 'envoiImpossible' | 'menuIgnore' | 'niveauTitre', string>
  libellesTitre: Record<string, string>
  iconeCopier: string
}
export const EDITEUR = config as unknown as EditeurConfig
const { classes: CL, marqueurs: MQ, attributs: AT } = EDITEUR.html

/** Texte de la config avec ses {variables} remplacées : texte('ongletParDefaut', { n: 2 }) → « Onglet 2 » */
export function texte(cle: keyof EditeurConfig['textes'], vars: Record<string, string | number> = {}) {
  return EDITEUR.textes[cle].replace(/\{(\w+)\}/g, (m, k: string) => (k in vars ? String(vars[k]) : m))
}

/** Entrées du menu « + » dont le type existe (avertit dans la console pour les autres) */
export const MENU_BLOCS: EntreeMenu[] = EDITEUR.menu.filter(e => {
  const ok = TYPES_BLOCS.includes(e.type) && (!e.preset || !!EDITEUR.presets[e.preset])
  if (!ok) console.warn(texte('menuIgnore', { type: e.type, preset: e.preset ? `, preset « ${e.preset} »` : '' }))
  return ok
})
export const NB_COLONNES: NbColonnes[] = EDITEUR.colonnes.filter(n => Number.isInteger(n) && n >= 1 && n <= EDITEUR.limites.colonnesMax)
export const COMPONENT_NAMES = EDITEUR.composants.map(c => c.nom)
export const STYLES_BOUTONS = EDITEUR.stylesBoutons
/** Niveaux de titre possibles (le premier = titre de la page, sans ancre) */
export const NIVEAUX_TITRE = EDITEUR.limites.niveauxTitre
/** Nom d'un niveau de titre dans la liste déroulante (config → libellesTitre) */
export const libelleTitre = (n: number) => EDITEUR.libellesTitre[String(n)] ?? texte('niveauTitre', { n })

/** Marqueurs de la grille et des composants, prêts pour les expressions régulières (PageRenderer s'en sert aussi) */
const echapRegex = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
export const MARQUEURS = {
  grille: MQ.grille, colonne: MQ.colonne, composant: MQ.composant,
  ouvreGrille: (n: number) => `<!--${MQ.grille}:${n}-->`,
  colonneHtml: `<!--${MQ.colonne}-->`,
  fermeGrille: `<!--/${MQ.grille}-->`,
  /** Grille ou composant dans le HTML d'une page (groupes : 1 nb colonnes, 2 contenu, 3 composant seul, 4 composant, 5 contenu) */
  regexPage: () => new RegExp(
    `<!--${echapRegex(MQ.grille)}:(\\d+)-->([\\s\\S]*?)<!--\\/${echapRegex(MQ.grille)}-->`
    + `|<!--${echapRegex(MQ.composant)}:(\\w+)\\/-->|<!--${echapRegex(MQ.composant)}:(\\w+)-->([\\s\\S]*?)<!--\\/${echapRegex(MQ.composant)}-->`, 'g')
}
/** Noms des classes et attributs du HTML (PageRenderer s'en sert pour les onglets et le bouton Copier) */
export const NOMS_HTML = { classes: CL, attributs: AT }

const copie = <T>(v: T): T => JSON.parse(JSON.stringify(v))

let seq = 0
export const nextId = () => ++seq

/** Nouveau bloc : valeurs de départ de « nouveau », puis celles du préréglage (« presets ») s'il y en a un */
export function newBlock(type: BlockType, preset?: string): Block {
  const b = { id: nextId(), type, ...copie(EDITEUR.nouveau[type] ?? {}), ...(preset ? copie(EDITEUR.presets[preset] ?? {}) : {}) } as Block
  if (b.type === 'grid') b.columns = Array.from({ length: b.cols }, (_, i) => b.columns?.[i] ?? '')
  if (b.type === 'code') b.actif = 0
  return b
}

// ─── Texte riche minimal ────────────────────────────────────────────────

const esc = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
const escAttr = (s: string) => esc(s).replace(/"/g, '&quot;')

/** Lien sûr : débuts autorisés (config → liens.autorises), sinon transformé en chemin du site */
export function safeHref(href: string) {
  const h = href.trim()
  return EDITEUR.liens.autorises.some(debut => h.toLowerCase().startsWith(debut.toLowerCase())) ? h : `/${h.replace(/^\.?\/*/, '')}`
}
const estExterne = (h: string) => /^https?:\/\//i.test(h)

export function inlineToHtml(text: string) {
  let s = esc(text)
  s = s.replace(/`([^`]+)`/g, '<code>$1</code>')
  s = s.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, (_m, label, href) => {
    const h = safeHref(href.replace(/&amp;/g, '&'))
    return `<a href="${escAttr(h)}"${estExterne(h) ? ' target="_blank" rel="noopener"' : ''}>${label}</a>`
  })
  s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  s = s.replace(/(^|[^*])\*([^*\s][^*]*)\*/g, '$1<em>$2</em>')
  return s.replace(/\n/g, '<br>')
}

/** Inverse de inlineToHtml, ou null si l'élément contient autre chose (gardé alors en HTML brut) */
function htmlToInline(el: Element): string | null {
  let out = ''
  for (const n of Array.from(el.childNodes)) {
    if (n.nodeType === Node.TEXT_NODE) { out += (n.textContent || '').replace(/\s+/g, ' '); continue }
    if (n.nodeType !== Node.ELEMENT_NODE) continue
    const c = n as Element
    const tag = c.tagName.toLowerCase()
    const inner = htmlToInline(c)
    if (inner === null) return null
    if (tag === 'strong' || tag === 'b') out += `**${inner}**`
    else if (tag === 'em' || tag === 'i') out += `*${inner}*`
    else if (tag === 'code') out += `\`${c.textContent}\``
    else if (tag === 'br') out += '\n'
    else if (tag === 'a' && !c.className) out += `[${inner}](${c.getAttribute('href') || ''})`
    else return null
  }
  return out
}

export function slugify(text: string) {
  return text.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')
    .replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '').slice(0, EDITEUR.limites.longueurAncre)
}

// ─── Blocs -> HTML ──────────────────────────────────────────────────────

/** Code échappé ; l'invite (config → codeInvite) en début de ligne est affichée en gris et n'est pas copiée */
const debutInvite = new RegExp(`^${echapRegex(EDITEUR.codeInvite)} `, 'gm')
const codeToHtml = (code: string) => esc(code).replace(debutInvite, () => `<span class="${CL.codeInvite}">${esc(EDITEUR.codeInvite)}</span> `)

function codeGroupHtml(tabs: CodeTab[]) {
  const liste = tabs.filter(t => t.code.trim() || t.label.trim())
  if (!liste.length) return ''
  const avecOnglets = liste.length > 1 || !!liste[0]!.label.trim()
  const barre = avecOnglets
    ? `  <div class="${CL.codeOnglets}" role="tablist">${liste.map((t, i) =>
        `<button type="button" role="tab" aria-selected="${i === 0}">${esc(t.label.trim() || texte('ongletParDefaut', { n: i + 1 }))}</button>`).join('')}</div>\n`
    : ''
  const copier = `  <button type="button" class="${CL.codeCopier}" ${AT.copier} ${AT.texteCopie}="${escAttr(texte('copie'))}" aria-label="${escAttr(texte('copierAide'))}" title="${escAttr(texte('copier'))}">${EDITEUR.iconeCopier}</button>\n`
  const blocs = liste.map((t, i) => `  <pre ${AT.nomOnglet}="${escAttr(t.label.trim())}"${i > 0 ? ' hidden' : ''}><code>${codeToHtml(t.code)}</code></pre>`).join('\n')
  return `<div class="${CL.code}" ${AT.blocCode}>\n${barre}${copier}${blocs}\n</div>`
}

function blockToHtml(b: Block): string {
  switch (b.type) {
    case 'heading': {
      const id = b.level === NIVEAUX_TITRE[0] ? '' : (b.anchor.trim() || slugify(b.text))
      return `<h${b.level}${id ? ` id="${escAttr(id)}"` : ''}>${inlineToHtml(b.text)}</h${b.level}>`
    }
    case 'paragraph':
      return `<p${b.lead ? ` class="${CL.introduction}"` : ''}>${inlineToHtml(b.text)}</p>`
    case 'list': {
      const tag = b.ordered ? 'ol' : 'ul'
      return `<${tag}>\n${b.items.filter(i => i.trim()).map(i => `  <li>${inlineToHtml(i)}</li>`).join('\n')}\n</${tag}>`
    }
    case 'table': {
      const [head, ...body] = b.header ? b.rows : [undefined, ...b.rows]
      const row = (cells: string[], tag: 'th' | 'td') => `<tr>${cells.map(c => `<${tag}>${inlineToHtml(c)}</${tag}>`).join('')}</tr>`
      return `<div class="${CL.tableau}"><table>\n${head ? `  <thead>${row(head, 'th')}</thead>\n` : ''}  <tbody>\n${body.map(r => `    ${row(r ?? [], 'td')}`).join('\n')}\n  </tbody>\n</table></div>`
    }
    case 'buttons':
      return `<p class="${CL.rangeeBoutons}">${b.buttons.filter(x => x.label.trim()).map(x =>
        `<a class="${CL.bouton} ${CL.prefixeStyleBouton}${x.style}" href="${escAttr(safeHref(x.href || '/'))}"${x.newTab ? ' target="_blank" rel="noopener"' : ''}>${esc(x.label)}</a>`
      ).join(' ')}</p>`
    case 'image':
      if (!b.src) return ''
      return b.caption
        ? `<figure class="${CL.figure}"><img src="${escAttr(b.src)}" alt="${escAttr(b.alt)}"><figcaption>${inlineToHtml(b.caption)}</figcaption></figure>`
        : `<img class="${CL.image}" src="${escAttr(b.src)}" alt="${escAttr(b.alt)}">`
    case 'code':
      return codeGroupHtml(b.tabs)
    case 'component':
      return b.inner.trim() ? `<!--${MQ.composant}:${b.name}-->${b.inner}<!--/${MQ.composant}-->` : `<!--${MQ.composant}:${b.name}/-->`
    case 'grid':
      return `${MARQUEURS.ouvreGrille(b.cols)}\n${b.columns.slice(0, b.cols).map(c => `${MARQUEURS.colonneHtml}\n${c.trim()}`).join('\n')}\n${MARQUEURS.fermeGrille}`
    case 'html':
      return b.html
  }
}

export function blocksToHtml(blocks: Block[]) {
  return blocks.map(blockToHtml).filter(Boolean).join('\n\n') + '\n'
}

// ─── HTML -> blocs ──────────────────────────────────────────────────────

const rawBlock = (html: string): Block => ({ id: nextId(), type: 'html', html: html.trim() })

const nodeHtml = (m: ChildNode) =>
  m.nodeType === Node.ELEMENT_NODE ? (m as Element).outerHTML : m.nodeType === Node.TEXT_NODE ? (m.textContent ?? '') : `<!--${m.textContent}-->`

function elementToBlock(el: Element): Block {
  const tag = el.tagName.toLowerCase()
  const raw = () => rawBlock(el.outerHTML)

  const titre = tag.match(/^h(\d)$/)
  if (titre && NIVEAUX_TITRE.includes(Number(titre[1]))) {
    const text = htmlToInline(el)
    if (text === null || el.attributes.length > (el.id ? 1 : 0)) return raw()
    const id = el.id && el.id !== slugify(text) ? el.id : ''
    return { id: nextId(), type: 'heading', level: Number(titre[1]), text: text.trim(), anchor: id }
  }

  if (tag === 'p') {
    const links = Array.from(el.children)
    if (el.classList.contains(CL.rangeeBoutons) || (links.length && links.every(a => a.matches(`a.${CL.bouton}`)) && !el.textContent!.replace(links.map(a => a.textContent).join(''), '').trim())) {
      return {
        id: nextId(), type: 'buttons',
        buttons: links.map(a => ({
          label: a.textContent!.trim(),
          href: a.getAttribute('href') || '/',
          style: STYLES_BOUTONS.map(x => x.value).find(s => a.classList.contains(`${CL.prefixeStyleBouton}${s}`)) || EDITEUR.styleBoutonParDefaut,
          newTab: a.getAttribute('target') === '_blank'
        }))
      }
    }
    const cls = el.getAttribute('class')
    const text = htmlToInline(el)
    if (text === null || (cls && cls !== CL.introduction) || el.attributes.length > (cls ? 1 : 0)) return raw()
    return { id: nextId(), type: 'paragraph', text: text.trim(), lead: cls === CL.introduction }
  }

  if ((tag === 'ul' || tag === 'ol') && !el.attributes.length) {
    const items = Array.from(el.children).map(li => (li.tagName === 'LI' && !li.attributes.length ? htmlToInline(li) : null))
    if (items.some(i => i === null)) return raw()
    return { id: nextId(), type: 'list', ordered: tag === 'ol', items: (items as string[]).map(i => i.trim()) }
  }

  const table = tag === 'table' ? el : (tag === 'div' && el.className === CL.tableau && el.children.length === 1 && el.firstElementChild!.tagName === 'TABLE' ? el.firstElementChild! : null)
  if (table && !table.attributes.length) {
    const head = table.querySelector(':scope > thead > tr')
    const bodyRows = Array.from(table.querySelectorAll(':scope > tbody > tr, :scope > tr'))
    const toCells = (tr: Element) => Array.from(tr.children).map(c => (c.attributes.length ? null : htmlToInline(c)))
    const rows = [...(head ? [toCells(head)] : []), ...bodyRows.map(toCells)]
    if (rows.some(r => r.some(c => c === null))) return raw()
    const width = Math.max(1, ...rows.map(r => r.length))
    return { id: nextId(), type: 'table', header: !!head, rows: rows.map(r => Array.from({ length: width }, (_, i) => (r[i] as string | undefined)?.trim() ?? '')) }
  }

  if (tag === 'img' && el.getAttribute('src')) {
    return { id: nextId(), type: 'image', src: el.getAttribute('src')!, alt: el.getAttribute('alt') || '', caption: '' }
  }
  if (tag === 'figure' && el.querySelector('img') && el.children.length <= 2) {
    const img = el.querySelector('img')!
    const cap = el.querySelector('figcaption')
    const caption = cap ? htmlToInline(cap) : ''
    if (caption === null) return raw()
    return { id: nextId(), type: 'image', src: img.getAttribute('src') || '', alt: img.getAttribute('alt') || '', caption }
  }

  // Bloc de code avec onglets (créé par l'éditeur)
  if (tag === 'div' && el.hasAttribute(AT.blocCode)) {
    const tabs = Array.from(el.querySelectorAll(':scope > pre')).map(pre => ({ label: pre.getAttribute(AT.nomOnglet) || '', code: pre.textContent || '' }))
    if (tabs.length) return { id: nextId(), type: 'code', tabs, actif: 0 }
  }
  // Ancien bloc de code simple <pre><code>…</code></pre>
  if (tag === 'pre' && !el.attributes.length && (el.children.length === 0 || (el.children.length === 1 && el.firstElementChild!.tagName === 'CODE' && !el.firstElementChild!.children.length))) {
    return { id: nextId(), type: 'code', tabs: [{ label: '', code: el.textContent || '' }], actif: 0 }
  }

  return raw()
}

export function htmlToBlocks(html: string): Block[] {
  if (!html.trim()) return []
  const doc = new DOMParser().parseFromString(`<body>${html}</body>`, 'text/html')
  const nodes = Array.from(doc.body.childNodes)
  const blocks: Block[] = []
  const ouvreGrille = new RegExp(`^${echapRegex(MQ.grille)}:(\\d+)$`)
  const composantSeul = new RegExp(`^${echapRegex(MQ.composant)}:(\\w+)\\/$`)
  const ouvreComposant = new RegExp(`^${echapRegex(MQ.composant)}:(\\w+)$`)
  const commentaire = (m: ChildNode) => (m.nodeType === Node.COMMENT_NODE ? (m.textContent || '').trim() : null)

  for (let i = 0; i < nodes.length; i++) {
    const n = nodes[i]!
    const c = commentaire(n)
    if (c !== null) {
      // Grille : <!--grid:N--> <!--col--> … <!--col--> … <!--/grid-->
      const grille = c.match(ouvreGrille)
      if (grille) {
        const columns: string[] = []
        let j = i + 1
        for (; j < nodes.length; j++) {
          const txt = commentaire(nodes[j]!)
          if (txt === `/${MQ.grille}`) break
          if (txt === MQ.colonne) { columns.push(''); continue }
          if (!columns.length) columns.push('')
          columns[columns.length - 1] = (columns[columns.length - 1] ?? '') + nodeHtml(nodes[j]!)
        }
        const nb = Math.min(Math.max(Number(grille[1]), 1), EDITEUR.limites.colonnesMax)
        blocks.push({ id: nextId(), type: 'grid', cols: nb, columns: Array.from({ length: nb }, (_, k) => (columns[k] ?? '').trim()) })
        i = j
        continue
      }
      const seul = c.match(composantSeul)
      if (seul) { blocks.push({ id: nextId(), type: 'component', name: seul[1]!, inner: '' }); continue }
      const ouvre = c.match(ouvreComposant)
      if (ouvre) {
        let inner = ''
        let j = i + 1
        for (; j < nodes.length; j++) {
          if (commentaire(nodes[j]!) === `/${MQ.composant}`) break
          inner += nodeHtml(nodes[j]!)
        }
        blocks.push({ id: nextId(), type: 'component', name: ouvre[1]!, inner })
        i = j
        continue
      }
      blocks.push(rawBlock(`<!--${n.textContent}-->`))
      continue
    }
    if (n.nodeType === Node.TEXT_NODE) {
      const t = (n.textContent || '').trim()
      if (t) blocks.push({ id: nextId(), type: 'paragraph', text: t, lead: false })
      continue
    }
    if (n.nodeType === Node.ELEMENT_NODE) blocks.push(elementToBlock(n as Element))
  }
  return blocks
}
