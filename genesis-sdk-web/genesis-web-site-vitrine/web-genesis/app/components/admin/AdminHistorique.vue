<script setup lang="ts">
// Historique des modifications (t_trace_modif_admin) : filtres, tableau, détail de l'élément modifié
import { useAdmin } from '~/services/ui/AdminContext'

const {
  TABLES_TRACEES, filtres, statuts, traces, element, chargerTraces, effacerFiltres, voirElement, dateLisible
} = useAdmin()
</script>

<template>
  <section>
    <form class="admin__filters" @submit.prevent="chargerTraces">
      <label class="field"><span>Table</span>
        <select v-model="filtres.pageModif"><option value="">Toutes</option><option v-for="t in TABLES_TRACEES" :key="t" :value="t">{{ t }}</option></select>
      </label>
      <label class="field"><span>Action</span>
        <select v-model="filtres.status"><option value="">Toutes</option><option v-for="s in statuts" :key="s.id" :value="s.nom">{{ s.nom }}</option></select>
      </label>
      <label class="field"><span>Admin (email)</span><input v-model="filtres.email" type="search"></label>
      <label class="field"><span>Du</span><input v-model="filtres.debut" type="date"></label>
      <label class="field"><span>Au</span><input v-model="filtres.fin" type="date"></label>
      <div class="admin__filters-actions">
        <button class="btn btn-primary" type="submit">Filtrer</button>
        <button class="btn btn-secondary" type="button" @click="effacerFiltres">Effacer</button>
      </div>
    </form>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Date</th><th>Admin</th><th>Action</th><th>Table</th><th>Id</th><th>Description</th><th /></tr></thead>
        <tbody>
          <tr v-for="t in traces" :key="t.id">
            <td>{{ dateLisible(t.date) }}</td><td>{{ t.admin?.email || '—' }}</td><td><b>{{ t.status?.nom }}</b></td>
            <td><code>{{ t.pageModif }}</code></td><td>{{ t.idContentOrEquipe ?? '—' }}</td><td class="admin__cell">{{ t.description }}</td>
            <td class="admin__actions"><button v-if="t.idContentOrEquipe && (t.pageModif === 't_content' || t.pageModif === 't_equipe')" class="btn btn-secondary" type="button" @click="voirElement(t)">Voir</button></td>
          </tr>
          <tr v-if="!traces.length"><td colspan="7" class="muted">Aucune modification.</td></tr>
        </tbody>
      </table>
    </div>
    <div v-if="element" class="card admin__form">
      <h3>{{ element.trace.pageModif }} #{{ element.trace.idContentOrEquipe }}</h3>
      <pre v-if="element.data" class="admin__json">{{ element.data }}</pre>
      <p v-else class="muted">Élément introuvable : il a été supprimé depuis.</p>
      <button class="btn btn-secondary" type="button" style="align-self:flex-start" @click="element = null">Fermer</button>
    </div>
  </section>
</template>
