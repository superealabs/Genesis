<template>
    <ShowcaseLayout title="Genesis Dropdown">
        <div class="w-full space-y-12">
            
            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 1 : MATRICE VARIANTES × TAILLES -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Variantes × Tailles
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[1000px] grid grid-cols-7 gap-x-4 gap-y-3 items-start">
                        <!-- En-têtes des colonnes -->
                        <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">
                            Variante / État
                        </div>
                        <div v-for="size in sizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">
                            {{ size }}
                        </div>

                        <!-- Lignes des variantes -->
                        <template v-for="variant in variants" :key="variant">
                            <div class="flex justify-center items-center text-xs font-semibold text-text capitalize py-3 sticky left-0 h-full text-center">
                                {{ variant }}
                            </div>
                            <!-- ✅ CORRECTION : Suppression de 'z-20', on garde 'relative' et 'overflow-visible' -->
                            <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full relative overflow-visible">
                                <GenesisDropdown 
                                    :trigger-variant="variant" 
                                    :trigger-size="size"
                                    :is-perspective="true"
                                >
                                    <template #trigger>
                                        <span class="capitalize">{{ variant }}</span>
                                    </template>
                                    
                                    <div class="p-1 w-full">
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton
                                                :class="[active ? 'active' : '']"
                                                variant="tertiary"
                                                :fill-width="true"
                                                :size="size === 'xs' || size === 'sm' ? 'sm' : (size === 'xl' || size === '2xl' ? 'xl' : 'md')"
                                            >
                                                <template #leftIcon>
                                                    <IconGrid />
                                                </template>
                                                textA
                                            </GenesisButton>
                                        </MenuItem>
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton
                                                :class="[active ? 'active' : '']"
                                                variant="tertiary"
                                                :fill-width="true"
                                                :size="size === 'xs' || size === 'sm' ? 'sm' : (size === 'xl' || size === '2xl' ? 'xl' : 'md')"
                                            >
                                                <template #leftIcon>
                                                    <IconTable />
                                                </template>
                                                textB
                                            </GenesisButton>
                                        </MenuItem>
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton
                                                :class="[active ? 'active' : '']"
                                                variant="tertiary"
                                                :fill-width="true"
                                                :size="size === 'xs' || size === 'sm' ? 'sm' : (size === 'xl' || size === '2xl' ? 'xl' : 'md')"
                                            >
                                                <template #leftIcon>
                                                    <IconListUl />
                                                </template>
                                                textC
                                            </GenesisButton>
                                        </MenuItem>
                                    </div>
                                </GenesisDropdown>
                                
                                <!-- Métadonnées de taille -->
                                <div class="text-[10px] text-text-muted font-mono text-center leading-tight space-y-0.5">
                                    <div>H : {{ sizeInfo[size].height }}</div>
                                    <div>W : {{ sizeInfo[size].width }}</div>
                                    <div>Txt : {{ sizeInfo[size].textSize }}</div>
                                </div>
                            </div>
                        </template>

                        <!-- Ligne Disabled -->
                        <div class="flex justify-center items-center text-xs font-semibold text-text-muted py-3 sticky left-0 h-full text-center">
                            Disabled
                        </div>
                        <!-- ✅ CORRECTION : Suppression de 'z-20' ici aussi -->
                        <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full relative overflow-visible">
                            <GenesisDropdown 
                                trigger-variant="primary" 
                                :trigger-size="size"
                                :is-perspective="true"
                                :disabled="true"
                            >
                                <template #trigger>
                                    <span>Disabled</span>
                                </template>
                                <div class="p-1 w-full">
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconGrid /></template>
                                            textA
                                        </GenesisButton>
                                    </MenuItem>
                                </div>
                            </GenesisDropdown>
                            
                            <!-- Métadonnées de taille -->
                            <div class="text-[10px] text-text-muted font-mono text-center leading-tight space-y-0.5">
                                <div>H : {{ sizeInfo[size].height }}</div>
                                <div>W : {{ sizeInfo[size].width }}</div>
                                <div>Txt : {{ sizeInfo[size].textSize }}</div>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 2 : COMPORTEMENTS & ÉTATS SPÉCIAUX -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Comportements & États
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-3 gap-x-6 gap-y-6 items-start">
                        
                        <!-- Cas 1 : Avec Label et Obligatoire -->
                        <!-- ✅ CORRECTION : Suppression de 'z-20' -->
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Avec Label & Mandatory</span>
                            <GenesisDropdown 
                                label="Dropdown text (default)" 
                                :is-mandatory="true"
                                trigger-variant="secondary"
                                trigger-size="md"
                            >
                                <template #trigger>
                                    <span>Dropdown text (default)</span>
                                </template>
                                <div class="p-1 w-full">
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconGrid /></template>
                                            textA
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconTable /></template>
                                            textB
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconListUl /></template>
                                            textC
                                        </GenesisButton>
                                    </MenuItem>
                                </div>
                            </GenesisDropdown>
                        </div>

                        <!-- Cas 2 : Open at Hover -->
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Open at Hover</span>
                            <GenesisDropdown 
                                label="Open at Hover"
                                :open-at-hover="true"
                                trigger-variant="accent"
                                trigger-size="md"
                            >
                                <template #trigger>
                                    <span>Dropdown text (default)</span>
                                </template>
                                <div class="p-1 w-full">
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconGrid /></template>
                                            textA
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconTable /></template>
                                            textB
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconListUl /></template>
                                            textC
                                        </GenesisButton>
                                    </MenuItem>
                                </div>
                            </GenesisDropdown>
                        </div>

                        <!-- Cas 3 : Hide Chevron -->
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Hide Chevron</span>
                            <GenesisDropdown 
                                :hide-chevron="true"
                                trigger-variant="tertiary"
                                trigger-size="md"
                            >
                                <template #triggerIcon>
                                    <IconCog />
                                </template>
                                <template #trigger>
                                    <span>Dropdown text (default)</span>
                                </template>
                                <div class="p-1 w-full">
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconGrid /></template>
                                            textA
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconTable /></template>
                                            textB
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconListUl /></template>
                                            textC
                                        </GenesisButton>
                                    </MenuItem>
                                </div>
                            </GenesisDropdown>
                        </div>

                        <!-- Cas 4 : Fill Width (dans un conteneur contraint) -->
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Fill Width (200px max)</span>
                            <div class="w-[200px]">
                                <GenesisDropdown 
                                    :fill-width="true"
                                    trigger-variant="neutral"
                                    trigger-size="md"
                                >
                                    <template #trigger>
                                        <span>Dropdown text (default)</span>
                                    </template>
                                    <div class="p-1 w-full">
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                                <template #leftIcon><IconGrid /></template>
                                                textA
                                            </GenesisButton>
                                        </MenuItem>
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                                <template #leftIcon><IconTable /></template>
                                                textB
                                            </GenesisButton>
                                        </MenuItem>
                                        <MenuItem v-slot="{ active }" as="template">
                                            <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                                <template #leftIcon><IconListUl /></template>
                                                textC
                                            </GenesisButton>
                                        </MenuItem>
                                    </div>
                                </GenesisDropdown>
                            </div>
                        </div>

                        <!-- Cas 5 : Align Left -->
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Align Left</span>
                            <GenesisDropdown 
                                align="left"
                                trigger-variant="primary"
                                trigger-size="md"
                            >
                                <template #trigger>
                                    <span>Dropdown text (default)</span>
                                </template>
                                <div class="p-1 w-full">
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconGrid /></template>
                                            textA (aligné à gauche)
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconTable /></template>
                                            textB
                                        </GenesisButton>
                                    </MenuItem>
                                    <MenuItem v-slot="{ active }" as="template">
                                        <GenesisButton :class="[active ? 'active' : '']" variant="tertiary" :fill-width="true" size="md">
                                            <template #leftIcon><IconListUl /></template>
                                            textC
                                        </GenesisButton>
                                    </MenuItem>
                                </div>
                            </GenesisDropdown>
                        </div>

                    </div>
                </div>
            </section>

        </div>
    </ShowcaseLayout>
