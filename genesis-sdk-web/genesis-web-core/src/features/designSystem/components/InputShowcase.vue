<template>
    <ShowcaseLayout title="Genesis Input">
        <div class="w-full space-y-12">
            
            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 1 : MATRICE CONFIGURATIONS × TAILLES (Type: Text) -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Champ Texte Standard (Configurations × Tailles)
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[1000px] grid grid-cols-7 gap-x-4 gap-y-3 items-start">
                        <!-- En-têtes -->
                        <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">
                            Configuration
                        </div>
                        <div v-for="size in sizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">
                            {{ size }}
                        </div>

                        <!-- Lignes des configurations -->
                        <template v-for="layout in layouts" :key="layout.name">
                            <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 h-full text-center">
                                {{ layout.name }}
                            </div>
                            <div v-for="size in sizes" :key="size" class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-3 gap-3 h-full relative overflow-visible">
                                <GenesisInput 
                                    type="text" 
                                    placeholder="Texte..." 
                                    variant="neutral"
                                    :size="size"
                                    model-value="Valeur"
                                    v-bind="layout.props"
                                />
                                <!-- Métadonnées (Hauteur du champ, pas du wrapper global) -->
                                <div class="text-[10px] text-text-muted font-mono text-center leading-tight space-y-0.5">
                                    <div>H : {{ sizeInfo[size].height }}</div>
                                    <div>Txt : {{ sizeInfo[size].textSize }}</div>
                                </div>
                            </div>
                        </template>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 2 : TYPES NATIFS SPÉCIFIQUES -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Types Natifs Spécifiques
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-4 gap-x-6 gap-y-6 items-start">
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Password</span>
                            <GenesisInput type="password" placeholder="••••••••" variant="neutral" size="md" model-value="secret" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Number</span>
                            <GenesisInput type="number" placeholder="0" variant="neutral" size="md" model-value="42" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Date</span>
                            <GenesisInput type="date" variant="neutral" size="md" model-value="2026-12-11" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Color</span>
                            <GenesisInput type="color" variant="neutral" size="md" model-value="#3b82f6" />
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 3 : TEXTAREA -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Zone de Texte (Textarea)
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-2 gap-x-6 gap-y-6 items-start">
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Standard</span>
                            <GenesisInput type="textarea" placeholder="Écrivez votre texte ici..." variant="neutral" size="md" class="w-full" model-value="Ligne 1&#10;Ligne 2" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Disabled</span>
                            <GenesisInput type="textarea" placeholder="Désactivé..." variant="neutral" size="md" :disabled="true" class="w-full" model-value="Texte non modifiable" />
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 4 : SÉLECTEURS (Select & Combobox) -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Sélecteurs (Select & Combobox)
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-3 gap-x-6 gap-y-6 items-start">
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Select (Dropdown, &lt; 7 options)</span>
                            <GenesisInput type="select" :options="shortOptions" variant="neutral" size="md" placeholder="Choisir..." model-value="lyon" class="w-64" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Select (Combobox, &gt;= 7 options)</span>
                            <GenesisInput type="select" :options="longOptions" variant="neutral" size="md" placeholder="Rechercher..." class="w-64" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[160px] relative overflow-visible">
                            <span class="text-xs font-semibold text-text-muted mb-4">Combobox (Multi-choix)</span>
                            <GenesisInput type="combobox" :options="longOptions" :multi-choice="true" variant="neutral" size="md" placeholder="Sélectionner plusieurs..." :model-value="['paris', 'marseille']" class="w-64" />
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 5 : SWITCH (Booléen) -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Switch (Type: boolean)
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[600px] grid grid-cols-3 gap-x-6 gap-y-6 items-start">
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Activé</span>
                            <GenesisInput type="boolean" :model-value="true" variant="neutral" size="md" label="Activer la fonction" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Désactivé</span>
                            <GenesisInput type="boolean" :model-value="false" variant="neutral" size="md" label="Désactivé" :disabled="true" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative">
                            <span class="text-xs font-semibold text-text-muted mb-4">Via GenesisInput</span>
                            <GenesisInput type="boolean" :model-value="true" variant="accent" size="lg" label="Accentué" />
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 6 : CHECKBOXES (3 États & Simple) -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    Checkboxes (3 États & Simple)
                </h2>
                
                <div class="w-full space-y-8">
                    <!-- GenesisCheckbox (3 États) -->
                    <div>
                        <h3 class="text-sm font-semibold text-text mb-3 flex items-center gap-2">
                            <span class="w-1.5 h-1.5 rounded-full bg-accent"></span>
                            GenesisCheckbox (3 États : neutral, checked, refused)
                        </h3>
                        <div class="w-full overflow-x-auto">
                            <div class="min-w-[600px] grid grid-cols-4 gap-x-4 gap-y-3 items-start">
                                <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">État</div>
                                <div v-for="size in checkboxSizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">{{ size }}</div>

                                <!-- Checked -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 text-center">Checked</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckbox :model-value="'checked'" :size="size" label="Option validée" />
                                </div>

                                <!-- Neutral -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 text-center">Neutral</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckbox :model-value="'neutral'" :size="size" label="Option neutre" />
                                </div>

                                <!-- Refused -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 text-center">Refused</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckbox :model-value="'refused'" :size="size" label="Option refusée" />
                                </div>

                                <!-- Disabled -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text-muted py-3 sticky left-0 text-center">Disabled</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckbox :model-value="'neutral'" :size="size" :disabled="true" label="Option désactivée" />
                                </div>
                            </div>
                        </div>
                    </div>

                    <!-- GenesisCheckboxSimple (2 États) -->
                    <div>
                        <h3 class="text-sm font-semibold text-text mb-3 flex items-center gap-2">
                            <span class="w-1.5 h-1.5 rounded-full bg-primary"></span>
                            GenesisCheckboxSimple (2 États : true / false)
                        </h3>
                        <div class="w-full overflow-x-auto">
                            <div class="min-w-[600px] grid grid-cols-4 gap-x-4 gap-y-3 items-start">
                                <div class="text-[10px] font-bold text-text-muted uppercase tracking-wider py-2 sticky left-0 text-center">État</div>
                                <div v-for="size in checkboxSizes" :key="size" class="text-[10px] font-bold text-text-muted uppercase tracking-wider text-center py-2">{{ size }}</div>

                                <!-- Checked (true) -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 text-center">Checked (true)</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckboxSimple :model-value="true" :size="size" label="Accepter les conditions" />
                                </div>

                                <!-- Unchecked (false) -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text py-3 sticky left-0 text-center">Unchecked (false)</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckboxSimple :model-value="false" :size="size" label="Refuser les conditions" />
                                </div>

                                <!-- Disabled -->
                                <div class="flex justify-center items-center text-xs font-semibold text-text-muted py-3 sticky left-0 text-center">Disabled</div>
                                <div v-for="size in checkboxSizes" :key="size" class="flex items-center justify-center rounded border border-bg-neutral-genesis/30 p-4 h-full relative">
                                    <GenesisCheckboxSimple :model-value="false" :size="size" :disabled="true" label="Non modifiable" />
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- ═══════════════════════════════════════════════════════════ -->
            <!-- PARTIE 7 : ÉTATS, LAYOUT & SLOTS -->
            <!-- ═══════════════════════════════════════════════════════════ -->
            <section>
                <h2 class="text-xl font-bold text-text mb-4 flex items-center justify-center text-center gap-2">
                    États, Layout & Slots
                </h2>
                
                <div class="w-full overflow-x-auto">
                    <div class="min-w-[800px] grid grid-cols-3 gap-x-6 gap-y-6 items-start">
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Layout "One Line"</span>
                            <GenesisInput type="text" label="Nom d'utilisateur" :one-line="true" variant="neutral" size="md" model-value="johndoe" class="w-full" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Obligatoire (Mandatory)</span>
                            <GenesisInput type="text" label="Email" :is-mandatory="true" variant="neutral" size="md" placeholder="exemple@mail.com" class="w-full" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Fill Width (100%)</span>
                            <GenesisInput type="text" placeholder="Prend toute la largeur disponible" :fill-width="true" variant="neutral" size="md" />
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Avec Icônes (Slots)</span>
                            <GenesisInput type="text" placeholder="Rechercher..." variant="neutral" size="md" class="w-64">
                                <template #left>
                                    <IconSearch class="w-4 h-4 text-text-muted" />
                                </template>
                                <template #right>
                                    <IconCheck class="w-4 h-4 text-accent" />
                                </template>
                            </GenesisInput>
                        </div>
                        <div class="flex flex-col items-center justify-center rounded border border-bg-neutral-genesis/30 p-6 min-h-[120px] relative w-full">
                            <span class="text-xs font-semibold text-text-muted mb-4 w-full text-left">Type File</span>
                            <GenesisInput type="file" variant="neutral" size="md" class="w-64" />
                        </div>
                    </div>
                </div>
            </section>

        </div>
    </ShowcaseLayout>
