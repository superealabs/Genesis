<template>
    <div class="relative flex flex-col gap-12 w-full bg-bg-dark" :class="comparing ? 'h-full max-h-screen overflow-hidden' : ''">
            <Carrousel
                v-if="showCarousel"
                :slides="carouselSlides"
                slide-height="300px"
                slot-height="var(--collection-slot-h)"
                :auto-play="true"
                class="collection-carousel rounded-t-lg flex-shrink-0"
            >
                <template #bottom="{ isStuck, activeSlide }">
                    <div 
                        class="flex gap-4 rounded-b-lg max-md:flex-col max-md:gap-2 max-md:bg-bg-dark" 
                        id="background-header"
                        :class="isStuck ? 'bg-bg-dark border-b-2 border-bg-neutral-genesis shadow-sm shadow-hover-ghost/10' : 'bg-transparent'"
                        >
                        <div class="flex items-center gap-4 px-8 pb-4 pt-2 max-md:px-6 max-md:pb-0 max-md:justify-center">
                            <GenesisBackButton v-if="showBackButton" @click="$emit('back')" class="shrink-0" />
                            <h2 
                                class="font-semibold font-heading text-4xl truncate transition-colors duration-300 max-md:text-text"
                                :class="titleColor(isStuck, activeSlide)"
                            >
                                <slot name="title">{{ title }}</slot>
                            </h2>
                        </div>

                        <div
                            class="relative flex items-stretch w-full max-md:flex-col max-md:gap-3 max-md:pb-4"
                        >

                            <div 
                                class="bar-shape absolute inset-0 pointer-events-none max-md:hidden" aria-hidden="true"
                                :class="isStuck ? 'bg-bg-dark' : 'bg-bg-dark'"
                                />

                            <div class="relative flex items-center gap-2 flex-1 min-w-0 pl-24 pr-6 max-md:px-6">
                                <GenesisInput
                                    :modelValue="searchValue"
                                    @update:modelValue="$emit('update:searchValue', $event as string)"
                                    type="text"
                                    :placeholder="searchPlaceholder"
                                    shape="rectangle"
                                    size="lg" 
                                    fill-width
                                    class="min-w-0"
                                >
                                    <template #left>
                                        <IconSearch :size="18" class="text-text-muted" />
                                    </template>
                                </GenesisInput>
                            </div>

                            <div class="relative flex gap-2 justify-between items-center shrink-0 pr-6 max-md:flex-wrap max-md:px-6">
                                <!-- ═══ BOUTON FILTRE (Émet un événement) ═══ -->
                                <GenesisButtonIcon
                                    v-if="showFilter"
                                    variant="secondary"
                                    size="lg"
                                    :hide-chevron="true"
                                    @click="$emit('openFilter')"
                                    class="shrink-0"
                                    title="Ouvrir les filtres"
                                    is-perspective
                                >
                                    <IconFilter />
                                </GenesisButtonIcon>

                                <!-- ═══ DROPDOWN TRI ═══ -->
                                <GenesisDropdown
                                    v-if="showSort"
                                    dropdownSize="lg"
                                    :closeOnSelect="false"
                                    triggerVariant="secondary"
                                    trigger-size="lg"
                                    :hide-chevron="true"
                                    :force-down="true"
                                >
                                    <template #triggerIcon>
                                        <IconSort />
                                    </template>
                                    <template #default>
                                        <slot name="sort-content"></slot>
                                    </template>
                                </GenesisDropdown>

                                <!-- ═══ TRIGGER DE COMPARAISON : seulement en mode Compare, actif dès 2 slots remplis ═══ -->
                                <GenesisButton
                                    v-if="mode === 'compare'"
                                    variant="accent"
                                    size="lg"
                                    class="shrink-0"
                                    :disabled="!canCompare"
                                    :title="canCompare ? 'Comparer les éléments sélectionnés' : 'Sélectionnez au moins 2 éléments'"
                                    @click="$emit('compare')"
                                    is-perspective
                                >
                                    Comparer<!-- <template v-if="compareCount"> ({{ compareCount }})</template> -->
                                </GenesisButton>

                                <!-- ═══ CONTRÔLES D'AFFICHAGE ═══ -->
                                <GenesisSegmentedControl
                                    v-model="internalMode"
                                    :options="[
                                        { label: 'Selection', value: 'selection', icon: IconCursor },
                                        { label: 'Compare', value: 'compare', icon: IconGitCompare }
                                    ]"
                                    size="lg" 
                                />

                                <slot name="custom-menu"></slot>

                                <LayoutSwitcherAlt v-model="internalDisplayMode" />
                            </div>
                        </div>
                    </div>
                </template>
            </Carrousel>

        <div class="flex-1 min-h-0 bg-bg-dark px-6">
            <slot />
            <SimpleSelectionPopup
                v-if="showReplacePopup"
                :show="showReplacePopup"
                :mouseX="mouseX ?? 0"
                :mouseY="mouseY ?? 0"
                :options="replaceOptions ?? []"
                position="bottom-right"
                @select="$emit('select-replace', $event)"
                @close="$emit('close-replace')"
            />
        </div>

        <!-- ═══ VUE DE COMPARAISON ═══
             Teleport vers <body> : un parent avec `transform` (ex. popup déplaçable) casserait `fixed`.
             Le contenu (GenesisItemComparator) est fourni par la feature via le slot. -->
        <!-- <Teleport to="body"> -->
        <div
            v-if="comparing"
            class="absolute inset-0 z-[200] bg-bg-dark/80 flex flex-col p-2"
            @click.self="$emit('close-compare')"
        >
            <!-- 
              Ce conteneur interne est la clé :
              1. flex-1 + h-full : il prend tout l'espace disponible dans l'overlay (moins le padding p-2)
              2. min-h-0 + overflow-hidden : il EMPÊCHE strictement le contenu de dépasser et de pousser la hauteur du parent.
              3. Le scroll sera géré en interne par GenesisItemComparator -> GenesisPanelContainer.
            -->
            <div class="flex-1 min-h-0 w-full h-full overflow-hidden rounded-lg">
                <slot name="comparator" />
            </div>
        </div>
        <!-- </Teleport> -->
    </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import GenesisBackButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisBackButton.vue';
