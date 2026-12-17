<template>
    <div class="space-y-4">
        
        <!-- ═══ PLACEHOLDER : Futurs champs de filtres ═══ -->
        <!-- 
          Quand tu seras prêt à ajouter des filtres, duplique ce bloc GenesisDisclosure 
          et ajoute des GenesisInput type="checkbox-3-state" à l'intérieur, 
          exactement comme dans FrameworkFilter.vue.
        -->
        <div class="text-sm text-muted py-4 text-center italic">
            Aucun filtre configuré pour le moment.
        </div>

        <!-- Exemple de structure pour plus tard :
        <GenesisDisclosure title="Fournisseur (Vendor)" default-open :variant="'transparent'">
            <div class="grid grid-cols-2 md:grid-cols-4 gap-3 pt-2">
                <GenesisInput
                    v-for="vendor in availableVendors"
                    :key="vendor"
                    type="checkbox-3-state"
                    :modelValue="filters.names[vendor]"
                    :label="vendor"
                    size="lg"
                    @update:modelValue="updateFilterState('names', vendor, $event)"
                />
            </div>
        </GenesisDisclosure>
        -->

        <!-- ═══ Actions ═══ -->
        <div class="flex gap-2 pt-4 border-t border-bg-neutral-genesis">
            <GenesisButton variant="secondary" size="md" :fillWidth="true" @click.stop="resetFilters">
                Réinitialiser
            </GenesisButton>
            <GenesisButton variant="primary" size="md" :fillWidth="true" @click.stop="apply">
                Appliquer
            </GenesisButton>
        </div>
    </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import type { DatabaseEngineDto } from '@genesis-labs/shared-types';
import type { DatabaseFilterState } from '../store/useDatabase.store';

import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue';
// import GenesisDisclosure from '@genesis-labs/web-core/core/components/layouts/GenesisDisclosure.vue';
// import GenesisInput from '@genesis-labs/web-core/core/components/ui/inputs/GenesisInput.vue';

// ============================================================================
// 1. PROPS & EMITS
// ============================================================================
const props = defineProps<{
    engines: DatabaseEngineDto[];       // Liste complète (utile pour générer les options de filtre plus tard)
    filters?: Partial<DatabaseFilterState>;
}>();

const emit = defineEmits<{
    'update:filters': [filters: DatabaseFilterState];
    'close': [];
}>();

// ============================================================================
// 2. ÉTAT DES FILTRES
// ============================================================================
const filters = ref<DatabaseFilterState>({
    names: { ...props.filters?.names }
});

function emitFilters() {
    // On émet une copie profonde pour éviter les mutations directes du store
    emit('update:filters', JSON.parse(JSON.stringify(filters.value)));
}

// Fonction prête à être utilisée quand les champs seront ajoutés
// function updateFilterState(category: keyof DatabaseFilterState, key: string, value: 'checked' | 'refused' | 'indeterminate') {
//     if (!filters.value[category]) {
//         filters.value[category] = {};
//     }
//     (filters.value[category] as Record<string, any>)[key] = value;
// }

function resetFilters() {
    filters.value = {
        names: {}
    };
    emitFilters();
    emit('close');
}

function apply() {
    emitFilters();
    emit('close');
}
</script>