</template>

<script setup lang="ts">
import ShowcaseLayout from '@genesis-labs/web-core/features/designSystem/components/layouts/ShowcaseLayout.vue';
import GenesisInput from '@genesis-labs/web-core/core/components/ui/inputs/GenesisInput.vue';
import GenesisCheckbox from '@genesis-labs/web-core/core/components/ui/inputs/GenesisCheckbox.vue';
import GenesisCheckboxSimple from '@genesis-labs/web-core/core/components/ui/inputs/GenesisCheckboxSimple.vue';
import IconSearch from '@genesis-labs/web-core/core/components/ui/icons/IconSearch.vue';
import IconCheck from '@genesis-labs/web-core/core/components/ui/icons/IconCheck.vue';
import type { UI_Size_Unit } from '@genesis-labs/web-core/core/config/ui.config';

const sizes: UI_Size_Unit[] = ['xs', 'sm', 'md', 'lg', 'xl', '2xl'];

// ✅ Tailles spécifiques aux checkboxes (sm, md, lg)
const checkboxSizes: ('sm' | 'md' | 'lg')[] = ['sm', 'md', 'lg'];

// ✅ Nouvelles configurations pour la matrice de la Partie 1
const layouts = [
    { 
        name: 'Input Only', 
        props: {} 
    },
    { 
        name: 'Input + Label', 
        props: { label: 'Label standard' } 
    },
    { 
        name: 'Input + Label (Mandatory)', 
        props: { label: 'Obligatoire', isMandatory: true } 
    },
    { 
        name: 'Input + Label (One Line)', 
        props: { label: 'One Line', oneLine: true } 
    },
    { 
        name: 'Disabled', 
        props: { label: 'Désactivé', disabled: true } 
    }
];

// Mapping des valeurs en pixels basé sur CONTROL_SIZES de ui.config.ts
const sizeInfo: Record<UI_Size_Unit, { height: string; textSize: string }> = {
    xs: { height: '24px', textSize: '8px' },
    sm: { height: '28px', textSize: '8px' },
    md: { height: '32px', textSize: '12px' },
    lg: { height: '40px', textSize: '12px' },
    xl: { height: '48px', textSize: '14px' },
    '2xl': { height: '56px', textSize: '16px' },
};

// Données factices pour les sélecteurs
const shortOptions = [
    { label: 'Paris', value: 'paris' },
    { label: 'Lyon', value: 'lyon' },
    { label: 'Marseille', value: 'marseille' }
];

const longOptions = [
    { label: 'Paris', value: 'paris' },
    { label: 'Lyon', value: 'lyon' },
    { label: 'Marseille', value: 'marseille' },
    { label: 'Bordeaux', value: 'bordeaux' },
    { label: 'Lille', value: 'lille' },
    { label: 'Nantes', value: 'nantes' },
    { label: 'Strasbourg', value: 'strasbourg' },
    { label: 'Toulouse', value: 'toulouse' }
];
</script>