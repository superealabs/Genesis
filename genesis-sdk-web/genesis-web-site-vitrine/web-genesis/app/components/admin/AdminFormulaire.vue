<script setup lang="ts">
// Formulaire d'ajout / modification : choisit le bon formulaire selon l'onglet, puis Enregistrer / Fermer / Voir la page
import { useAdmin } from '~/services/ui/AdminContext'

const { tab, form, save } = useAdmin()
</script>

<template>
  <form class="card admin__form" @submit.prevent="save">
    <AdminFormEquipe v-if="tab === 'equipe'" />
    <AdminFormNavbar v-else-if="tab === 'navbar'" />
    <AdminFormLangue v-else-if="tab === 'langue'" />
    <AdminFormCharte v-else-if="tab === 'charte'" />
    <!-- Contenus et page d'accueil : éditeur de page -->
    <AdminFormPage v-else />

    <div style="display:flex;gap:8px;align-items:center;margin-top:12px">
      <button class="btn btn-primary" type="submit">Enregistrer</button>
      <button v-if="tab !== 'accueil'" class="btn btn-secondary" type="button" @click="form = null">Fermer</button>
      <NuxtLink v-if="tab === 'accueil' || form.id" class="btn" :to="tab === 'accueil' ? '/' : form.route" target="_blank">Voir la page</NuxtLink>
    </div>
  </form>
</template>
