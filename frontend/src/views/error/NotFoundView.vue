<!-- 作用：未匹配路由的 404 外壳页面；正式页面接入后可替换为统一错误页。 -->
<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <main class="not-found">
    <p class="code">404</p>
    <h1>这个页面不在外壳里</h1>
    <p>请从项目总览进入已有模块，或回到登录预览页。</p>
    <RouterLink to="/dashboard">返回项目外壳总览</RouterLink>
  </main>
</template>

<style scoped>
.not-found {
  display: grid;
  min-height: 100vh;
  padding: 30px;
  place-content: center;
  justify-items: center;
  text-align: center;
}

.code {
  margin: 0;
  font-size: 72px;
  font-weight: 800;
  line-height: 1;
  color: #b8d8e3;
}

h1 {
  margin: 10px 0 4px;
  color: var(--navy);
}

a {
  padding: 8px 16px;
  margin-top: 12px;
  font-size: 13px;
  color: #ffffff;
  background: var(--blue);
  border-radius: 8px;
}
</style>
