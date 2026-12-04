<script setup lang="ts">
// Rendu du HTML d'une page : services/ui/PageRenderer.ts
import TeamGrid from './TeamGrid.vue'
import CompatibilityTable from './CompatibilityTable.vue'
import FrameworkCatalog from './FrameworkCatalog.vue'
import type { Component } from 'vue'
import { usePageRenderer } from '~/services/ui/PageRenderer'

const props = defineProps<{ html: string }>()
const COMPONENTS: Record<string, Component> = { TeamGrid, CompatibilityTable, FrameworkCatalog }
const { segments, onClick } = await usePageRenderer(props)
</script>

<template>
  <div class="page-html" @click="onClick">
    <template v-for="(seg, i) in segments" :key="i">
      <div v-if="'html' in seg" class="page-html__part" v-html="seg.html" />
      <!-- Grille : chaque colonne est rendue par un PageRenderer (composants compris) -->
      <div v-else-if="'grid' in seg" class="page-grid" :data-cols="seg.grid" :style="{ '--cols': seg.grid }">
        <div v-for="(col, k) in seg.columns" :key="k" class="page-grid__col">
          <PageRenderer :html="col" />
        </div>
      </div>
      <component :is="COMPONENTS[seg.component]" v-else-if="COMPONENTS[seg.component]">
        <div v-if="seg.inner" v-html="seg.inner" />
      </component>
    </template>
  </div>
</template>
