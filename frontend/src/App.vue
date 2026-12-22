<!--
  作用：应用根组件，仅提供全局路由出口。
  页面框架由 layouts/MainLayout.vue 承载，业务页面由各成员在 views/<模块>/ 下实现。
-->
<template>
  <router-view />
</template>

