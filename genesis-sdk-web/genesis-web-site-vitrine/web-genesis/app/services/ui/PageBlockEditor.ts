// Éditeur de page sans code : la page est une liste de blocs (titre, paragraphe, liste, tableau,
// boutons, image, code, composant, HTML). Chaque modification réécrit le HTML (v-model).
import type { Ref } from 'vue'
import {
  blocksToHtml, htmlToBlocks, newBlock, nextId, slugify, texte, libelleTitre, COMPONENT_NAMES, NB_COLONNES, NIVEAUX_TITRE, MENU_BLOCS, STYLES_BOUTONS, EDITEUR,
  type Block, type BlockType, type EntreeMenu, type NbColonnes
} from '~/utils/pageBlocks'
import { uploadFile } from '~/services/Upload'

/** imbrique : éditeur placé dans une colonne de grille (pas de grille ni de composant à l'intérieur) */
export function usePageBlockEditor(html: Ref<string>, options: { imbrique?: boolean } = {}) {
  const blocks = ref<Block[]>([])
  let lastEmitted: string | null = null
  let parsing = false   // blocs venant du HTML : ne pas réécrire le HTML tant que rien n'est modifié

  // blocs -> HTML
  // Déclaré AVANT l'observateur du HTML : sinon les blocs lus au chargement (immediate) ne passent pas ici,
  // « parsing » reste vrai et la première modification de l'utilisateur est ignorée.
  watch(blocks, (b) => {
    if (parsing) { parsing = false; return }   // blocs qui viennent d'être lus depuis le HTML : rien à réécrire
    lastEmitted = blocksToHtml(b)
    html.value = lastEmitted
  }, { deep: true })

  // HTML -> blocs (au chargement d'une page, ou si le HTML a été modifié dans l'onglet « Code HTML »)
  watch(html, (v) => {
    if (import.meta.server || v === lastEmitted) return
    parsing = true
    blocks.value = htmlToBlocks(v || '')
  }, { immediate: true })

  // Menu « + », noms des blocs, couleurs de boutons, composants : config/editeur-blocs.json
  // Dans une colonne de grille : tous les blocs, sauf une grille dans la grille
  const ADD = options.imbrique ? MENU_BLOCS.filter(a => a.type !== 'grid') : MENU_BLOCS
  /** Nom affiché en haut d'un bloc : l'entrée du menu sans préréglage pour ce type */
  const LABEL = Object.fromEntries(
    [...MENU_BLOCS].reverse().filter(a => !a.preset).map(a => [a.type, a.label])
  ) as Record<BlockType, string>
  const STYLES = STYLES_BOUTONS
  const COMPONENT_LABEL: Record<string, string> = Object.fromEntries(EDITEUR.composants.map(c => [c.nom, c.label]))

  const adding = ref<number | null>(null)   // index où insérer (menu ouvert)
  /** Ajoute le bloc de l'entrée de menu (déjà rempli si l'entrée a un « preset ») */
  function add(entree: EntreeMenu, at: number) {
    blocks.value.splice(at, 0, newBlock(entree.type, entree.preset))
    adding.value = null
  }
  function move(i: number, d: -1 | 1) {
    const j = i + d
    if (j < 0 || j >= blocks.value.length) return
    const [b] = blocks.value.splice(i, 1)
    blocks.value.splice(j, 0, b!)
  }
  function duplicate(i: number) {
    blocks.value.splice(i + 1, 0, { ...JSON.parse(JSON.stringify(blocks.value[i])), id: nextId() })
  }
  function remove(i: number) {
    blocks.value.splice(i, 1)
  }

  // Tableau
  function addRow(b: Extract<Block, { type: 'table' }>) { b.rows.push(Array(b.rows[0]?.length || 1).fill('')) }
  function addCol(b: Extract<Block, { type: 'table' }>) { b.rows.forEach(r => r.push('')) }
  function delRow(b: Extract<Block, { type: 'table' }>, r: number) { if (b.rows.length > 1) b.rows.splice(r, 1) }
  function delCol(b: Extract<Block, { type: 'table' }>, c: number) { if ((b.rows[0]?.length || 0) > 1) b.rows.forEach(r => r.splice(c, 1)) }

  // Bloc de code : onglets (npm, pnpm, yarn…). Un seul onglet sans nom = bloc de code simple.
  type BlocCode = Extract<Block, { type: 'code' }>
  /** Onglet en cours d'édition (toujours un onglet valide) */
  function ongletActif(b: BlocCode) {
    if (!b.tabs.length) b.tabs.push({ label: '', code: '' })
    return b.tabs[Math.min(b.actif, b.tabs.length - 1)]!
  }
  function ajouterOnglet(b: BlocCode) {
    if (b.tabs.length === 1 && !b.tabs[0]!.label.trim()) b.tabs[0]!.label = texte('ongletParDefaut', { n: 1 })   // le bloc simple devient à onglets
    b.tabs.push({ label: texte('ongletParDefaut', { n: b.tabs.length + 1 }), code: '' })
    b.actif = b.tabs.length - 1
  }
  function retirerOnglet(b: BlocCode, k: number) {
    if (b.tabs.length <= 1) return
    b.tabs.splice(k, 1)
    b.actif = Math.min(b.actif, b.tabs.length - 1)
  }

  // Grille : nombre de colonnes (le contenu des colonnes retirées est perdu, on demande d'abord)
  function changerColonnes(b: Extract<Block, { type: 'grid' }>, n: NbColonnes) {
    if (n === b.cols) return
    if (n < b.cols && b.columns.slice(n).some(c => c.trim()) &&
        !confirm(texte('confirmerColonnes', { n, s: n > 1 ? 's' : '' }))) return
    b.columns = Array.from({ length: n }, (_, i) => b.columns[i] ?? '')
    b.cols = n
  }

  // Liste : une ligne = un point
  const listText = (b: Extract<Block, { type: 'list' }>) => b.items.join('\n')
  function setList(b: Extract<Block, { type: 'list' }>, v: string) { b.items = v.split('\n') }

  // Mise en forme dans un paragraphe : entoure la sélection
  function wrap(e: Event, b: { text: string }, before: string, after = before) {
    const ta = (e.currentTarget as HTMLElement).closest('.pbe-block')!.querySelector('textarea')!
    const { selectionStart: s, selectionEnd: f } = ta
    const sel = b.text.slice(s, f) || 'texte'
    b.text = b.text.slice(0, s) + before + sel + after + b.text.slice(f)
    nextTick(() => { ta.focus(); ta.setSelectionRange(s + before.length, s + before.length + sel.length) })
  }
  function link(e: Event, b: { text: string }) {
    const url = prompt(texte('questionLien'), '/')
    if (url) wrap(e, b, '[', `](${url})`)
  }

  const uploading = ref<number | null>(null)
  async function uploadImage(b: Extract<Block, { type: 'image' }>, e: Event) {
    const file = (e.target as HTMLInputElement).files?.[0]
    if (!file) return
    uploading.value = b.id
    try { b.src = await uploadFile(file, 'images'); if (!b.alt) b.alt = file.name.replace(/\.[^.]+$/, '') }
    catch (err: any) { alert(err?.message || texte('envoiImpossible')) }
    finally { uploading.value = null }
  }

  return { NB_COLONNES, NIVEAUX_TITRE, libelleTitre, texte, changerColonnes, ongletActif, ajouterOnglet, retirerOnglet, slugify, blocks, ADD, LABEL, STYLES, COMPONENT_LABEL, COMPONENT_NAMES, adding, add, move, duplicate, remove, addRow, addCol, delRow, delCol, listText, setList, wrap, link, uploading, uploadImage }
}
