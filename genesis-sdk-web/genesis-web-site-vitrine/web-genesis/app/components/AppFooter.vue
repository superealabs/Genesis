<script setup lang="ts">
import { useNavigation } from '~/services/ui/Navigation'
import { useTextes, useLangue } from '~/services/ui/Langue'
const { navbars } = useNavigation()
const { t, page, rubrique } = useTextes()
const { lien } = useLangue()
</script>

<template>
  <footer class="footer">
    <div class="footer__inner">
      <div>
        <NuxtLink class="brand" :to="lien('/')"><img src="/assets/img/genie-normal.svg" alt=""><span>Genesis</span></NuxtLink>
        <p class="footer__desc">{{ t('footerDescription') }}</p>
      </div>
      <div v-for="n in navbars" :key="n.id">
        <h5>{{ rubrique(n) }}</h5>
        <NuxtLink v-for="c in n.contents" :key="c.id" :to="lien(c.route)">{{ page(c) }}</NuxtLink>
      </div>
    </div>
    <div class="footer__bottom">
      <span>© {{ new Date().getFullYear() }} Genesis. {{ t('footerLicence') }}</span>
      <a href="https://github.com/superealabs/Genesis" target="_blank" rel="noopener">github.com/superealabs/Genesis</a>
    </div>
  </footer>
</template>
