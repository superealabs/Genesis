<script setup lang="ts">
// Formulaire d'un membre de l'équipe (t_equipe)
import { useAdmin } from '~/services/ui/AdminContext'

const { form, upload } = useAdmin()
</script>

<template>
  <h3>{{ form.id ? `Modifier #${form.id}` : 'Ajouter un membre' }}</h3>
  <div class="admin__fields">
    <label class="field"><span>Nom *</span><input v-model="form.nom" required></label>
    <label class="field"><span>Prénom</span><input v-model="form.prenom"></label>
    <label class="field"><span>Poste</span><input v-model="form.poste"></label>
    <label class="field"><span>Email</span><input v-model="form.email" type="email"></label>
    <label class="field"><span>GitHub</span><input v-model="form.github" type="url"></label>
    <label class="field"><span>LinkedIn</span><input v-model="form.linkedin" type="url"></label>
    <label class="field"><span>Photo (chemin)</span><input v-model="form.photo" placeholder="/upload/images/..."><input type="file" accept="image/*" @change="upload('photo', 'image', $event)"></label>
  </div>
</template>
