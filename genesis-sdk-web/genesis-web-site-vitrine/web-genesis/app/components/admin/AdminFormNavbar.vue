<script setup lang="ts">
// Formulaire d'une rubrique du menu (t_navbar).
// « Nom » = nom technique (Docs, Playground…) ; un nom affiché par langue est enregistré dans t_navbar.noms.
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
    <label v-for="l in langues" :key="l.code" class="field">
      <span>Nom affiché ({{ l.nom || l.code }})</span>
      <input :value="nomExact(form, l.code)" :placeholder="form.nom" @input="definirNom(form, l.code, ($event.target as HTMLInputElement).value)">
    </label>
  </div>
</template>
