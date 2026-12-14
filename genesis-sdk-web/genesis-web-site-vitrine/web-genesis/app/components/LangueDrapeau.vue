<script setup lang="ts">
// Drapeau d'une langue : l'image enregistrée dans t_langue.drapeau.
// Sans image, une pastille avec le code de la langue (FR, EN…).
import type { Langue } from '~/services/Langue'
defineProps<{ langue?: Langue | null }>()
</script>

<template>
  <img
    v-if="langue?.drapeau" :src="langue.drapeau" alt="" aria-hidden="true"
    class="h-3 w-[18px] shrink-0 rounded-[2px] object-cover ring-1 ring-black/10"
  >
  <span v-else class="inline-grid h-3 min-w-[18px] place-items-center rounded-[2px] bg-g-line px-0.5 text-[8px] leading-none" aria-hidden="true">{{ langue?.code ?? '?' }}</span>
</template>
