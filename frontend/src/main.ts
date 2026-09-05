import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/tokens.css'
import './styles/main.css'
import './styles/workspace.css'
import './styles/platform.css'
import './styles/element-overrides.css'
import './styles/premium.css'
import './styles/experience-upgrade.css'

import router from './router'
import App from './App.vue'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

app.mount('#app')
