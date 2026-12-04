<script setup lang="ts">
// Navbar avec dropdowns (remplace la sidebar). Toute la logique est dans services/ui/Topbar.ts.
// Styles : classes Tailwind ; couleurs « g-… » = charte graphique V2 (assets/css/tailwind.css).
import { useTopbar } from '~/services/ui/Topbar'
const {
  menus, navRef, indicateur, ouvert, basculer, survoler, quitter, annulerFermeture, clavierBouton, clavierPanneau, sortieFocus,
  theme, apply, langue, langues, open
} = useTopbar()
</script>

<template>
  <header class="topbar">
    <div class="topbar__inner">
      <NuxtLink class="brand" to="/" aria-label="Genesis — accueil">
        <img src="/assets/img/genie-normal.svg" alt="">
        <span>Genesis</span>
      </NuxtLink>
      <AppSearch />

      <!-- ═══ Navigation ordinateur : une entrée par navbar ═══ -->
      <nav ref="navRef" class="relative ml-auto hidden items-center gap-0.5 lg:flex" aria-label="Navigation principale">
        <template v-for="m in menus" :key="m.id">
          <!-- Section avec une seule page (Playground) : simple lien -->
          <NuxtLink
            v-if="m.lien" :to="m.lien" :aria-current="m.actif ? 'page' : undefined" :data-actif="m.actif"
            class="inline-flex h-8 items-center rounded-lg border-b-[3px] border-transparent px-3 text-[13px] leading-none hover:no-underline"
            :class="m.actif ? 'font-semibold text-g-text' : 'font-medium text-g-text-muted hover:bg-g-hover hover:text-g-text'"
          >
            {{ m.nom }}
          </NuxtLink>

          <!-- Section avec plusieurs pages : bouton + dropdown -->
          <div
            v-else data-nav-menu class="relative"
            @mouseenter="survoler(m.id)" @mouseleave="quitter" @focusout="sortieFocus"
          >
            <button
              :id="`bouton-menu-${m.id}`" type="button" :data-actif="m.actif"
              aria-haspopup="true" :aria-expanded="ouvert === m.id" :aria-controls="`menu-${m.id}`"
              class="inline-flex h-8 cursor-pointer items-center gap-1 rounded-lg border-0 border-b-[3px] px-3 font-g-body text-[13px] leading-none transition-colors"
              :class="ouvert === m.id
                ? 'font-semibold bg-g-secondary-bg text-g-secondary border-g-secondary-shadow'
                : m.actif ? 'font-semibold bg-transparent border-transparent text-g-text' : 'font-medium bg-transparent border-transparent text-g-text-muted hover:bg-g-hover hover:text-g-text'"
              @click="basculer(m.id)" @keydown="clavierBouton($event, m.id)"
            >
              {{ m.nom }}
              <svg class="size-3 fill-current opacity-70 transition-transform duration-200" :class="{ 'rotate-180': ouvert === m.id }" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15.6 5.4 9 6.8 7.6 12 12.8l5.2-5.2L18.6 9z" /></svg>
            </button>

            <Transition
              enter-active-class="transition duration-150 ease-out" enter-from-class="opacity-0 -translate-y-1"
              leave-active-class="transition duration-100 ease-in" leave-to-class="opacity-0 -translate-y-1"
            >
              <!-- pt-2 : pas de « trou » entre le bouton et le panneau, la souris peut y descendre -->
              <div
                v-show="ouvert === m.id" :id="`menu-${m.id}`"
                class="absolute left-1/2 top-full z-50 -translate-x-1/2 pt-2"
                @mouseenter="annulerFermeture" @keydown="clavierPanneau($event, m.id)"
              >
                <ul
                  class="m-0 grid list-none gap-1 rounded-xl border border-b-4 border-g-line border-b-g-neutral-shadow bg-g-surface p-2 shadow-lg"
                  :class="m.large ? 'w-[420px] grid-cols-2' : 'w-60 grid-cols-1'"
                >
                  <li v-for="p in m.pages" :key="p.id">
                    <NuxtLink
                      :to="p.route" :aria-current="p.actif ? 'page' : undefined"
                      class="flex min-h-9 items-center rounded-lg px-3 py-2 text-[13px] font-medium leading-snug hover:no-underline focus-visible:outline-2 focus-visible:outline-g-secondary"
                      :class="p.actif ? 'bg-g-primary text-g-primary-text' : 'text-g-menu-text hover:bg-g-secondary-bg hover:text-g-secondary'"
                    >
                      {{ p.nom }}
                    </NuxtLink>
                  </li>
                </ul>
              </div>
            </Transition>
          </div>
        </template>

        <!-- Petit génie sous l'entrée active : glisse (translate) puis saute (genie-saut) quand la page change -->
        <span
          aria-hidden="true"
          class="pointer-events-none absolute -bottom-[12px] left-0"
          :class="indicateur.pret ? 'transition-[translate,opacity] duration-500 ease-[cubic-bezier(.45,1.45,.5,1)]' : ''"
          :style="{ translate: `${indicateur.x}px 0`, opacity: indicateur.visible ? 1 : 0 }"
        >
          <img
            :key="indicateur.saut" src="/assets/img/genie-normal.svg" alt=""
            class="block h-3 w-auto -translate-x-1/2" :class="{ 'genie-saut': indicateur.saut > 0 }"
          >
        </span>
      </nav>

      <div class="topbar__actions ml-auto lg:ml-0">
        <label title="Langue du contenu">
          <span class="sr-only">Langue</span>
          <select
            v-model="langue" aria-label="Langue du contenu"
            class="h-8 cursor-pointer rounded-lg border border-g-line bg-transparent px-1.5 font-g-body text-xs font-medium text-g-text-muted"
          >
            <option v-for="l in langues" :key="l.nom" :value="l.nom">{{ l.nom }}</option>
          </select>
        </label>
        <div class="theme-switch" role="group" aria-label="Thème">
          <button type="button" title="Mode clair" :aria-pressed="theme === 'light'" @click="apply('light')"><svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10zM11 1h2v3h-2zm0 19h2v3h-2zM1 11h3v2H1zm19 0h3v2h-3zM4.2 5.6l1.4-1.4 2.1 2.1-1.4 1.4zm12.1 12.1 1.4-1.4 2.1 2.1-1.4 1.4zM4.2 18.4l2.1-2.1 1.4 1.4-2.1 2.1zM16.3 6.3l2.1-2.1 1.4 1.4-2.1 2.1z" /></svg><span>Clair</span></button>
          <button type="button" title="Mode sombre" :aria-pressed="theme === 'dark'" @click="apply('dark')"><svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M12.3 22a10 10 0 0 1-2.6-19.7 1 1 0 0 1 1.2 1.3 7.5 7.5 0 0 0 9.5 9.5 1 1 0 0 1 1.3 1.2A10 10 0 0 1 12.3 22z" /></svg><span>Sombre</span></button>
        </div>
        <span class="topbar__divider" aria-hidden="true" />
        <a class="icon-btn icon-btn--plain" href="https://github.com/superealabs/Genesis" target="_blank" rel="noopener" aria-label="GitHub"><svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 0a12 12 0 0 0-3.8 23.4c.6.1.8-.3.8-.6v-2.2c-3.3.7-4-1.4-4-1.4-.6-1.4-1.4-1.8-1.4-1.8-1-.7.1-.7.1-.7 1.2.1 1.8 1.2 1.8 1.2 1 1.8 2.8 1.3 3.5 1 .1-.8.4-1.3.7-1.6-2.7-.3-5.5-1.3-5.5-5.9 0-1.3.5-2.4 1.2-3.2-.1-.3-.5-1.5.1-3.2 0 0 1-.3 3.3 1.2a11.5 11.5 0 0 1 6 0C17.3 4.7 18.3 5 18.3 5c.6 1.7.2 2.9.1 3.2.8.8 1.2 1.9 1.2 3.2 0 4.6-2.8 5.6-5.5 5.9.4.4.8 1.1.8 2.2v3.3c0 .3.2.7.8.6A12 12 0 0 0 12 0z" /></svg></a>
        <button
          class="inline-grid size-8 cursor-pointer place-items-center rounded-lg border border-g-line bg-transparent text-g-text-muted lg:hidden"
          type="button" aria-controls="menu-mobile" :aria-expanded="open" aria-label="Menu" @click="open = !open"
        >
          <svg class="size-4 fill-current" viewBox="0 0 24 24" aria-hidden="true"><path d="M3 5h18v2H3zm0 6h18v2H3zm0 6h18v2H3z" /></svg>
        </button>
      </div>
    </div>

    <!-- ═══ Menu mobile : toutes les sections avec leurs pages ═══ -->
    <nav
      v-show="open" id="menu-mobile" aria-label="Navigation principale"
      class="absolute inset-x-0 top-full max-h-[calc(100vh-56px)] overflow-y-auto shadow-lg border-b border-g-line bg-g-bg px-5 pb-6 pt-2 lg:hidden"
    >
      <div v-for="m in menus" :key="m.id" class="border-b border-g-line py-3 last:border-b-0">
        <NuxtLink
          v-if="m.lien" :to="m.lien"
          class="flex h-11 items-center rounded-lg px-3 text-sm font-semibold hover:no-underline"
          :class="m.actif ? 'bg-g-primary text-g-primary-text' : 'text-g-text'"
        >
          {{ m.nom }}
        </NuxtLink>
        <template v-else>
          <p class="m-0 px-3 pb-1 text-xs font-semibold uppercase tracking-widest text-g-neutral-text">{{ m.nom }}</p>
          <NuxtLink
            v-for="p in m.pages" :key="p.id" :to="p.route" :aria-current="p.actif ? 'page' : undefined"
            class="flex min-h-11 items-center rounded-lg px-3 text-sm font-semibold hover:no-underline"
            :class="p.actif ? 'bg-g-primary text-g-primary-text' : 'text-g-menu-text'"
          >
            {{ p.nom }}
          </NuxtLink>
        </template>
      </div>
    </nav>
  </header>
</template>
