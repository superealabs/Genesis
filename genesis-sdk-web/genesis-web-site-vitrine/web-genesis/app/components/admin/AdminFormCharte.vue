<script setup lang="ts">
// Formulaire d'une charte graphique (t_charte_graphique)
import { useAdmin } from '~/services/ui/AdminContext'

const { form, upload } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une charte' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Fichier (chemin) *</span><input v-model="form.file" required placeholder="/upload/icon/..."><input type="file" accept=".pdf,image/*" @change="upload('file', 'document', $event)"></label>
    <label class="field"><span>Version</span><input v-model="form.version"></label>
    <label class="field"><span>Date d’ajout</span><input v-model="form.dateAjout" type="date"></label>
  </div>
</template>
