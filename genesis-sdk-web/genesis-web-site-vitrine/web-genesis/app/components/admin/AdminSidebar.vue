<script setup lang="ts">
// Menu de gauche : onglets par groupe, voir le site, se déconnecter
import { useAdmin } from '~/services/ui/AdminContext'

const { ICONES_ADMIN, menuOuvert, groupes, tabCourant, choisirTab, logout } = useAdmin()
</script>

<template>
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
</template>
