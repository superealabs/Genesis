// genesis-sdk-web/genesis-web-core/src/features/frontend/composables/useWizardFrontend.ts
import { ref, computed } from 'vue'; // ✅ Ajout de ref

// Types
import type { FrontendFramework } from '@genesis-labs/shared-types';
import type { SelectionOption } from '@genesis-labs/web-core/core/components/layouts/Popup/SimpleSelectionPopup.vue';

// Composables
import { useFrontend } from './useFrontend';

export function useWizardFrontend(onSelect: (framework: FrontendFramework, event?: MouseEvent) => void) {
  const fe = useFrontend();

  // ═══ 2. ÉTAT UI LOCAL (Spécifique au Wizard) ═══
  const isFilterOpen = ref(false);
  const detailFramework = ref<FrontendFramework | null>(null);
  const frontendGroupBy = ref<keyof FrontendFramework | null>(null); // ✅ AJOUT

  // ═══ 3. COMPUTEDS LOCAUX ═══
  const replaceOptions = computed<SelectionOption[]>(() => {
    if (!fe.compare?.slots?.value) return [];
    return Object.entries(fe.compare.slots.value)
      .filter(([, fw]) => fw !== null)
      .map(([slot, fw]) => ({
        id: slot,
        label: `Slot ${slot}`,
        description: (fw as FrontendFramework).name
      }));
  });

  // ═══ 4. ACTIONS WRAPPERS & LOCALES ═══
  async function handleSelectWrapper(framework: FrontendFramework, event?: MouseEvent) {
    try {
      await fe.handleSelect(framework, event);
      onSelect(framework, event);
    } catch (error) {
      console.error("[WizardFrontend] Erreur lors de la sélection :", error);
    }
  }

  function handleReplaceSelection(slotId: string | number) {
    if (fe.pendingFramework.value) {
      fe.handleReplace(slotId, fe.pendingFramework.value);
    }
    fe.cancelReplace();
  }

  // Actions UI locales
  function openFilter() { isFilterOpen.value = true; }
  function closeFilter() { isFilterOpen.value = false; }
  function closeDetail() { detailFramework.value = null; }
  function handleInfo(fw: FrontendFramework) { detailFramework.value = fw; }
  function updateFrontendGroupBy(value: keyof FrontendFramework | null) { // ✅ AJOUT
    frontendGroupBy.value = value;
  }

  // ═══ 5. RETOUR (Ordonné) ═══
  return {
    // Données
    frontends: fe.filteredFrontendFrameworks, // ✅ IMPORTANT : L'UI utilise la liste filtrée
    allFrontends: fe.availableFrontendFrameworks, // ✅ Pour le popup de filtre / comparateur

    searchQuery: fe.searchQuery,
    selectedId: fe.selectedId,
    frontendFrameworkSlots: fe.frontendFrameworkSlots,
    filters: fe.filters,
    
    // État UI
    displayMode: fe.displayMode,
    compareMode: fe.compareMode,
    showReplacePopup: fe.showReplacePopup,
    pendingFramework: fe.pendingFramework,
    mouseX: fe.mouseX,
    mouseY: fe.mouseY,
    isLoading: fe.isLoading,
    replaceOptions,
    
    // État UI local Wizard
    isFilterOpen,
    detailFramework,
    frontendGroupBy, // ✅ AJOUT
    
    // Comparaison
    compare: fe.compare,
    comparator: fe.comparator,
    
    // Actions
    handleSelectWrapper,
    handleReplaceSelection,
    cancelReplace: fe.cancelReplace,
    handleModeChange: fe.handleModeChange,
    setSearch: fe.setSearch,
    setFilters: fe.setFilters,
    setDisplayMode: fe.setDisplayMode,
    openFilter,
    closeFilter,
    closeDetail,
    handleInfo,
    updateFrontendGroupBy, // ✅ AJOUT
  };
}