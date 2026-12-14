<template>
    <ShowcaseLayout title="Genesis Button">
        <div class="w-full space-y-12">
            
            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 1 : BOUTONS TEXTE SEUL -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Only Text
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-7 gap-x-4 gap-y-3 items-start">
                        <!-- En-têtes des colonnes -->
                        <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">
                            Variante / État
                        </div>
                        <div v-for="size in sizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">
                            {{ size }}
                        </div>

                        <!-- Lignes des variantes (Default) -->
                        <template v-for="variant in variants" :key="variant">
                            <div class="flex justify-center items-center text-xs font-semibold text-text capitalize py-3 sticky left-0 h-full text-center">
                                {{ variant }}
                            </div>
                            <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full">
                                <GenesisButton 
                                    :variant="variant" 
                                    :size="size" 
                                    is-perspective
                                >
                                    {{ variant }}
                                </GenesisButton>
                                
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
                        <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full">
                            <GenesisButton 
                                variant="primary" 
                                :size="size" 
                                is-perspective 
                                disabled
                            >
                                Disabled
                            </GenesisButton>
                            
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
            <!-- PARTIE 2 : BOUTONS AVEC ICÔNE À GAUCHE -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Text with icon
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-7 gap-x-4 gap-y-3 items-start">
                        <!-- En-têtes des colonnes -->
                        <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">
                            Variante / État
                        </div>
                        <div v-for="size in sizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">
                            {{ size }}
                        </div>

                        <!-- Lignes des variantes (Default) -->
                        <template v-for="variant in variants" :key="variant">
                            <div class="flex justify-center items-center text-xs font-semibold text-text capitalize py-3 sticky left-0 h-full text-center">
                                {{ variant }}
                            </div>
                            <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full">
                                <GenesisButton 
                                    :variant="variant" 
                                    :size="size" 
                                    is-perspective
                                >
                                    <template #leftIcon>
                                        <IconHome />
                                    </template>
                                    {{ variant }}
                                </GenesisButton>
                                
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
                        <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full">
                            <GenesisButton 
                                variant="primary" 
                                :size="size" 
                                is-perspective 
                                disabled
                            >
                                <template #leftIcon>
                                    <IconHome />
                                </template>
                                Disabled
                            </GenesisButton>
                            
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

        </div>
    </ShowcaseLayout>
</template>

<script setup lang="ts">
import ShowcaseLayout from '@genesis-labs/web-core/features/designSystem/components/layouts/ShowcaseLayout.vue';
import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue';
import IconHome from '@genesis-labs/web-core/core/components/ui/icons/IconHome.vue';
import type { UI_Size_Unit, ButtonVariant } from '@genesis-labs/web-core/core/config/ui.config';

const sizes: UI_Size_Unit[] = ['xs', 'sm', 'md', 'lg', 'xl', '2xl'];
const variants: ButtonVariant[] = ['primary', 'accent', 'secondary', 'tertiary', 'neutral'];

// Mapping des valeurs en pixels basé sur CONTROL_SIZES de ui.config.ts
const sizeInfo: Record<UI_Size_Unit, { height: string; width: string; textSize: string }> = {
    xs: { height: '24px', width: 'Auto', textSize: '8px' },
    sm: { height: '28px', width: 'Auto', textSize: '8px' },
    md: { height: '32px', width: 'Auto', textSize: '12px' },
    lg: { height: '40px', width: 'Auto', textSize: '12px' },
    xl: { height: '48px', width: 'Auto', textSize: '14px' },
    '2xl': { height: '56px', width: 'Auto', textSize: '16px' },
};
</script>