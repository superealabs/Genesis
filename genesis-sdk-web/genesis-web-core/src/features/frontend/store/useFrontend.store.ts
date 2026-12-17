// genesis-sdk-web/genesis-web-core/src/features/frontend/store/useFrontend.store.ts
import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import type { CheckboxState } from '@genesis-labs/web-core/core/components/ui/inputs/GenesisCheckbox.vue';

// Types
import type { FrontendFramework, FrontendProgrammingLanguage, InterfaceLanguage } from '@genesis-labs/shared-types';
import type { DisplayMode } from '@genesis-labs/web-core/core/components/layouts/display/items/GenesisItem.types';

// ✅ AJOUT : Interface pour les futurs filtres
export interface FrontendFilterState {
  programmingLanguages?: Record<string, CheckboxState>;
  // Ajoute d'autres catégories ici plus tard (ex: templateEngines)
}

export const useFrontendStore = defineStore('frontend', () => {
  // Domaine : Données métier
  const availableFrontendFrameworks = ref<FrontendFramework[]>([]);
  const selectedFrontendFramework = ref<FrontendFramework | null>(null);
  const availableInterfaceLanguages = ref<InterfaceLanguage[]>([]);
  const availableProgrammingLanguages = ref<FrontendProgrammingLanguage[]>([]);

  // Domaine : Interface Utilisateur (UI) & Recherche
  const displayMode = ref<DisplayMode>('grid');
  const searchQuery = ref('');
  const isLoading = ref(false);
  
  // ✅ AJOUT : Filtres
  const filters = ref<Partial<FrontendFilterState>>({});
  const isFilterOpen = ref(false);

  // Getters
  const hasSelectedFrontendFramework = computed(() => selectedFrontendFramework.value !== null);
  const getAvailableInterfaceLanguages = computed(() => availableInterfaceLanguages.value);
  const getAvailableProgrammingLanguages = computed(() => availableProgrammingLanguages.value);

  // ✅ AJOUT : Getter de filtrage (prêt pour l'avenir)
  const filteredFrontendFrameworks = computed(() => {
    let result = availableFrontendFrameworks.value;

    if (searchQuery.value.trim()) {
      const q = searchQuery.value.toLowerCase();
      result = result.filter(fw => 
        fw.name.toLowerCase().includes(q) || 
        fw.coreFramework.toLowerCase().includes(q)
      );
    }

    // Ici, tu ajouteras plus tard la logique pour `filters.value.programmingLanguages`
    
    return result;
  });

  // Actions
  function setAvailableFrontendFrameworks(frameworks: FrontendFramework[]) { availableFrontendFrameworks.value = frameworks; }
  function selectFrontendFramework(framework: FrontendFramework) { selectedFrontendFramework.value = framework; }
  function setAvailableInterfaceLanguages(languages: InterfaceLanguage[]) { availableInterfaceLanguages.value = languages; }
  function setAvailableProgrammingLanguages(languages: FrontendProgrammingLanguage[]) { availableProgrammingLanguages.value = languages; }
  function setDisplayMode(mode: DisplayMode) { displayMode.value = mode; }
  function setSearch(query: string) { searchQuery.value = query; }
  function setLoading(state: boolean) { isLoading.value = state; }
  
  // ✅ AJOUT
  function setFilters(newFilters: FrontendFilterState) { filters.value = newFilters; }

  function reset() {
    availableProgrammingLanguages.value = [];
    availableFrontendFrameworks.value = [];
    selectedFrontendFramework.value = null;
    availableInterfaceLanguages.value = [];
    displayMode.value = 'grid';
    searchQuery.value = '';
    isLoading.value = false;
    // ✅ AJOUT
    filters.value = {};
    isFilterOpen.value = false;
  }

  return {
    availableFrontendFrameworks,
    filteredFrontendFrameworks, // ✅ AJOUT
    selectedFrontendFramework,
    availableInterfaceLanguages,
    availableProgrammingLanguages,
    displayMode,
    searchQuery,
    isLoading,
    filters,                    // ✅ AJOUT
    isFilterOpen,               // ✅ AJOUT
    hasSelectedFrontendFramework,
    getAvailableInterfaceLanguages,
    getAvailableProgrammingLanguages,
    setAvailableFrontendFrameworks,
    selectFrontendFramework,
    setAvailableInterfaceLanguages,
    setAvailableProgrammingLanguages,
    setDisplayMode,
    setSearch,
    setLoading,
    setFilters,                 // ✅ AJOUT
    reset
  };
});