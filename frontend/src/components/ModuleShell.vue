<!--
  作用：九个业务模块共用的占位外壳。
  只展示负责人、目标范围和“尚未实现”状态；各模块成员正式开发时，用自己的真实页面替换对应 ShellView。
-->
<script setup lang="ts">
import { computed } from 'vue'
import { ElAlert, ElTag } from 'element-plus'
import { findModule } from '@/config/moduleCatalog'

const props = defineProps<{ moduleKey: string }>()
const item = computed(() => findModule(props.moduleKey))
</script>

<template>
  <section v-if="item" class="shell-page">
    <div class="shell-head">
      <div>
        <p class="kicker">成员 {{ item.owner }} / MODULE SHELL</p>
        <h2>{{ item.title }}</h2>
        <p class="lead">{{ item.summary }}</p>
      </div>
      <ElTag type="warning" effect="plain" size="large">仅外壳 · 待实现</ElTag>
    </div>

    <ElAlert
      title="当前页面是用于确认分工与页面入口的占位外壳，不包含真实业务功能或模拟数据。"
      type="warning"
      :closable="false"
      show-icon
    />

    <div class="shell-grid">
      <article class="scope-card">
        <p class="card-label">计划实现范围</p>
        <ol>
          <li v-for="line in item.scope" :key="line">{{ line }}</li>
        </ol>
      </article>
      <aside class="rule-card">
        <p class="card-label">开发接入约定</p>
        <ul>
          <li>页面目录：<code>src/views/{{ item.key }}/</code></li>
          <li>接口封装：<code>src/api/{{ item.key }}.ts</code></li>
          <li>后端入口：<code>module/{{ item.key }}</code></li>
          <li>每个接口返回统一 <code>ApiResponse</code>，列表使用分页结构。</li>
        </ul>
      </aside>
    </div>

    <div class="next-step">
      <span class="step-number">NEXT</span>
      <p>
        请成员 {{ item.owner }} 先确认本模块验收清单和接口契约，再把占位页替换为真实页面、Service、Mapper 与数据库迁移。
      </p>
    </div>
  </section>
</template>

<style scoped>
.shell-page {
  display: flex;
  flex-direction: column;
  gap: 23px;
}

.shell-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.kicker {
  margin: 0 0 6px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  color: #2e869f;
}

h2 {
  margin: 0;
  font-size: clamp(25px, 3.3vw, 35px);
  line-height: 1.3;
  color: var(--navy);
}

.lead {
  max-width: 660px;
  margin: 8px 0 0;
  color: var(--muted);
}

.shell-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(0, 0.82fr);
  gap: 18px;
}

.scope-card,
.rule-card {
  padding: 23px 25px;
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: 0 9px 30px rgba(31, 66, 92, 0.045);
}

.card-label {
  margin: 0 0 12px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #2e869f;
}

ol,
ul {
  padding-left: 21px;
  margin: 0;
}

li {
  margin: 8px 0;
  color: #334b5e;
}

li::marker {
  color: #1b8791;
  font-weight: 700;
}

.rule-card {
  background: linear-gradient(145deg, #f8fcfe, #edf6fa);
}

.rule-card li {
  margin: 10px 0;
  font-size: 13px;
  color: #476176;
}

code {
  padding: 2px 5px;
  font-family: "Cascadia Code", Consolas, monospace;
  font-size: 12px;
  color: #1a657d;
  background: rgba(23, 107, 145, 0.075);
  border-radius: 4px;
}

.next-step {
  display: flex;
  gap: 15px;
  align-items: flex-start;
  padding: 17px 20px;
  background: rgba(23, 59, 87, 0.93);
  border-radius: 12px;
  color: #eaf3f8;
}

.step-number {
  flex: 0 0 auto;
  padding-top: 3px;
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.13em;
  color: #8ce1dd;
}

.next-step p {
  margin: 0;
  font-size: 13px;
}

@media (max-width: 760px) {
  .shell-grid {
    grid-template-columns: 1fr;
  }
}
</style>

