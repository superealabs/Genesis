<script setup lang="ts">
// Page dont le texte est dans un fichier HTML (une version par langue) : services/ui/CmsPage.ts
import { useCmsPage } from '~/services/ui/CmsPage'
const props = defineProps<{ route: string }>()
const { page } = await useCmsPage(props)
</script>

<template>
  <main v-if="page?.layout === 'full'" id="contenu">
    <PageRenderer :html="page.html" />
  </main>
  <DocsShell v-else-if="page" :key="`${route}-${page.html.length}`" :crumb="page.crumb" :title="page.title">
    <PageRenderer :html="page.html" />
  </DocsShell>
</template>
