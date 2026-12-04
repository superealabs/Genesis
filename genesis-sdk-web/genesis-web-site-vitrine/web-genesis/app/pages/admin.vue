<script setup lang="ts">
// Styles : assets/css/admin.css
import '~/assets/css/admin.css'
// Administration du site : toute la logique est dans services/ui/AdminPage.ts (et services/Admin.ts).
// Accès : raccourci clavier vérifié par le backend, puis mot de passe + code à 6 chiffres reçu par email.
import { useAdminPage } from '~/services/ui/AdminPage'

// Pas de navbar ni de pied de page du site : l'administration a sa propre sidebar
definePageMeta({ layout: false })

const {
  ICONES_ADMIN, TABLES_TRACEES, vue, menuOuvert, groupes, tabCourant, estListe, initiale, choisirTab,
  recherche, filtreNavbar, filtresNavbar, cartes, email, mdp, code, sessionEmail, loginError, login, verifierCode, renvoyerCode, annulerAttente, logout,
  showPw, chargement, togglePw, toggleTheme, themeLabel, themeIcone, alerteAffichee, illustration, oeilLabel, oeilIcone,
  tab, message, error, popup, popupEnCours, validerPopup, fermerPopup, equipe, navbars, contents, chartes, langues, form, html, editLangue, traduction, editorMode, routes,
  traces, statuts, filtres, element, fichierCourant, languesDe, navbarDe, edit, save, del, upload, chargerTraces, effacerFiltres, voirElement, dateLisible
} = useAdminPage()
</script>

