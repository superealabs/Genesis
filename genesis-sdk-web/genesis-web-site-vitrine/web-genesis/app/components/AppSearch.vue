<script setup lang="ts">
// Styles : assets/css/search.css
import '~/assets/css/search.css'
// Barre « Rechercher » : toute la logique est dans services/ui/AppSearch.ts
import { useAppSearch } from '~/services/ui/AppSearch'

const { loading, failed, open, query, active, input, list, isMac, showingRecent, groups, hits, show, hide, go, onKeydown, forgetRecent } = useAppSearch()
</script>

<template>
  <button class="search-btn" type="button" aria-label="Rechercher (Ctrl K)" @click="show">
    <svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M10 2a8 8 0 0 1 6.32 12.9l5.39 5.4-1.41 1.4-5.4-5.39A8 8 0 1 1 10 2zm0 2a6 6 0 1 0 0 12 6 6 0 0 0 0-12z" /></svg>
    <span class="search-btn__label">Rechercher</span>
    <span class="search-btn__keys" aria-hidden="true"><kbd>{{ isMac ? '⌘' : 'Ctrl' }}</kbd><kbd>K</kbd></span>
  </button>

  <Teleport to="body">
    <div v-if="open" class="search-overlay" @mousedown.self="hide">
      <div class="search-modal" role="dialog" aria-modal="true" aria-label="Rechercher dans le site">
        <div class="search-modal__field">
          <svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M10 2a8 8 0 0 1 6.32 12.9l5.39 5.4-1.41 1.4-5.4-5.39A8 8 0 1 1 10 2zm0 2a6 6 0 1 0 0 12 6 6 0 0 0 0-12z" /></svg>
          <input
            ref="input" v-model="query" type="search" placeholder="Rechercher dans la documentation"
            autocomplete="off" spellcheck="false" role="combobox" aria-expanded="true"
            aria-controls="search-results" :aria-activedescendant="hits.length ? `search-hit-${active}` : undefined"
            @keydown="onKeydown"
          >
          <button type="button" class="search-modal__close" @click="hide">Annuler</button>
        </div>

        <div id="search-results" ref="list" class="search-modal__body" role="listbox">
          <p v-if="loading" class="search-modal__info">Chargement de l'index…</p>
          <p v-else-if="failed" class="search-modal__info">La recherche est indisponible pour le moment.</p>
          <p v-else-if="showingRecent && !hits.length" class="search-modal__info">Tapez un mot : page, titre ou texte.</p>
          <p v-else-if="!hits.length" class="search-modal__info">Aucun résultat pour « <strong>{{ query }}</strong> ».</p>

          <template v-else>
            <div v-if="showingRecent" class="search-group__title search-group__title--row">
              <span>Récentes</span>
              <button type="button" @click="forgetRecent">Effacer</button>
            </div>
            <section v-for="g in groups" :key="g.section" class="search-group">
              <p v-if="!showingRecent" class="search-group__title">{{ g.section }}</p>
              <a
                v-for="{ hit, i } in g.items" :id="`search-hit-${i}`" :key="hit.key + hit.to" :data-i="i"
                :href="hit.to" class="search-hit" :class="{ 'is-active': i === active }" role="option" :aria-selected="i === active"
                @click.prevent="go(hit)" @mousemove="active = i"
              >
                <span class="search-hit__icon" aria-hidden="true">{{ hit.heading ? '#' : '¶' }}</span>
                <span class="search-hit__main">
                  <span class="search-hit__title" v-html="hit.title" />
                  <span v-if="hit.heading" class="search-hit__page">{{ hit.page }}</span>
                  <span v-if="hit.snippet" class="search-hit__text" v-html="hit.snippet" />
                </span>
                <span class="search-hit__enter" aria-hidden="true">↵</span>
              </a>
            </section>
          </template>
        </div>

        <footer class="search-modal__footer">
          <span><kbd>↵</kbd> ouvrir</span>
          <span><kbd>↑</kbd><kbd>↓</kbd> choisir</span>
          <span><kbd>Échap</kbd> fermer</span>
        </footer>
      </div>
    </div>
  </Teleport>
</template>
