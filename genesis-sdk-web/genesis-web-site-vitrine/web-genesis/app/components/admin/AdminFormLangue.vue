<script setup lang="ts">
// Formulaire d'une langue (t_langue)
import { useAdmin } from '~/services/ui/AdminContext'

const { form } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une langue' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Code * (ex. FR, EN, MLG)</span><input v-model="form.nom" required maxlength="5"></label>
  </div>
</template>
