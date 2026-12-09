<script setup lang="ts">
// Description de l'onglet, bouton « Ajouter », messages d'erreur et de succès
import { useAdmin } from '~/services/ui/AdminContext'

const { ICONES_ADMIN, tabCourant, estListe, form, edit, error, message } = useAdmin()
</script>

<template>
  <div class="adm__intro">
    <p>{{ tabCourant.description }}</p>
    <button v-if="estListe && !form" class="btn btn-primary" type="button" @click="edit()">
      <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path :d="ICONES_ADMIN.ajouter" /></svg>Ajouter
    </button>
  </div>
  <p v-if="error" class="admin__error" role="alert">{{ error }}</p>
  <p v-if="message" class="admin__message" role="status">{{ message }}</p>
</template>
