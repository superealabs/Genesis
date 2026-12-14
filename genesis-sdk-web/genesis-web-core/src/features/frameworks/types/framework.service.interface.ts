import type { InjectionKey } from 'vue';
import type { IFrameworkService } from '@genesis-labs/shared-types'; // Import de l'interface pure

// On réexporte l'interface pour la commodité locale
export type { IFrameworkService };

export const FRAMEWORK_SERVICE_KEY: InjectionKey<IFrameworkService> = Symbol('FrameworkService');