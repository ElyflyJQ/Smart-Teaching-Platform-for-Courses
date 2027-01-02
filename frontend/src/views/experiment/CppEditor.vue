<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { basicSetup, EditorView } from 'codemirror'
import { keymap } from '@codemirror/view'
import { indentWithTab } from '@codemirror/commands'
import { cpp } from '@codemirror/lang-cpp'
import { oneDark } from '@codemirror/theme-one-dark'
const model = defineModel<string>()
const host = ref<HTMLDivElement>()
let view: EditorView | undefined
onMounted(() => {
  view = new EditorView({
    parent: host.value, doc: model.value ?? '',
    extensions: [basicSetup, cpp(), oneDark, keymap.of([indentWithTab]),
      EditorView.contentAttributes.of({'aria-label':'C++ 代码'}),
      EditorView.updateListener.of(e => { if (e.docChanged) model.value = e.state.doc.toString() })]
  })
})
watch(model, value => {
  if (view && view.state.doc.toString() !== value)
    view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: value ?? '' } })
})
onBeforeUnmount(() => view?.destroy())
</script>
<template><div ref="host" class="editor" /></template>
<style scoped>
.editor { margin-bottom:14px; overflow:hidden; border-radius:10px; }
.editor :deep(.cm-editor) { height:320px; font-size:15px; }
.editor :deep(.cm-scroller) { font-family:Consolas,monospace; }
</style>
