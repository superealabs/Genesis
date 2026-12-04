<script setup lang="ts">
// Contenu + « On this page » (plus de sidebar : les pages de la section sont dans le dropdown de la navbar).
// Logique : services/ui/DocsShell.ts
import { useDocsShell } from '~/services/ui/DocsShell'
const props = defineProps<{ crumb: string; title: string }>()
const { main, toc, active } = useDocsShell(props)
</script>

<template>
  <div class="docs" :class="{ 'docs--no-toc': !toc.length }">
    <main id="contenu" ref="main" class="content">
      <header class="banner"><span class="crumb">{{ crumb }}</span><h1>{{ title }}</h1><div class="banner__cut" /></header>
      <slot />
    </main>
    <aside v-if="toc.length" class="toc" aria-label="Sur cette page">
      <p class="toc__title">On this page</p>
      <a v-for="t in toc" :key="t.id" :href="`#${t.id}`" :class="{ active: active === t.id }">{{ t.text }}</a>
    </aside>
  </div>
</template>
