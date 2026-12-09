<script setup lang="ts">
// Listes en cartes (moodboard « card listing ») : recherche, filtre par navbar, cartes modifier / supprimer
import { useAdmin } from '~/services/ui/AdminContext'

const { ICONES_ADMIN, tabCourant, recherche, filtresNavbar, filtreNavbar, cartes, edit, del } = useAdmin()
</script>

<template>
  <div class="adm__tools">
    <label class="adm__search">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.recherche" /></svg>
      <span class="sr-only">Rechercher</span>
      <input v-model="recherche" type="search" :placeholder="`Rechercher dans ${tabCourant.label.toLowerCase()}…`">
    </label>
  </div>
  <div v-if="filtresNavbar.length" class="adm__chips" role="group" aria-label="Filtrer par navbar">
    <button
      v-for="f in filtresNavbar" :key="f.nom" type="button" class="adm__chip"
      :aria-pressed="filtreNavbar === f.id" @click="filtreNavbar = f.id"
    >
      {{ f.nom }}<b>{{ f.nb }}</b>
    </button>
  </div>

  <div class="adm__grid">
    <article v-for="c in cartes" :key="c.cle" class="pc">
      <div class="pc__top">
        <img v-if="c.photo" class="pc__photo" :src="c.photo" alt="">
        <span v-else-if="c.initiales" class="pc__ico pc__ico--pri pc__ico--txt">{{ c.initiales }}</span>
        <span v-else class="pc__ico" :class="`pc__ico--${c.ton}`">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="c.icone" /></svg>
        </span>
        <div class="pc__tools">
          <button type="button" class="pc__rond pc__rond--edit" :aria-label="`Modifier ${c.titre}`" title="Modifier" @click="edit(c.row)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.modifier" /></svg>
          </button>
          <button type="button" class="pc__rond pc__rond--del" :aria-label="`Supprimer ${c.titre}`" title="Supprimer" @click="del(c.row)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.supprimer" /></svg>
          </button>
        </div>
      </div>
      <h3>{{ c.titre }}</h3>
      <p class="pc__desc">
        <span v-for="(l, i) in c.lignes" :key="i" :class="{ 'pc__vert': l.vert }">{{ l.texte }}</span>
      </p>
      <a v-if="c.lien" class="pc__pill" :href="c.lien" target="_blank" rel="noopener">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.voir" /></svg>{{ c.action }}
      </a>
      <button v-else type="button" class="pc__pill" @click="edit(c.row)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="ICONES_ADMIN.modifier" /></svg>{{ c.action }}
      </button>
    </article>
  </div>
  <p v-if="!cartes.length" class="adm__vide">{{ recherche ? `Aucun résultat pour « ${recherche} ».` : 'Rien pour le moment : cliquez sur « Ajouter ».' }}</p>
</template>
