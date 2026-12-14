<script setup lang="ts">
// Sélecteur de langue : drapeau et nom viennent de t_langue (code, nom, drapeau), rien n'est écrit en dur.
// Un champ de recherche filtre la liste pendant la frappe (autocomplétion) : code ou nom, sans tenir compte des accents.
// Clavier : flèches haut / bas, Entrée pour choisir, Échap pour fermer.
import { useLangue, useTextes } from '~/services/ui/Langue'
import type { Langue } from '~/services/Langue'

const { langue, langues } = useLangue()
const { t } = useTextes()
const ouvert = ref(false)
const recherche = ref('')
const surligne = ref(0)
const racine = ref<HTMLElement | null>(null)
const champ = ref<HTMLInputElement | null>(null)

/** Langue affichée sur le bouton */
const actuelle = computed<Langue>(() => langues.value?.find(l => l.code === langue.value) ?? { code: langue.value })
const simplifier = (s: string) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
const nomDe = (l: Langue) => l.nom || l.code

/** Langues qui correspondent à la recherche ; celles dont le nom commence par le texte tapé d'abord */
const resultats = computed<Langue[]>(() => {
  const q = simplifier(recherche.value.trim())
  const liste = langues.value ?? []
  if (!q) return liste
  const commence = (l: Langue) => simplifier(nomDe(l)).startsWith(q) || simplifier(l.code).startsWith(q)
  return liste
    .filter(l => simplifier(`${l.code} ${l.nom ?? ''}`).includes(q))
    .sort((a, b) => Number(commence(b)) - Number(commence(a)))
})
watch(recherche, () => { surligne.value = 0 })

function ouvrir() {
  recherche.value = ''
  ouvert.value = true
  surligne.value = Math.max(0, resultats.value.findIndex(l => l.code === langue.value))
  nextTick(() => champ.value?.focus())
}
function fermer() { ouvert.value = false }
function basculer() { if (ouvert.value) fermer(); else ouvrir() }
function choisir(code: string) {
  langue.value = code
  fermer()
}
function clavier(e: KeyboardEvent) {
  if (e.key === 'Escape') { fermer(); return }
  if (!ouvert.value) return
  const n = resultats.value.length
  if (e.key === 'ArrowDown') { e.preventDefault(); if (n) surligne.value = (surligne.value + 1) % n }
  else if (e.key === 'ArrowUp') { e.preventDefault(); if (n) surligne.value = (surligne.value - 1 + n) % n }
  else if (e.key === 'Enter') { e.preventDefault(); const l = resultats.value[surligne.value]; if (l) choisir(l.code) }
}
function clicDehors(e: PointerEvent) {
  if (racine.value && !racine.value.contains(e.target as Node)) fermer()
}
onMounted(() => document.addEventListener('pointerdown', clicDehors))
onBeforeUnmount(() => document.removeEventListener('pointerdown', clicDehors))
</script>

<template>
  <div ref="racine" class="relative" @keydown="clavier">
    <button
      type="button" :title="t('langueContenu')" :aria-label="t('langueContenu')" aria-haspopup="listbox" :aria-expanded="ouvert"
      class="inline-flex h-8 cursor-pointer items-center gap-1.5 rounded-lg border border-g-line bg-transparent px-2 font-g-body text-xs font-medium text-g-text-muted hover:bg-g-hover hover:text-g-text"
      @click="basculer"
    >
      <LangueDrapeau :langue="actuelle" />
      <span>{{ actuelle.code }}</span>
      <svg class="size-3 fill-current opacity-70 transition-transform duration-200" :class="{ 'rotate-180': ouvert }" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15.6 5.4 9 6.8 7.6 12 12.8l5.2-5.2L18.6 9z" /></svg>
    </button>

    <Transition
      enter-active-class="transition duration-150 ease-out" enter-from-class="opacity-0 -translate-y-1"
      leave-active-class="transition duration-100 ease-in" leave-to-class="opacity-0 -translate-y-1"
    >
      <div
        v-show="ouvert"
        class="absolute right-0 top-full z-50 mt-2 w-52 rounded-xl border border-b-4 border-g-line border-b-g-neutral-shadow bg-g-surface p-1.5 shadow-lg"
      >
        <input
          ref="champ" v-model="recherche" type="search" autocomplete="off" spellcheck="false"
          role="combobox" aria-autocomplete="list" aria-controls="liste-langues" :aria-expanded="ouvert"
          :aria-activedescendant="resultats[surligne] ? `langue-${resultats[surligne]!.code}` : undefined"
          :placeholder="t('rechercherLangue')" :aria-label="t('rechercherLangue')"
          class="mb-1.5 h-8 w-full rounded-lg border border-g-line bg-transparent px-2.5 font-g-body text-[13px] text-g-text outline-none placeholder:text-g-text-muted focus:border-g-primary"
        >
        <ul id="liste-langues" role="listbox" :aria-label="t('langueContenu')" class="m-0 max-h-60 list-none overflow-y-auto p-0">
          <li v-for="(l, i) in resultats" :id="`langue-${l.code}`" :key="l.code">
            <button
              type="button" role="option" :aria-selected="l.code === langue" tabindex="-1"
              class="flex w-full cursor-pointer items-center gap-2 rounded-lg border-0 px-2.5 py-2 text-left font-g-body text-[13px] font-medium"
              :class="l.code === langue ? 'bg-g-primary text-g-primary-text'
                : i === surligne ? 'bg-g-secondary-bg text-g-secondary' : 'bg-transparent text-g-menu-text hover:bg-g-secondary-bg hover:text-g-secondary'"
              @click="choisir(l.code)" @mouseenter="surligne = i"
            >
              <LangueDrapeau :langue="l" />
              <span class="flex-1">{{ nomDe(l) }}</span>
              <span class="text-[11px] opacity-60">{{ l.code }}</span>
            </button>
          </li>
          <li v-if="!resultats.length" class="px-2.5 py-2 font-g-body text-[13px] text-g-text-muted">{{ t('aucuneLangue') }}</li>
        </ul>
      </div>
    </Transition>
  </div>
</template>
