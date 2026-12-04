<script setup lang="ts">
// Thème appliqué sur <html data-theme="..."> depuis l'état (cookie) : rendu serveur et navigateur identiques
import { useTheme } from '~/services/ui/Theme'
const { theme } = useTheme()
useHead({ htmlAttrs: { 'data-theme': theme } })
</script>

<template>
  <NuxtLayout>
    <NuxtPage />
  </NuxtLayout>
</template>