<script setup lang="ts">
// Toutes les pages du site (docs, ecosystem, about...)
import { useSlugPage } from '~/services/ui/SlugPage'
const { path } = useSlugPage()
</script>

<template>
  <CmsPage :key="path" :route="path" />
</template>
