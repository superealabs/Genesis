<script setup lang="ts">
// Barre du haut : bouton menu (téléphone), titre de l'onglet, thème, admin connecté
import { useAdmin } from '~/services/ui/AdminContext'

const { ICONES_ADMIN, menuOuvert, tabCourant, themeLabel, themeIcone, toggleTheme, sessionEmail, initiale } = useAdmin()
</script>

<template>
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
</template>
