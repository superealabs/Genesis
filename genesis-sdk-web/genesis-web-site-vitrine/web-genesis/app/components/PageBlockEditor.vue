<script setup lang="ts">
// Styles : assets/css/page-editor.css
import '~/assets/css/page-editor.css'
// Éditeur de page sans code : toute la logique est dans services/ui/PageBlockEditor.ts
import { usePageBlockEditor } from '~/services/ui/PageBlockEditor'
const html = defineModel<string>({ required: true })
// imbrique : éditeur d'une colonne de grille (l'éditeur s'utilise lui-même pour chaque colonne)
const props = defineProps<{ routes?: string[]; imbrique?: boolean }>()
const { NIVEAUX_TITRE, libelleTitre, NB_COLONNES, changerColonnes, ongletActif, ajouterOnglet, retirerOnglet, slugify, blocks, ADD, LABEL, STYLES, COMPONENT_LABEL, COMPONENT_NAMES, adding, add, move, duplicate, remove, addRow, addCol, delRow, delCol, listText, setList, wrap, link, uploading, uploadImage } = usePageBlockEditor(html, { imbrique: props.imbrique })
</script>

<template>
  <div class="pbe">
    <datalist id="pbe-routes"><option v-for="r in props.routes" :key="r" :value="r" /></datalist>

    <p v-if="!blocks.length" class="pbe-empty">Page vide : ajoutez un premier bloc.</p>

    <template v-for="(b, i) in blocks" :key="b.id">
      <!-- Insérer avant ce bloc -->
      <div class="pbe-insert">
        <button type="button" class="pbe-insert__btn" :aria-expanded="adding === i" @click="adding = adding === i ? null : i">+ Ajouter ici</button>
        <div v-if="adding === i" class="pbe-menu">
          <button v-for="a in ADD" :key="a.label" type="button" @click="add(a, i)"><b>{{ a.label }}</b><small>{{ a.hint }}</small></button>
        </div>
      </div>

      <section class="pbe-block">
        <header class="pbe-block__head">
          <span class="pbe-block__type">{{ LABEL[b.type] }}</span>
          <select v-if="b.type === 'heading'" v-model.number="b.level" class="pbe-mini" aria-label="Niveau du titre">
            <option v-for="n in NIVEAUX_TITRE" :key="n" :value="n">{{ libelleTitre(n) }}</option>
          </select>
          <span class="pbe-block__tools">
            <button type="button" title="Monter" :disabled="i === 0" @click="move(i, -1)">↑</button>
            <button type="button" title="Descendre" :disabled="i === blocks.length - 1" @click="move(i, 1)">↓</button>
            <button type="button" title="Dupliquer" @click="duplicate(i)">⧉</button>
            <button type="button" title="Supprimer" class="pbe-del" @click="remove(i)">✕</button>
          </span>
        </header>

        <!-- Titre -->
        <template v-if="b.type === 'heading'">
          <input v-model="b.text" class="pbe-input" :class="`pbe-h${b.level}`" placeholder="Texte du titre">
          <label v-if="b.level !== NIVEAUX_TITRE[0]" class="pbe-sub">Ancre (sommaire « On this page ») :
            <input v-model="b.anchor" class="pbe-mini" :placeholder="slugify(b.text) || 'auto'">
          </label>
        </template>

        <!-- Paragraphe -->
        <template v-else-if="b.type === 'paragraph'">
          <div class="pbe-format">
            <button type="button" title="Gras" @click="wrap($event, b, '**')"><b>G</b></button>
            <button type="button" title="Italique" @click="wrap($event, b, '*')"><i>I</i></button>
            <button type="button" title="Code" @click="wrap($event, b, '`')">&lt;/&gt;</button>
            <button type="button" title="Lien" @click="link($event, b)">Lien</button>
            <label class="pbe-sub"><input v-model="b.lead" type="checkbox"> Texte d'introduction (plus grand)</label>
          </div>
          <textarea v-model="b.text" class="pbe-input" rows="3" placeholder="Votre texte… **gras**, *italique*, [lien](/route)" />
        </template>

        <!-- Liste -->
        <template v-else-if="b.type === 'list'">
          <label class="pbe-sub"><input v-model="b.ordered" type="checkbox"> Numérotée (1, 2, 3…)</label>
          <textarea :value="listText(b)" class="pbe-input" rows="4" placeholder="Un point par ligne" @input="setList(b, ($event.target as HTMLTextAreaElement).value)" />
          <small class="pbe-help">Un point par ligne. **gras**, *italique* et [lien](/route) fonctionnent aussi.</small>
        </template>

        <!-- Tableau -->
        <template v-else-if="b.type === 'table'">
          <label class="pbe-sub"><input v-model="b.header" type="checkbox"> Première ligne = en-tête</label>
          <div class="pbe-table">
            <table>
              <tr>
                <td v-for="(_, c) in b.rows[0]" :key="'x' + c" class="pbe-table__ctl">
                  <button type="button" title="Supprimer la colonne" @click="delCol(b, c)">✕</button>
                </td>
                <td />
              </tr>
              <tr v-for="(row, r) in b.rows" :key="r" :class="{ 'is-head': b.header && r === 0 }">
                <td v-for="(_, c) in row" :key="c"><input v-model="row[c]" :placeholder="b.header && r === 0 ? 'En-tête' : ''"></td>
                <td class="pbe-table__ctl"><button type="button" title="Supprimer la ligne" @click="delRow(b, r)">✕</button></td>
              </tr>
            </table>
          </div>
          <div class="pbe-row">
            <button type="button" class="btn btn-secondary btn-sm" @click="addRow(b)">+ Ligne</button>
            <button type="button" class="btn btn-secondary btn-sm" @click="addCol(b)">+ Colonne</button>
          </div>
        </template>

        <!-- Boutons -->
        <template v-else-if="b.type === 'buttons'">
          <div v-for="(x, k) in b.buttons" :key="k" class="pbe-button">
            <input v-model="x.label" class="pbe-input" placeholder="Texte du bouton">
            <input v-model="x.href" class="pbe-input" list="pbe-routes" placeholder="/docs/guide ou https://…">
            <select v-model="x.style" class="pbe-mini"><option v-for="s in STYLES" :key="s.value" :value="s.value">{{ s.label }}</option></select>
            <label class="pbe-sub"><input v-model="x.newTab" type="checkbox"> Nouvel onglet</label>
            <button type="button" class="pbe-del" title="Retirer ce bouton" @click="b.buttons.splice(k, 1)">✕</button>
          </div>
          <div class="pbe-row">
            <button type="button" class="btn btn-secondary btn-sm" @click="b.buttons.push({ label: 'Nouveau bouton', href: '/', style: 'secondary', newTab: false })">+ Bouton</button>
            <span class="pbe-preview-btns"><a v-for="(x, k) in b.buttons" :key="k" :class="`btn btn-${x.style} btn-sm`">{{ x.label || '…' }}</a></span>
          </div>
        </template>

        <!-- Image -->
        <template v-else-if="b.type === 'image'">
          <div class="pbe-button">
            <input v-model="b.src" class="pbe-input" placeholder="/upload/images/…">
            <label class="btn btn-secondary btn-sm">{{ uploading === b.id ? 'Envoi…' : 'Envoyer une image' }}
              <input type="file" accept="image/*" hidden @change="uploadImage(b, $event)">
            </label>
          </div>
          <input v-model="b.alt" class="pbe-input" placeholder="Description de l'image (accessibilité)">
          <input v-model="b.caption" class="pbe-input" placeholder="Légende (facultatif)">
          <img v-if="b.src" :src="b.src" alt="" class="pbe-thumb">
        </template>

        <!-- Code -->
        <div v-else-if="b.type === 'code'" class="pbe-code">
          <!-- Onglets (npm, pnpm…) : cliquer pour éditer, renommer dans le champ, × pour retirer -->
          <div class="pbe-code__tabs">
            <div v-for="(t, k) in b.tabs" :key="k" class="pbe-code__tab" :class="{ 'is-on': b.actif === k }" @click="b.actif = k">
              <input v-model="t.label" class="pbe-code__name" :placeholder="b.tabs.length > 1 ? `Onglet ${k + 1}` : 'Sans onglet'" :aria-label="`Nom de l'onglet ${k + 1}`" @focus="b.actif = k">
              <button v-if="b.tabs.length > 1" type="button" class="pbe-code__x" :aria-label="`Retirer l'onglet ${t.label || k + 1}`" @click.stop="retirerOnglet(b, k)">×</button>
            </div>
            <button type="button" class="pbe-code__add" @click="ajouterOnglet(b)">+ Onglet</button>
          </div>
          <textarea v-model="ongletActif(b).code" class="pbe-input pbe-mono pbe-code__area" rows="6" spellcheck="false" placeholder="$ npm install" />
          <small class="pbe-help">Un seul onglet sans nom = bloc de code simple. Plusieurs onglets = variantes (npm, pnpm, yarn…). Une ligne qui commence par « $ » s'affiche comme une commande ; le bouton Copier ne copie pas le « $ ».</small>
        </div>

        <!-- Grille : 1, 2 ou 3 colonnes, chaque colonne a ses propres blocs -->
        <div v-else-if="b.type === 'grid'" class="pbe-grid">
          <div class="pbe-grid__choix" role="group" aria-label="Nombre de colonnes">
            <span>Colonnes</span>
            <button v-for="n in NB_COLONNES" :key="n" type="button" :aria-pressed="b.cols === n" :title="`${n} colonne${n > 1 ? 's' : ''}`" @click="changerColonnes(b, n)">
              <span class="pbe-grid__icone" :style="{ gridTemplateColumns: `repeat(${n}, 1fr)` }" aria-hidden="true"><i v-for="k in n" :key="k" /></span>{{ n }}
            </button>
          </div>
          <div class="pbe-grid__cols">
            <div v-for="(col, k) in b.columns" :key="k" class="pbe-grid__col">
              <p class="pbe-grid__titre">Colonne {{ k + 1 }}</p>
              <PageBlockEditor v-model="b.columns[k]!" :routes="props.routes" imbrique />
            </div>
          </div>
          <small class="pbe-help">Sur téléphone, les colonnes passent l'une sous l'autre.</small>
        </div>

        <!-- Composant -->
        <template v-else-if="b.type === 'component'">
          <select v-model="b.name" class="pbe-mini">
            <option v-for="n in COMPONENT_NAMES" :key="n" :value="n">{{ COMPONENT_LABEL[n] }}</option>
          </select>
          <small class="pbe-help">Le contenu est lu dans la base au moment de l'affichage.</small>
          <details v-if="b.name !== 'TeamGrid'" class="pbe-details">
            <summary>HTML de secours (si l'API est arrêtée)</summary>
            <textarea v-model="b.inner" class="pbe-input pbe-mono" rows="4" spellcheck="false" />
          </details>
        </template>

        <!-- HTML libre -->
        <template v-else>
          <textarea v-model="b.html" class="pbe-input pbe-mono" rows="6" spellcheck="false" />
          <small class="pbe-help">Votre propre code HTML. Classes du site : card, grid grid-2, btn btn-primary, table-wrap, badge…</small>
        </template>
      </section>
    </template>

    <!-- Ajouter à la fin -->
    <div class="pbe-insert pbe-insert--end">
      <button type="button" class="pbe-insert__btn" :aria-expanded="adding === blocks.length" @click="adding = adding === blocks.length ? null : blocks.length">+ Ajouter un bloc</button>
      <div v-if="adding === blocks.length" class="pbe-menu">
        <button v-for="a in ADD" :key="a.label" type="button" @click="add(a, blocks.length)"><b>{{ a.label }}</b><small>{{ a.hint }}</small></button>
      </div>
    </div>
  </div>
</template>
