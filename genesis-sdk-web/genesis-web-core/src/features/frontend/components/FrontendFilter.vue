<template>
    <div class="space-y-4">
        <div class="text-sm text-muted py-4 text-center italic">
            Aucun filtre configuré pour le moment.
        </div>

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
import type { FrontendFilterState } from '../store/useFrontend.store';
import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue';

const props = defineProps<{
    filters?: Partial<FrontendFilterState>;
}>();

const emit = defineEmits<{
    'update:filters': [filters: FrontendFilterState];
    'close': [];
}>();

const filters = ref<FrontendFilterState>({
    programmingLanguages: { ...props.filters?.programmingLanguages }
});

function emitFilters() {
    emit('update:filters', JSON.parse(JSON.stringify(filters.value)));
}

function resetFilters() {
    filters.value = { programmingLanguages: {} };
    emitFilters();
    emit('close');
}

function apply() {
    emitFilters();
    emit('close');
}
</script>