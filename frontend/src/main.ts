import { createApp } from 'vue'
import App from './App.vue'
import {isDesign} from './choiceDesign'
import './style.css'

import './dialogue.css'

import './opening.css'

const params=new URLSearchParams(location.search)
const design=params.get('choices')
if(params.get('scene')==='piano'){
  import('./PianoEvening.vue').then(({default:Evening})=>createApp(Evening).mount('#app'))
}else if(isDesign(design)){
  import('./ChoicePreview.vue').then(({default:Preview})=>createApp(Preview,{design}).mount('#app'))
}else{
  createApp(App).mount('#app')
}