import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue';
import GenesisSegmentedControl from '@genesis-labs/web-core/core/components/ui/actions/GenesisSegmentedControl.vue';
import GenesisButtonIcon from '@genesis-labs/web-core/core/components/ui/actions/GenesisButtonIcon.vue';
import GenesisDropdown from '@genesis-labs/web-core/core/components/ui/dropdown/GenesisDropdown.vue';
import IconCursor from '@genesis-labs/web-core/core/components/ui/icons/IconCursor.vue';
import IconGitCompare from '@genesis-labs/web-core/core/components/ui/icons/IconGitCompare.vue';
import IconFilter from '@genesis-labs/web-core/core/components/ui/icons/IconFilter.vue';
import IconSort from '@genesis-labs/web-core/core/components/ui/icons/IconSort.vue';
import IconSearch from '@genesis-labs/web-core/core/components/ui/icons/IconSearch.vue';
import LayoutSwitcherAlt from '../ui/dropdown/LayoutSwitcherAlt.vue';
import GenesisInput from '@genesis-labs/web-core/core/components/ui/inputs/GenesisInput.vue';
import Carrousel, { type CarouselSlide } from '@genesis-labs/web-core/core/components/ui/carrousel/Carrousel.vue';
import SimpleSelectionPopup from '@genesis-labs/web-core/core/components/layouts/Popup/SimpleSelectionPopup.vue';
import type { SelectionOption } from '@genesis-labs/web-core/core/components/layouts/Popup/SimpleSelectionPopup.vue';
import type { DisplayMode } from './display/items/GenesisItem.types.ts';
import SlideA from '@genesis-labs/web-core/assets/PICTURES/SlideA.png'

export type CollectionMode = 'selection' | 'compare';

interface Props {
    title?: string;
    searchValue?: string;
    searchPlaceholder?: string;
    displayMode: DisplayMode;
    mode?: CollectionMode;
    align?: 'left' | 'right';
    showBackButton?: boolean;
    showFilter?: boolean;
    showSort?: boolean;
    showCarousel?: boolean;

    replaceOptions?: SelectionOption[];
    showReplacePopup?: boolean;
    mouseX?: number | null;
    mouseY?: number | null;

    /** Le trigger « Comparer » est actif (mode Compare et au moins 2 slots remplis) */
    canCompare?: boolean;
    /** Nombre de slots remplis, affiché dans le trigger */
    compareCount?: number;

    /** La vue de comparaison est ouverte (son contenu vient du slot #comparator) */
    comparing?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
    title: 'Collection',
    searchPlaceholder: 'Rechercher...',
    displayMode: 'grid',
    mode: 'selection',
    align: 'right',
    showBackButton: false,
    showFilter: true,
    showSort: false,
    showCarousel: true,
    canCompare: false,
    compareCount: 0,
    comparing: false
});

const emit = defineEmits<{
    'update:searchValue': [value: string];
    'update:displayMode': [value: DisplayMode];
    'update:mode': [value: CollectionMode];
    'back': [];
    'openFilter': [];

    'select-replace': [slotId: string | number];
    'close-replace': [];

    'compare': [];
    'close-compare': [];
}>();

const carouselSlides = ref<CarouselSlide[]>([
    { color: '#3B82F6', image: SlideA, textTone: 'dark' },
    /*
    { color: '#EF4444', label: 'Slide 2 - Rouge' },
    { color: '#10B981', label: 'Slide 3 - Vert' },
    { color: '#F59E0B', label: 'Slide 4 - Orange' },
    { color: '#8B5CF6', label: 'Slide 5 - Violet' },
     */
]);

const internalDisplayMode = computed({
    get: () => props.displayMode,
    set: (value) => emit('update:displayMode', value)
});

const internalMode = computed({
    get: () => props.mode,
    set: (value) => emit('update:mode', value as CollectionMode)
});

function titleColor(isStuck: boolean, slide?: CarouselSlide) {
    if (isStuck) return 'text-text';              // barre collée : fond bg-bg-dark (le voile)
    return slide?.textTone === 'dark' ? 'text-black' : 'text-white';  // blanc par défaut
}
</script>
<style scoped>
/* Hauteur de la zone « slot » du carrousel : fixe en desktop, automatique en mobile (lecture verticale) */
.collection-carousel { --collection-slot-h: 80px; }
@media (max-width: 767.98px) {
    .collection-carousel { --collection-slot-h: auto; }
}

.bar-shape {
    /* Largeur du capuchon (la partie incurvée à gauche) */
    --cap: 96px;

    /* Tracé du capuchon : viewBox 96 x 80, étiré à la hauteur de la barre */
    --cap-shape: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 96 80' preserveAspectRatio='none'%3E%3Cpath d='M96 0H90Q80 0 72.9 7.1L0 80H96Z'/%3E%3C/svg%3E");

    -webkit-mask:
        var(--cap-shape) left top / var(--cap) 100% no-repeat,
        linear-gradient(#000, #000) right top / calc(100% - var(--cap) + 1px) 100% no-repeat;
    mask:
        var(--cap-shape) left top / var(--cap) 100% no-repeat,
        linear-gradient(#000, #000) right top / calc(100% - var(--cap) + 1px) 100% no-repeat;
}
</style>