<template>
  <GenesisCollectionLayout
    :title="title"
    :searchValue="searchQuery"
    :displayMode="displayMode"
    @update:searchValue="$emit('update:searchValue', $event)"
    @update:displayMode="$emit('update:displayMode', $event)"
    :mode="compareMode"
    @update:mode="$emit('update:mode', $event)"
    :searchPlaceholder="searchPlaceholder"
    :showBackButton="showBackButton"
    :showFilter="true" 
    @openFilter="$emit('openFilter')"
    :showSort="false"
    :showCarousel="true"
    @back="$emit('back')"
    :replaceOptions="replaceOptions"
    :showReplacePopup="showReplacePopup"
    :mouseX="mouseX"
    :mouseY="mouseY"
    @select-replace="$emit('select-replace', $event)"
    @close-replace="$emit('close-replace')"
    :isLoading="isLoading"
    
    :can-compare="canCompare"
    :compare-count="compareCount"
    :comparing="comparing"
    @compare="$emit('compare')"
    @close-compare="$emit('close-compare')"
  >
    <!-- Dropdown de regroupement -->
    <template #custom-menu>
      <GenesisDropdown
        v-if="databaseGroupOptions && databaseGroupOptions.length > 0"
        triggerVariant="secondary"
        trigger-size="lg"
        is-perspective
      >
        <template #triggerIcon>
          <IconCategory />
        </template>
        
        <template #default="{ close }">
          <div class="flex flex-col gap-1 p-1 min-w-[180px]">
            <button
              v-for="opt in databaseGroupOptions"
              :key="String(opt.value ?? 'null')"
              class="w-full text-left px-3 py-2 text-sm rounded hover:bg-bg-secondary transition-colors flex items-center justify-between"
              :class="groupBy === opt.value ? 'bg-bg-secondary font-medium text-text' : 'text-muted'"
              @click="handleUpdateGroupBy(opt.value); close()"
            >
              {{ opt.label }}
              <IconCheck v-if="groupBy === opt.value" class="w-4 h-4 text-primary shrink-0" />
            </button>
          </div>
        </template>
      </GenesisDropdown>
    </template>

    <DatabaseList
      :engines="engines"
      :selectedId="selectedId"
      :display="displayMode"
      :databaseSlots="databaseSlots"
      :group-by="groupBy"
      :group-options="databaseGroupOptions"
      @select="(engine, ev) => $emit('select', engine, ev)"
      @info="(engine: DatabaseEngineDto) => $emit('info', engine)" 
      @update:group-by="handleUpdateGroupBy"
    />

    <!--  Slot pour la vue de comparaison -->
    <template #comparator>
      <GenesisItemComparator
        :editors="comparatorEditors"
        :initial-editor-ids="comparatorEditorIds"
        @close="$emit('close-compare')"
      />
    </template>
  </GenesisCollectionLayout>

  <!--  AJOUT : Popup de Filtres -->
  <BaseFormPopup
    v-if="isFilterOpen"
    title="Filtres des Moteurs de Base de Données"
    size="lg"
    @close="$emit('closeFilter')"
  >
    <DatabaseFilter
      :engines="allEngines ?? engines"      
      :filters="filters"
      @update:filters="$emit('update:filters', $event)"
      @close="$emit('closeFilter')" 
    />
  </BaseFormPopup>

  <!--  Popup d'affichage des détails du moteur sélectionné -->
  <BaseFormPopup
    v-if="detailEngine"
    title="Détails du moteur"
    size="lg"
    @close="$emit('close-detail')"
  >
    <DatabaseDetails 
      :engine="detailEngine" 
    />
  </BaseFormPopup>
</template>

