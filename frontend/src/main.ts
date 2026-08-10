import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './assets/premium.css'
import './styles/main.css'
import './styles/tokens.css'
import './styles/workspace.css'
import './styles/platform.css'
import './styles/element-overrides.css'
import './styles/refinement.css'
import './styles/premium-layout.css'

import router from './router'
import App from './App.vue'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

app.mount('#app')
