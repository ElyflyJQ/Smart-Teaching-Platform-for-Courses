<!-- 作用：已登录但角色无权访问某页时的 403 提示页。 -->
<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <main class="forbidden">
    <p class="code">403</p>
    <h1>当前角色无权访问该页面</h1>
    <p>班级与学生管理仅对教师和管理员开放；学生可以在个人中心查看自己的资料。</p>
    <RouterLink to="/dashboard">返回工作台</RouterLink>
  </main>
</template>

<style scoped>
.forbidden { display: grid; min-height: 100vh; padding: 30px; place-content: center; justify-items: center; text-align: center; }
.code { margin: 0; font-size: 72px; font-weight: 800; line-height: 1; color: #f0c5b8; }
h1 { margin: 12px 0 5px; color: var(--navy); }
p { color: var(--muted); }
a { padding: 8px 17px; margin-top: 12px; font-size: 13px; color: #fff; background: var(--blue); border-radius: 8px; }
</style>