<script setup lang="ts">
import type { DatabaseEngineDto } from '@genesis-labs/shared-types';
import type { DisplayMode } from '@genesis-labs/web-core/core/components/layouts/display/items/GenesisItem.types.ts';
import type { SelectionOption } from '@genesis-labs/web-core/core/components/layouts/Popup/SimpleSelectionPopup.vue';
import type { PanelEditorDefinition } from '@genesis-labs/web-core/core/composables/ux/UseGenesisPanel';

import DatabaseList from './DatabaseList.vue';
import DatabaseDetails from './DatabaseDetails.vue';
import DatabaseFilter from './DatabaseFilter.vue'; //  AJOUT (à créer si ce n'est pas fait)

import GenesisCollectionLayout from '@genesis-labs/web-core/core/components/layouts/GenesisCollectionLayout.vue';
import GenesisItemComparator from '@genesis-labs/web-core/core/components/layouts/GenesisItemComparator.vue';
import BaseFormPopup from '@genesis-labs/web-core/core/components/layouts/Popup/BaseFormPopup.vue';

import GenesisDropdown from '@genesis-labs/web-core/core/components/ui/dropdown/GenesisDropdown.vue';
import IconCategory from '@genesis-labs/web-core/core/components/ui/icons/IconCategory.vue';
import IconCheck from '@genesis-labs/web-core/core/components/ui/icons/IconCheck.vue';

// ============================================================================
// 1. INTERFACE DES PROPS
// ============================================================================
export interface DatabaseLayoutProps {
  title?: string;
  searchQuery?: string;          //  AJOUT
  displayMode: DisplayMode;
  compareMode: 'selection' | 'compare';
  searchPlaceholder?: string;
  showBackButton?: boolean;
  engines: DatabaseEngineDto[];
  allEngines?: DatabaseEngineDto[]; //  AJOUT (pour le popup de filtre)
  selectedId?: number;
  databaseSlots: Map<number, string>;
  replaceOptions: SelectionOption[];
  showReplacePopup: boolean;
  mouseX: number | null;
  mouseY: number | null;
  filters?: any;                 //  AJOUT
  isFilterOpen?: boolean;        //  AJOUT
  isLoading: boolean;
  detailEngine?: DatabaseEngineDto | null;
  
  groupBy?: keyof DatabaseEngineDto | null;
  
  canCompare?: boolean;
  compareCount?: number;
  comparing?: boolean;
  comparatorEditors?: PanelEditorDefinition[];
  comparatorEditorIds?: string[];
}

withDefaults(defineProps<DatabaseLayoutProps>(), {
  title: 'Base de Données',
  searchPlaceholder: 'Rechercher un moteur...',
  showBackButton: true,
  isLoading: false,
  detailEngine: null,
  groupBy: null,
  isFilterOpen: false,           //  AJOUT
  canCompare: false,
  compareCount: 0,
  comparing: false,
  comparatorEditors: () => [],
  comparatorEditorIds: () => []
});

// ============================================================================
// 2. EMITS
// ============================================================================
const emit = defineEmits<{
  'back': [];
  'openFilter': [];              //  AJOUT
  'closeFilter': [];             //  AJOUT
  'close-detail': [];
  'update:searchValue': [value: string]; //  AJOUT
  'update:displayMode': [mode: DisplayMode];
  'update:mode': [mode: 'selection' | 'compare'];
  'update:filters': [filters: any];      //  AJOUT
  'select-replace': [slotId: string | number];
  'close-replace': [];
  'select': [engine: DatabaseEngineDto, event?: MouseEvent];
  'info': [engine: DatabaseEngineDto];
  'compare': [];
  'close-compare': [];
  'update:groupBy': [value: string | null];
}>();

// ============================================================================
// 3. CONSTANTES & HANDLERS
// ============================================================================
const databaseGroupOptions: { label: string; value: keyof DatabaseEngineDto | null }[] = [
  { label: 'Tous les moteurs', value: null }
];

function handleUpdateGroupBy(value: keyof DatabaseEngineDto | null) {
  emit('update:groupBy', value as string | null);
}
</script>