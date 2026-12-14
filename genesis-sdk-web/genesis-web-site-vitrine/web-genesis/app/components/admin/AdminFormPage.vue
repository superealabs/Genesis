<script setup lang="ts">
// Formulaire d'une page (t_content) ou de la page d'accueil : infos, langue, éditeur visuel / code HTML, aperçu
import { useAdmin } from '~/services/ui/AdminContext'
import { champLangue, definirChamp } from '~/utils/traductions'

const {
  tab, form, navbars, langues, editLangue, fichierCourant, upload, traduction, editorMode, html, routes, navbarDe
} = useAdmin()
</script>

<template>
  <template v-if="tab === 'content'">
    <h3>{{ form.id ? `Modifier « ${form.nom} »` : 'Ajouter une page' }}</h3>
    <div class="admin__fields admin__fields--4">
      <label class="field"><span>Nom *</span><input v-model="form.nom" required></label>
      <label class="field"><span>Route *</span><input v-model="form.route" required placeholder="/docs/guide"></label>
      <label class="field"><span>Navbar *</span>
        <select v-model="form.navbarId" required><option v-for="n in navbars" :key="n.id" :value="n.id">{{ n.nom }}</option></select>
      </label>
      <label class="field"><span>Ordre *</span><input v-model="form.ordre" type="number" required></label>
    </div>
    <!-- Noms affichés par langue : enregistrés dans t_content.files, à côté du fichier de la langue -->
    <div v-for="l in langues" :key="l.code" class="admin__fields admin__fields--4">
      <label class="field" style="grid-column: span 2"><span>Nom de la page ({{ l.nom || l.code }})</span>
        <input :value="champLangue(form, l.code, 'nom')" :placeholder="form.nom" @input="definirChamp(form, l.code, 'nom', ($event.target as HTMLInputElement).value)">
      </label>
      <label class="field" style="grid-column: span 2"><span>Nom de la navbar ({{ l.nom || l.code }})</span>
        <input :value="champLangue(form, l.code, 'navbar')" :placeholder="navbarDe(form.navbarId)" @input="definirChamp(form, l.code, 'navbar', ($event.target as HTMLInputElement).value)">
      </label>
    </div>
    <div class="admin__fields admin__fields--4">
      <label class="field"><span>Langue du texte</span>
        <select v-model="editLangue"><option v-for="l in langues" :key="l.code" :value="l.code">{{ l.nom ? `${l.nom} (${l.code})` : l.code }}</option></select>
      </label>
      <label class="field" style="grid-column: span 3"><span>Fichier HTML de cette langue (t_content.files)</span>
        <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center"><code class="admin__cell" style="flex:1 1 200px">{{ fichierCourant || 'créé à l’enregistrement : /upload/navbar/' + editLangue + '/…' }}</code><input type="file" accept=".html,.htm" @change="upload('files', 'page', $event)"></div>
      </label>
    </div>
  </template>
  <template v-else>
    <h3>Page d’accueil <small class="muted">(/upload/navbar/{{ editLangue }}/accueil.html)</small></h3>
    <label class="field" style="max-width:200px"><span>Langue du texte</span>
      <select v-model="editLangue"><option v-for="l in langues" :key="l.code" :value="l.code">{{ l.nom ? `${l.nom} (${l.code})` : l.code }}</option></select>
    </label>
  </template>
  <p v-if="traduction" class="admin__note">Cette page n’existe pas encore en {{ editLangue }} : le texte français est chargé comme base. Traduisez-le puis enregistrez.</p>

  <template v-if="form.route !== '/playground'">
    <div class="page-editor__bar">
      <div class="tabs" role="tablist" style="margin:0">
        <button type="button" role="tab" :aria-selected="editorMode === 'visual'" @click="editorMode = 'visual'">Éditeur visuel</button>
        <button type="button" role="tab" :aria-selected="editorMode === 'code'" @click="editorMode = 'code'">Code HTML</button>
      </div>
      <p v-if="editorMode === 'code'" class="muted" style="font-size:.8rem;margin:0">
        Composants : <code>&lt;!--component:TeamGrid/--&gt;</code>, <code>&lt;!--component:CompatibilityTable--&gt;…&lt;!--/component--&gt;</code>,
        <code>&lt;!--component:FrameworkCatalog--&gt;…&lt;!--/component--&gt;</code> · charte : <code v-pre>{{charte}}</code> ·
        <code>&lt;h2 id="..."&gt;</code> = sommaire « On this page ».
      </p>
      <p v-else class="muted" style="font-size:.8rem;margin:0">Titres, paragraphes, listes, tableaux, boutons, images… sans écrire de code. Le HTML est généré tout seul.</p>
    </div>
    <div class="page-editor__panes">
      <ClientOnly v-if="editorMode === 'visual'">
        <PageBlockEditor v-model="html" :routes="routes" class="page-editor__visual" />
      </ClientOnly>
      <textarea v-else v-model="html" class="page-editor__code" spellcheck="false" />
      <div class="page-editor__preview content">
        <header v-if="tab === 'content'" class="banner"><span class="crumb">{{ navbarDe(form.navbarId) }} / {{ form.nom }}</span><h1>{{ form.nom }}</h1><div class="banner__cut" /></header>
        <PageRenderer :html="html" />
      </div>
    </div>
  </template>
  <p v-else class="muted">/playground est une page applicative : pas de fichier de contenu.</p>
</template>
