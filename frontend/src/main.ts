import { createApp } from 'vue'
import { createPinia } from 'pinia'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import { definePreset } from '@primeuix/themes'
import Aura from '@primeuix/themes/aura'
import App from './App.vue'
import router from './router'
import { setAuthFailureHandler } from './api/client'
import { useAuthStore } from './stores/auth'
import './assets/styles.css'
import 'primeicons/primeicons.css'

const SmartDeskPreset = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#fbf1ea',
      100: '#f6e0d2',
      200: '#eec2a9',
      300: '#e2a07f',
      400: '#cf7a52',
      500: '#bd5b30',
      600: '#b1461f',
      700: '#933817',
      800: '#752d14',
      900: '#5c2512',
      950: '#3a170b'
    },
    colorScheme: {
      light: {
        primary: {
          color: '#b1461f',
          contrastColor: '#fffdf8',
          hoverColor: '#933817',
          activeColor: '#752d14'
        },
        surface: {
          0: '#ffffff',
          50: '#faf7f2',
          100: '#f4eee2',
          200: '#e9e0cf',
          300: '#d9ccb6',
          400: '#b8a892',
          500: '#8f7f69',
          600: '#6f6353',
          700: '#554b3e',
          800: '#3a332a',
          900: '#231e18',
          950: '#17140f'
        },
        content: {
          background: '#faf7f2',
          hoverBackground: '#f1e9da',
          borderColor: '#e2d8c7',
          color: '#191510',
          hoverColor: '#191510'
        },
        text: {
          color: '#191510',
          hoverColor: '#000000',
          mutedColor: '#786a58',
          hoverMutedColor: '#5c5142'
        },
        formField: {
          background: '#fffdf8',
          borderColor: '#cbbda8',
          hoverBorderColor: '#b1461f',
          focusBorderColor: '#b1461f',
          color: '#191510',
          placeholderColor: '#9c8e7b'
        },
        overlay: {
          modal: {
            background: '#fffdf8',
            borderColor: '#cbbda8',
            shadow: 'none'
          }
        }
      }
    }
  },
  components: {
    button: {
      root: { borderRadius: '3px' }
    },
    inputtext: {
      root: { borderRadius: '3px' }
    },
    textarea: {
      root: { borderRadius: '3px' }
    },
    select: {
      root: { borderRadius: '3px' }
    },
    dialog: {
      root: { borderRadius: '4px' }
    },
    tag: {
      root: { borderRadius: '2px' }
    }
  }
})

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(PrimeVue, {
  theme: { preset: SmartDeskPreset, options: { darkModeSelector: '.dark' } },
  ripple: false
})
app.use(ToastService)

const auth = useAuthStore(pinia)
setAuthFailureHandler(() => {
  auth.clear()
  if (router.currentRoute.value.name !== 'login') {
    router.push({ name: 'login' })
  }
})

app.mount('#app')