<template>
  <!-- ═══ Connexion : carte en deux panneaux, couleurs et composants du design system (site.css) ═══ -->
  <div v-if="vue === 'login' || vue === 'code'" class="login">
    <div class="login__card">
      <!-- Panneau gauche : logo, illustration, bienvenue -->
      <aside class="login__side">
        <img src="/assets/img/genesis-logo.png" alt="Genesis" class="login__logo">
        <img :src="illustration.src" alt="" class="login__illus">
        <h2 class="login__side-title">{{ illustration.titre }}</h2>
        <p class="login__side-text">{{ illustration.texte }}</p>
      </aside>

      <!-- Panneau droit : étape 1 (e-mail + mot de passe) puis étape 2 (code reçu par e-mail) -->
      <form class="login__form" novalidate @submit.prevent="vue === 'code' ? verifierCode() : login()">
        <!-- Attente : le Genesis animé du Playground pendant l'envoi ou la vérification du code -->
        <Transition name="popup">
          <div v-if="chargement" class="login__wait" role="status" aria-live="polite">
            <img src="/assets/img/loading-screen.gif" alt="" class="login__wait-gif">
            <p class="login__wait-title">{{ chargement === 'code' ? 'Vérification du code…' : 'Envoi du code par e-mail…' }}</p>
            <p class="login__wait-text">{{ chargement === 'code' ? 'Ouverture de votre session.' : 'Cela ne prend que quelques secondes.' }}</p>
          </div>
        </Transition>
        <button type="button" class="login__theme" :aria-label="themeLabel" :title="themeLabel" @click="toggleTheme">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="themeIcone" /></svg>
        </button>
        <h1 class="login__title">Connexion administrateur</h1>

        <div
          v-if="alerteAffichee" :role="alerteAffichee.genre === 'error' || alerteAffichee.genre === 'warning' ? 'alert' : 'status'"
          class="login__alert" :class="`login__alert--${alerteAffichee.genre}`"
        >
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="alerteAffichee.icon" /></svg>
          <div class="login__alert-text">
            <strong>{{ alerteAffichee.titre }}</strong>
            <span>{{ alerteAffichee.message }}</span>
          </div>
        </div>

        <template v-if="vue === 'login'">
          <div class="field">
            <label for="login-email">E-mail</label>
            <div class="login__input">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 6h16v12H4zM4 7l8 6 8-6" /></svg>
              <input id="login-email" v-model="email" :disabled="!!chargement" type="email" placeholder="nom@exemple.com" autocomplete="username">
            </div>
          </div>
          <div class="field">
            <label for="login-password">Mot de passe</label>
            <div class="login__input">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V7a4 4 0 0 1 8 0v4" /></svg>
              <input id="login-password" v-model="mdp" :disabled="!!chargement" :type="showPw ? 'text' : 'password'" autocomplete="current-password">
              <button type="button" class="login__eye" :aria-label="oeilLabel" @click="togglePw">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="oeilIcone" /></svg>
              </button>
            </div>
          </div>
          <button type="submit" class="btn btn-primary btn-lg login__submit" :disabled="!!chargement" :aria-busy="chargement === 'login'">
            {{ chargement === 'login' ? 'Envoi du code…' : 'Se connecter' }}
          </button>
        </template>

        <template v-else>
          <div class="field">
            <label for="login-code">Code de vérification</label>
            <input
              id="login-code" v-model="code" class="login__code" type="text" inputmode="numeric" pattern="[0-9]*"
              maxlength="6" autocomplete="one-time-code" placeholder="000000" autofocus
            >
            <small>Valable 10 minutes. Après 5 codes incorrects, il faut se reconnecter.</small>
          </div>
          <button type="submit" class="btn btn-primary btn-lg login__submit" :disabled="code.length !== 6 || !!chargement" :aria-busy="chargement === 'code'">
            {{ chargement === 'code' ? 'Vérification…' : 'Vérifier' }}
          </button>
          <div class="login__links">
            <button type="button" class="btn btn-text" :disabled="!!chargement" @click="renvoyerCode">{{ chargement === 'renvoi' ? 'Envoi…' : 'Renvoyer le code' }}</button>
            <button type="button" class="btn btn-text" :disabled="!!chargement" @click="annulerAttente">Annuler</button>
          </div>
        </template>
      </form>
    </div>
  </div>

  <!-- ═══ Administration : sidebar + barre du haut + contenu (moodboards « dashboard ») ═══ -->
  <div v-else-if="vue === 'connecte'" class="adm" :class="{ 'adm--menu': menuOuvert }">
    <aside id="admin-menu" class="adm__side" aria-label="Menu de l'administration">
      <div class="adm__brand">
        <NuxtLink class="brand" to="/" aria-label="Genesis — voir le site"><img src="/assets/img/genie-normal.svg" alt=""><span>Genesis</span></NuxtLink>
        <span class="adm__badge">Admin</span>
        <button type="button" class="adm__close" aria-label="Fermer le menu" @click="menuOuvert = false">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.fermer" /></svg>
        </button>
      </div>

      <nav class="adm__nav">
        <div v-for="g in groupes" :key="g.titre" class="adm__group">
          <p class="adm__group-title">{{ g.titre }}</p>
          <button
            v-for="t in g.tabs" :key="t.key" type="button" class="adm__item"
            :aria-current="tabCourant.key === t.key ? 'page' : undefined" @click="choisirTab(t.key)"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="t.icone" /></svg>
            <span>{{ t.label }}</span>
          </button>
        </div>
      </nav>

      <div class="adm__side-bottom">
        <NuxtLink class="adm__item" to="/" target="_blank">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.site" /></svg><span>Voir le site</span>
        </NuxtLink>
        <button type="button" class="adm__item" @click="logout">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.deconnexion" /></svg><span>Se déconnecter</span>
        </button>
      </div>
    </aside>
    <div v-if="menuOuvert" class="adm__overlay" aria-hidden="true" @click="menuOuvert = false" />

    <div class="adm__main">
      <header class="adm__top">
        <button type="button" class="adm__burger" aria-controls="admin-menu" :aria-expanded="menuOuvert" aria-label="Ouvrir le menu" @click="menuOuvert = true">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.menu" /></svg>
        </button>
        <div class="adm__title">
          <p class="adm__crumb">Administration</p>
          <h1>{{ tabCourant.label }}</h1>
        </div>
        <div class="adm__top-actions">
          <button type="button" class="adm__icon-btn" :aria-label="themeLabel" :title="themeLabel" @click="toggleTheme">
            <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="themeIcone" /></svg>
          </button>
          <div class="adm__user" :title="sessionEmail">
            <span class="adm__avatar" aria-hidden="true">{{ initiale }}</span>
            <span class="adm__email">{{ sessionEmail }}</span>
          </div>
        </div>
      </header>

      <main id="contenu" class="adm__content">
        <div class="adm__intro">
          <p>{{ tabCourant.description }}</p>
          <button v-if="estListe && !form" class="btn btn-primary" type="button" @click="edit()">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path :d="ICONES_ADMIN.ajouter" /></svg>Ajouter
          </button>
        </div>
        <p v-if="error" class="admin__error" role="alert">{{ error }}</p>
        <p v-if="message" class="admin__message" role="status">{{ message }}</p>

      <!-- ═══ Listes en cartes (moodboard « card listing ») ═══ -->
      <template v-if="estListe && !form">
        <div class="adm__tools">
          <label class="adm__search">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.recherche" /></svg>
            <span class="sr-only">Rechercher</span>
            <input v-model="recherche" type="search" :placeholder="`Rechercher dans ${tabCourant.label.toLowerCase()}…`">
          </label>
        </div>
        <div v-if="filtresNavbar.length" class="adm__chips" role="group" aria-label="Filtrer par navbar">
          <button
            v-for="f in filtresNavbar" :key="f.nom" type="button" class="adm__chip"
            :aria-pressed="filtreNavbar === f.id" @click="filtreNavbar = f.id"
          >
            {{ f.nom }}<b>{{ f.nb }}</b>
          </button>
        </div>

        <div class="adm__grid">
          <article v-for="c in cartes" :key="c.cle" class="pc">
            <div class="pc__top">
              <img v-if="c.photo" class="pc__photo" :src="c.photo" alt="">
              <span v-else-if="c.initiales" class="pc__ico pc__ico--pri pc__ico--txt">{{ c.initiales }}</span>
              <span v-else class="pc__ico" :class="`pc__ico--${c.ton}`">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="c.icone" /></svg>
              </span>
              <div class="pc__tools">
                <button type="button" class="pc__rond pc__rond--edit" :aria-label="`Modifier ${c.titre}`" title="Modifier" @click="edit(c.row)">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.modifier" /></svg>
                </button>
                <button type="button" class="pc__rond pc__rond--del" :aria-label="`Supprimer ${c.titre}`" title="Supprimer" @click="del(c.row)">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.supprimer" /></svg>
                </button>
              </div>
            </div>
            <h3>{{ c.titre }}</h3>
            <p class="pc__desc">
              <span v-for="(l, i) in c.lignes" :key="i" :class="{ 'pc__vert': l.vert }">{{ l.texte }}</span>
            </p>
            <a v-if="c.lien" class="pc__pill" :href="c.lien" target="_blank" rel="noopener">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.voir" /></svg>{{ c.action }}
            </a>
            <button v-else type="button" class="pc__pill" @click="edit(c.row)">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.modifier" /></svg>{{ c.action }}
            </button>
          </article>
        </div>
        <p v-if="!cartes.length" class="adm__vide">{{ recherche ? `Aucun résultat pour « ${recherche} ».` : 'Rien pour le moment : cliquez sur « Ajouter ».' }}</p>
      </template>

      <!-- ═══ Formulaires ═══ -->
      <form v-if="form" class="card admin__form" @submit.prevent="save">
        <template v-if="tab === 'equipe'">
          <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter un membre' }}</h3>
          <div class="admin__fields">
            <label class="field"><span>Nom *</span><input v-model="form.nom" required></label>
            <label class="field"><span>Prénom</span><input v-model="form.prenom"></label>
            <label class="field"><span>Poste</span><input v-model="form.poste"></label>
            <label class="field"><span>Email</span><input v-model="form.email" type="email"></label>
            <label class="field"><span>GitHub</span><input v-model="form.github" type="url"></label>
            <label class="field"><span>LinkedIn</span><input v-model="form.linkedin" type="url"></label>
            <label class="field"><span>Photo (chemin)</span><input v-model="form.photo" placeholder="/upload/images/..."><input type="file" accept="image/*" @change="upload('photo', 'image', $event)"></label>
          </div>
        </template>

        <template v-else-if="tab === 'navbar'">
          <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une navbar' }}</h3>
          <div class="admin__fields">
            <label class="field"><span>Nom *</span><input v-model="form.nom" required></label>
            <label class="field"><span>Ordre *</span><input v-model="form.ordre" type="number" required></label>
          </div>
        </template>

        <template v-else-if="tab === 'langue'">
          <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une langue' }}</h3>
          <div class="admin__fields">
            <label class="field"><span>Code * (ex. FR, EN, MLG)</span><input v-model="form.nom" required maxlength="5"></label>
          </div>
        </template>

        <template v-else-if="tab === 'charte'">
          <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une charte' }}</h3>
          <div class="admin__fields">
            <label class="field"><span>Fichier (chemin) *</span><input v-model="form.file" required placeholder="/upload/icon/..."><input type="file" accept=".pdf,image/*" @change="upload('file', 'document', $event)"></label>
            <label class="field"><span>Version</span><input v-model="form.version"></label>
            <label class="field"><span>Date d’ajout</span><input v-model="form.dateAjout" type="date"></label>
          </div>
        </template>

        <template v-else>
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
            <div class="admin__fields admin__fields--4">
              <label class="field"><span>Langue du texte</span>
                <select v-model="editLangue"><option v-for="l in langues" :key="l.nom" :value="l.nom">{{ l.nom }}</option></select>
              </label>
              <label class="field" style="grid-column: span 3"><span>Fichier HTML de cette langue (t_content.files)</span>
                <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center"><code class="admin__cell" style="flex:1 1 200px">{{ fichierCourant || 'créé à l’enregistrement : /upload/navbar/' + editLangue + '/…' }}</code><input type="file" accept=".html,.htm" @change="upload('files', 'page', $event)"></div>
              </label>
            </div>
          </template>
          <template v-else>
            <h3>Page d’accueil <small class="muted">(/upload/navbar/{{ editLangue }}/accueil.html)</small></h3>
            <label class="field" style="max-width:200px"><span>Langue du texte</span>
              <select v-model="editLangue"><option v-for="l in langues" :key="l.nom" :value="l.nom">{{ l.nom }}</option></select>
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

        <div style="display:flex;gap:8px;align-items:center;margin-top:12px">
          <button class="btn btn-primary" type="submit">Enregistrer</button>
          <button v-if="tab !== 'accueil'" class="btn btn-secondary" type="button" @click="form = null">Fermer</button>
          <NuxtLink v-if="tab === 'accueil' || form.id" class="btn" :to="tab === 'accueil' ? '/' : form.route" target="_blank">Voir la page</NuxtLink>
        </div>
      </form>

      <!-- ═══ Historique (t_trace_modif_admin) ═══ -->
      <section v-if="tab === 'historique'">
        <form class="admin__filters" @submit.prevent="chargerTraces">
          <label class="field"><span>Table</span>
            <select v-model="filtres.pageModif"><option value="">Toutes</option><option v-for="t in TABLES_TRACEES" :key="t" :value="t">{{ t }}</option></select>
          </label>
          <label class="field"><span>Action</span>
            <select v-model="filtres.status"><option value="">Toutes</option><option v-for="s in statuts" :key="s.id" :value="s.nom">{{ s.nom }}</option></select>
          </label>
          <label class="field"><span>Admin (email)</span><input v-model="filtres.email" type="search"></label>
          <label class="field"><span>Du</span><input v-model="filtres.debut" type="date"></label>
          <label class="field"><span>Au</span><input v-model="filtres.fin" type="date"></label>
          <div class="admin__filters-actions">
            <button class="btn btn-primary" type="submit">Filtrer</button>
            <button class="btn btn-secondary" type="button" @click="effacerFiltres">Effacer</button>
          </div>
        </form>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Date</th><th>Admin</th><th>Action</th><th>Table</th><th>Id</th><th>Description</th><th /></tr></thead>
            <tbody>
              <tr v-for="t in traces" :key="t.id">
                <td>{{ dateLisible(t.date) }}</td><td>{{ t.admin?.email || '—' }}</td><td><b>{{ t.status?.nom }}</b></td>
                <td><code>{{ t.pageModif }}</code></td><td>{{ t.idContentOrEquipe ?? '—' }}</td><td class="admin__cell">{{ t.description }}</td>
                <td class="admin__actions"><button v-if="t.idContentOrEquipe && (t.pageModif === 't_content' || t.pageModif === 't_equipe')" class="btn btn-secondary" type="button" @click="voirElement(t)">Voir</button></td>
              </tr>
              <tr v-if="!traces.length"><td colspan="7" class="muted">Aucune modification.</td></tr>
            </tbody>
          </table>
        </div>
        <div v-if="element" class="card admin__form">
          <h3>{{ element.trace.pageModif }} #{{ element.trace.idContentOrEquipe }}</h3>
          <pre v-if="element.data" class="admin__json">{{ element.data }}</pre>
          <p v-else class="muted">Élément introuvable : il a été supprimé depuis.</p>
          <button class="btn btn-secondary" type="button" style="align-self:flex-start" @click="element = null">Fermer</button>
        </div>
      </section>
      </main>

      <!-- Popup après chaque action, et confirmation avant une suppression -->
      <Transition name="popup">
        <div v-if="popup" class="admin-popup" @click.self="fermerPopup" @keydown.esc="fermerPopup">
          <div
            class="admin-popup__box" :class="`admin-popup__box--${popup.genre}`"
            :role="popup.genre === 'error' || popup.genre === 'danger' ? 'alertdialog' : 'dialog'"
            aria-modal="true" aria-labelledby="admin-popup-titre" aria-describedby="admin-popup-texte"
          >
            <span class="admin-popup__icon" aria-hidden="true">
              <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path v-if="popup.genre === 'success'" d="M6 12.5l4 4 8-9" />
                <path v-else-if="popup.genre === 'error'" d="M16 8l-8 8M8 8l8 8" />
                <path v-else-if="popup.genre === 'danger'" d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6" />
                <path v-else d="M12 17v-6M12 7h.01" />
              </svg>
            </span>
            <h2 id="admin-popup-titre" class="admin-popup__title">{{ popup.titre }}</h2>
            <p v-if="popup.texte" id="admin-popup-texte" class="admin-popup__text">{{ popup.texte }}</p>
            <div class="admin-popup__actions">
              <template v-if="popup.confirmer">
                <button type="button" class="btn btn-neutral" :disabled="popupEnCours" @click="fermerPopup">Annuler</button>
                <button type="button" class="btn admin-popup__danger" :disabled="popupEnCours" autofocus @click="validerPopup">{{ popup.confirmer }}</button>
              </template>
              <button v-else type="button" class="btn btn-primary" autofocus @click="fermerPopup">OK</button>
            </div>
          </div>
        </div>
      </Transition>
    </div>
  </div>
</template>
