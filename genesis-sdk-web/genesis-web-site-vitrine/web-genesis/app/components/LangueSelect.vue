<script setup lang="ts">
// Sélecteur de langue avec drapeaux (FR, EN ; les autres langues de t_langue affichent leur code).
// Les drapeaux sont dessinés en SVG : les émojis drapeaux ne s'affichent pas sous Windows.
import { useLangue, useTextes } from '~/services/ui/Langue'
import { NOM_LANGUE } from '~/utils/traductions'

const { langue, langues } = useLangue()
const { t } = useTextes()
const ouvert = ref(false)
const racine = ref<HTMLElement | null>(null)

function choisir(nom: string) {
  langue.value = nom
  ouvert.value = false
}
function clavier(e: KeyboardEvent) {
  if (e.key === 'Escape') ouvert.value = false
}
function clicDehors(e: PointerEvent) {
  if (racine.value && !racine.value.contains(e.target as Node)) ouvert.value = false
}
onMounted(() => document.addEventListener('pointerdown', clicDehors))
onBeforeUnmount(() => document.removeEventListener('pointerdown', clicDehors))
</script>

<template>
  <div ref="racine" class="relative" @keydown="clavier">
    <button
      type="button" :title="t('langueContenu')" :aria-label="t('langueContenu')" aria-haspopup="listbox" :aria-expanded="ouvert"
      class="inline-flex h-8 cursor-pointer items-center gap-1.5 rounded-lg border border-g-line bg-transparent px-2 font-g-body text-xs font-medium text-g-text-muted hover:bg-g-hover hover:text-g-text"
      @click="ouvert = !ouvert"
    >
      <LangueDrapeau :langue="langue" />
      <span>{{ langue }}</span>
      <svg class="size-3 fill-current opacity-70 transition-transform duration-200" :class="{ 'rotate-180': ouvert }" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15.6 5.4 9 6.8 7.6 12 12.8l5.2-5.2L18.6 9z" /></svg>
    </button>

    <Transition
      enter-active-class="transition duration-150 ease-out" enter-from-class="opacity-0 -translate-y-1"
      leave-active-class="transition duration-100 ease-in" leave-to-class="opacity-0 -translate-y-1"
    >
      <ul
        v-show="ouvert" role="listbox" :aria-label="t('langueContenu')"
        class="absolute right-0 top-full z-50 m-0 mt-2 w-40 list-none rounded-xl border border-b-4 border-g-line border-b-g-neutral-shadow bg-g-surface p-1.5 shadow-lg"
      >
        <li v-for="l in langues" :key="l.nom">
          <button
            type="button" role="option" :aria-selected="l.nom === langue"
            class="flex w-full cursor-pointer items-center gap-2 rounded-lg border-0 px-2.5 py-2 text-left font-g-body text-[13px] font-medium"
            :class="l.nom === langue ? 'bg-g-primary text-g-primary-text' : 'bg-transparent text-g-menu-text hover:bg-g-secondary-bg hover:text-g-secondary'"
            @click="choisir(l.nom)"
          >
            <LangueDrapeau :langue="l.nom" />
            <span>{{ NOM_LANGUE[l.nom] ?? l.nom }}</span>
          </button>
        </li>
      </ul>
    </Transition>
  </div>
</template>
