<script setup lang="ts">
// Formulaire d'une langue (t_langue) : code (FR, EN…), nom affiché et drapeau
import { useAdmin } from '~/services/ui/AdminContext'

const { form, upload } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une langue' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Code * (ex. FR, EN, MLG)</span><input v-model="form.code" required maxlength="10" placeholder="EN"></label>
    <label class="field"><span>Nom affiché *</span><input v-model="form.nom" required maxlength="50" placeholder="English"></label>
  </div>
  <div class="admin__fields">
    <label class="field" style="grid-column: 1 / -1"><span>Drapeau (chemin de l'image)</span>
      <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center">
        <LangueDrapeau :langue="form" />
        <input v-model="form.drapeau" placeholder="/assets/img/drapeaux/en.svg" style="flex:1 1 220px">
        <input type="file" accept="image/*,.svg" @change="upload('drapeau', 'image', $event)">
      </div>
    </label>
  </div>
  <p class="admin__note">Le code sert dans l'adresse du site (/{{ (form.code || 'en').toLowerCase() }}/…) et dans les dossiers des pages (/upload/navbar/{{ (form.code || 'EN').toUpperCase() }}/). Ne le changez pas si des pages existent déjà dans cette langue.</p>
</template>
