import { createApp } from 'vue'
import App from './App.vue'
import {isDesign} from './choiceDesign'
import './style.css'

import './dialogue.css'

import './opening.css'

const design=new URLSearchParams(location.search).get('choices')
if(isDesign(design)){
  import('./ChoicePreview.vue').then(({default:Preview})=>createApp(Preview,{design}).mount('#app'))
}else{
  createApp(App).mount('#app')
}