</template>

<script setup lang="ts">
import { MenuItem } from '@headlessui/vue';
import ShowcaseLayout from '@genesis-labs/web-core/features/designSystem/components/layouts/ShowcaseLayout.vue';
import GenesisDropdown from '@genesis-labs/web-core/core/components/ui/dropdown/GenesisDropdown.vue';
import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue';
import IconGrid from '@genesis-labs/web-core/core/components/ui/icons/IconGrid.vue';
import IconTable from '@genesis-labs/web-core/core/components/ui/icons/IconTable.vue';
import IconListUl from '@genesis-labs/web-core/core/components/ui/icons/IconListUl.vue';
import IconCog from '@genesis-labs/web-core/core/components/ui/icons/IconCog.vue';
import type { UI_Size_Unit, ButtonVariant } from '@genesis-labs/web-core/core/config/ui.config';

const sizes: UI_Size_Unit[] = ['xs', 'sm', 'md', 'lg', 'xl', '2xl'];
const variants: ButtonVariant[] = ['primary', 'accent', 'secondary', 'tertiary', 'neutral'];

const sizeInfo: Record<UI_Size_Unit, { height: string; width: string; textSize: string }> = {
    xs: { height: '24px', width: 'Auto', textSize: '8px' },
    sm: { height: '28px', width: 'Auto', textSize: '8px' },
    md: { height: '32px', width: 'Auto', textSize: '12px' },
    lg: { height: '40px', width: 'Auto', textSize: '12px' },
    xl: { height: '48px', width: 'Auto', textSize: '14px' },
    '2xl': { height: '56px', width: 'Auto', textSize: '16px' },
};
</script>