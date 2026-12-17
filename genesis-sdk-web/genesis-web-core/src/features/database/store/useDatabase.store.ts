// genesis-sdk-web/genesis-web-core/src/features/database/store/useDatabase.store.ts
import { defineStore } from 'pinia';
import { ref, computed } from 'vue';

// Types
import type { DatabaseEngineDto, DatabaseConnectionTestResult } from '@genesis-labs/shared-types';
import type { DisplayMode } from '@genesis-labs/web-core/core/components/layouts/display/items/GenesisItem.types';
import type { CheckboxState } from '@genesis-labs/web-core/core/components/ui/inputs/GenesisCheckbox.vue';

// Interface pour les filtres (adaptée pour utiliser 'name')
export interface DatabaseFilterState {
  names?: Record<string, CheckboxState>;
  // Tu pourras ajouter d'autres catégories ici si besoin (ex: types, versions)
}

export const useDatabaseStore = defineStore('database', () => {

  // ==========================================================================
  // 1. ÉTAT (STATE) - Groupé par domaine
  // ==========================================================================
  
  // Domaine : Données métier
  const availableEngines = ref<DatabaseEngineDto[]>([]);
  const connectionTestResult = ref<DatabaseConnectionTestResult | null>(null);

  // Domaine : Recherche et Filtrage
  const searchQuery = ref('');
  const filters = ref<Partial<DatabaseFilterState>>({});

  // Domaine : Interface Utilisateur (UI)
  const displayMode = ref<DisplayMode>('grid');
  const isLoading = ref(false);
  const isFilterOpen = ref(false);


  // ==========================================================================
  // 2. GETTERS (COMPUTED) - Dérivés de l'état
  // ==========================================================================
  
  const hasEngines = computed(() => availableEngines.value.length > 0);
  const isConnectionSuccessful = computed(() => connectionTestResult.value?.success === true);

  // Getter de filtrage (Équivalent de filteredFrameworks)
  const filteredEngines = computed(() => {
    let result = availableEngines.value;

    // 1. Filtre par recherche textuelle
    if (searchQuery.value.trim()) {
      const q = searchQuery.value.toLowerCase();
      result = result.filter(engine => 
        engine.name.toLowerCase().includes(q)
      );
    }

    // 2. Filtre par catégories (checkboxes sur les noms de moteurs)
    const nameFilters = filters.value.names;
    if (nameFilters && Object.keys(nameFilters).length > 0) {
      const checkedNames = Object.entries(nameFilters)
        .filter(([, state]) => state === 'checked')
        .map(([name]) => name);
        
      if (checkedNames.length > 0) {
        result = result.filter(engine => 
          checkedNames.includes(engine.name)
        );
      }
    }

    return result;
  });


  // ==========================================================================
  // 3. ACTIONS (MUTATIONS) - Groupées par domaine
  // ==========================================================================
  
  // Actions : Données métier
  function setAvailableEngines(data: DatabaseEngineDto[]) { 
    availableEngines.value = data; 
  }
  
  function setConnectionTestResult(result: DatabaseConnectionTestResult | null) {
    connectionTestResult.value = result;
  }

  function clearConnectionTestResult() {
    connectionTestResult.value = null;
  }

  // Actions : Recherche et Filtrage
  function setSearch(query: string) { 
    searchQuery.value = query; 
  }
  
  function setFilters(newFilters: DatabaseFilterState) { 
    filters.value = newFilters; 
  }

  // Actions : Interface Utilisateur (UI)
  function setLoading(state: boolean) { 
    isLoading.value = state; 
  }

  function setDisplayMode(mode: DisplayMode) { 
    displayMode.value = mode; 
  }

  // Action : Réinitialisation
  function reset() {
    availableEngines.value = [];
    connectionTestResult.value = null;
    
    // Reset de la recherche et des filtres
    searchQuery.value = '';
    filters.value = {};
    isFilterOpen.value = false;
    
    displayMode.value = 'grid';
    isLoading.value = false;
  }


  // ==========================================================================
  // 4. RETURN - Ordre identique à la déclaration
  // ==========================================================================
  return {
    // État
    availableEngines,
    connectionTestResult,
    searchQuery,
    filters,
    displayMode,
    isLoading,
    isFilterOpen,
    
    // Getters
    hasEngines,
    isConnectionSuccessful,
    filteredEngines,
    
    // Actions
    setAvailableEngines,
    setConnectionTestResult,
    clearConnectionTestResult,
    setSearch,
    setFilters,
    setLoading,
    setDisplayMode,
    reset
  };
});