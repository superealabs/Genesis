<script setup lang="ts">
// Petit drapeau d'une langue (SVG) : FR = France, EN = Royaume-Uni, MLG = Madagascar ; sinon une pastille avec le code
defineProps<{ langue: string }>()
</script>

<template>
  <svg v-if="langue === 'FR'" class="h-3 w-[18px] shrink-0 rounded-[2px] ring-1 ring-black/10" viewBox="0 0 3 2" aria-hidden="true">
    <rect width="1" height="2" fill="#002654" /><rect x="1" width="1" height="2" fill="#fff" /><rect x="2" width="1" height="2" fill="#ce1126" />
  </svg>
  <svg v-else-if="langue === 'EN'" class="h-3 w-[18px] shrink-0 rounded-[2px] ring-1 ring-black/10" viewBox="0 0 60 30" aria-hidden="true">
    <clipPath id="drapeau-uk"><path d="M30 15h30v15zv15H0zH0V0zV0h30z" /></clipPath>
    <path d="M0 0v30h60V0z" fill="#012169" />
    <path d="M0 0l60 30m0-30L0 30" stroke="#fff" stroke-width="6" />
    <path d="M0 0l60 30m0-30L0 30" clip-path="url(#drapeau-uk)" stroke="#C8102E" stroke-width="4" />
    <path d="M30 0v30M0 15h60" stroke="#fff" stroke-width="10" />
    <path d="M30 0v30M0 15h60" stroke="#C8102E" stroke-width="6" />
  </svg>
  <svg v-else-if="langue === 'MLG'" class="h-3 w-[18px] shrink-0 rounded-[2px] ring-1 ring-black/10" viewBox="0 0 3 2" aria-hidden="true">
    <rect width="3" height="1" fill="#fc3d32" /><rect y="1" width="3" height="1" fill="#007e3a" /><rect width="1" height="2" fill="#fff" />
  </svg>
  <span v-else class="inline-grid h-3 min-w-[18px] place-items-center rounded-[2px] bg-g-line px-0.5 text-[8px] leading-none" aria-hidden="true">{{ langue }}</span>
</template>
