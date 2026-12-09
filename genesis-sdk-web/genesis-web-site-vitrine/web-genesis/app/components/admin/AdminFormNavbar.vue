<script setup lang="ts">
// Formulaire d'une rubrique du menu (t_navbar)
import { useAdmin } from '~/services/ui/AdminContext'

const { form } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une navbar' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Nom *</span><input v-model="form.nom" required></label>
    <label class="field"><span>Ordre *</span><input v-model="form.ordre" type="number" required></label>
  </div>
</template>
