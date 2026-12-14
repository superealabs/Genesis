<script setup lang="ts">
import { useAdmin } from '~/services/ui/AdminContext'
import { nomExact, definirNom } from '~/utils/traductions'

const { form, langues } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter une navbar' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Nom technique *</span><input v-model="form.nom" required placeholder="Docs"></label>
    <label class="field"><span>Ordre *</span><input v-model="form.ordre" type="number" required></label>
  </div>
  <div class="admin__fields">
    <label v-for="l in langues" :key="l.nom" class="field">
      <span>Nom affiché ({{ l.nom }})</span>
      <input :value="nomExact(form, l.nom)" :placeholder="form.nom" @input="definirNom(form, l.nom, ($event.target as HTMLInputElement).value)">
    </label>
  </div>
</template>
