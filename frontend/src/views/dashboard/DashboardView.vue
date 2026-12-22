<!--
  作用：项目外壳总览页。
  展示技术路线、九项模块状态和四位负责人；不请求后端，不包含任何业务数据。
-->
<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { moduleCatalog } from '@/config/moduleCatalog'
</script>

<template>
  <section class="dashboard">
    <article class="hero">
      <div class="hero-copy">
        <p class="eyebrow">ONE REPOSITORY · FOUR OWNERS · ONE MACHINE</p>
        <h2>骨架已就位，<br />业务留给每个负责人。</h2>
        <p class="hero-text">
          当前仓库只提供公共技术底座、模块边界与占位页面。九项业务全部待实现，
          每条业务线都由一位成员从 Vue 页面一直做到 MySQL 与联调。
        </p>
      </div>
      <div class="hero-art" aria-hidden="true">
        <div class="orbit orbit-one"></div>
        <div class="orbit orbit-two"></div>
        <div class="hero-core">CP</div>
        <span class="node node-a">A</span>
        <span class="node node-b">B</span>
        <span class="node node-c">C</span>
        <span class="node node-d">D</span>
      </div>
    </article>

    <div class="facts">
      <div class="fact"><strong>09</strong><span>业务模块<br />均为占位外壳</span></div>
      <div class="fact"><strong>04</strong><span>纵向负责人<br />全栈交付</span></div>
      <div class="fact"><strong>01</strong><span>可执行 jar<br />最终单机运行</span></div>
      <div class="fact accent"><strong>0</strong><span>已实现业务接口<br />骨架阶段</span></div>
    </div>

    <div class="section-heading">
      <div>
        <p class="eyebrow">MODULE MAP</p>
        <h2>九项功能外壳</h2>
      </div>
      <span class="hint">点击卡片查看各自范围</span>
    </div>

    <div class="module-grid">
      <RouterLink v-for="item in moduleCatalog" :key="item.key" :to="item.path" class="module-card">
        <div class="card-top">
          <span class="owner-badge">成员 {{ item.owner }}</span>
          <span class="state">SHELL</span>
        </div>
        <h3>{{ item.title }}</h3>
        <p>{{ item.summary }}</p>
        <div class="card-foot">
          <span>{{ item.ownerLabel.split(' · ')[1] }}</span>
          <span class="arrow">查看模块 →</span>
        </div>
      </RouterLink>
    </div>

    <div class="principles">
      <div>
        <span class="principle-index">01</span>
        <h3>先骨架，再分支</h3>
        <p>main 始终保持可运行；成员从 main 开功能分支，小步 PR 合入，不各建一个项目再拼接。</p>
      </div>
      <div>
        <span class="principle-index">02</span>
        <h3>只走自己的纵向</h3>
        <p>每个模块自己的 controller → service → mapper → MySQL 由同一成员负责；跨模块只调用对方 api 包。</p>
      </div>
      <div>
        <span class="principle-index">03</span>
        <h3>不引入额外运行前提</h3>
        <p>不使用 Docker、微服务、Redis 或 Nginx；Vue 构建产物打入 jar，演示只需本机 MySQL。</p>
      </div>
    </div>
  </section>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 29px;
}

.hero {
  display: flex;
  gap: 32px;
  align-items: center;
  justify-content: space-between;
  min-height: 250px;
  padding: 39px clamp(28px, 4vw, 52px);
  overflow: hidden;
  color: #e9f3f9;
  background:
    radial-gradient(circle at 86% 12%, rgba(78, 181, 193, 0.37), transparent 19rem),
    linear-gradient(117deg, #133852 0%, #12344e 53%, #0c2b42 100%);
  border-radius: 19px;
  box-shadow: 0 18px 48px rgba(18, 54, 80, 0.16);
}

.hero-copy {
  position: relative;
  z-index: 1;
  max-width: 640px;
}

.eyebrow {
  margin: 0 0 7px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: #68bdc9;
}

.hero h2 {
  margin: 0;
  font-size: clamp(28px, 3.8vw, 42px);
  line-height: 1.38;
  letter-spacing: 0.015em;
}

.hero-text {
  max-width: 560px;
  margin: 18px 0 0;
  font-size: 13px;
  line-height: 1.9;
  color: #b9cfde;
}

.hero-art {
  position: relative;
  flex: 0 0 192px;
  width: 192px;
  height: 192px;
}

.hero-core {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  width: 66px;
  height: 66px;
  place-items: center;
  font-size: 18px;
  font-weight: 800;
  color: #0e374e;
  background: linear-gradient(145deg, #a1ece4, #65c9d3);
  border-radius: 17px 5px 17px 5px;
  transform: translate(-50%, -50%);
  box-shadow: 0 0 35px rgba(111, 221, 220, 0.27);
}

.orbit {
  position: absolute;
  border: 1px solid rgba(137, 223, 224, 0.24);
  border-radius: 50%;
}

.orbit-one {
  inset: 19px;
}

.orbit-two {
  inset: -7px;
  border-color: rgba(137, 223, 224, 0.11);
}

.node {
  position: absolute;
  display: grid;
  width: 29px;
  height: 29px;
  place-items: center;
  font-size: 11px;
  font-weight: 800;
  color: #a9e4e5;
  background: #1c4a64;
  border: 1px solid rgba(141, 223, 222, 0.35);
  border-radius: 50%;
}

.node-a { top: 11px; left: 51%; }
.node-b { top: 48%; right: 9px; }
.node-c { bottom: 10px; left: 50%; }
.node-d { top: 46%; left: 9px; }

.facts {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.fact {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 17px 18px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid var(--line);
  border-radius: 12px;
}

.fact strong {
  font-size: 29px;
  font-weight: 800;
  line-height: 1;
  color: var(--navy);
  letter-spacing: -0.03em;
}

.fact span {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
}

.fact.accent {
  background: #fff9ee;
  border-color: #f1dfbb;
}

.fact.accent strong {
  color: var(--warm);
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: 5px;
}

.section-heading h2 {
  margin: 0;
  font-size: 24px;
  color: var(--navy);
}

.hint {
  font-size: 11px;
  color: var(--muted);
}

.module-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 15px;
}

.module-card {
  display: flex;
  flex-direction: column;
  min-height: 192px;
  padding: 20px 21px 16px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid var(--line);
  border-radius: 13px;
  transition: border-color 0.18s ease, transform 0.18s ease, box-shadow 0.18s ease;
}

.module-card:hover {
  border-color: #76b7c9;
  transform: translateY(-3px);
  box-shadow: 0 12px 28px rgba(26, 82, 108, 0.1);
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.owner-badge {
  padding: 2px 8px;
  font-size: 10px;
  font-weight: 700;
  color: #1b7189;
  background: #e9f5f9;
  border-radius: 5px;
}

.state {
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 0.13em;
  color: #9caab6;
}

.module-card h3 {
  margin: 12px 0 5px;
  font-size: 17px;
  color: var(--navy);
}

.module-card p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--muted);
}

.card-foot {
  display: flex;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 13px;
  font-size: 10px;
  color: #8293a1;
}

.arrow {
  color: #1c7d96;
  font-weight: 700;
}

.principles {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
  padding: 29px 30px;
  margin-top: 3px;
  background: #163b56;
  border-radius: 15px;
  color: #dfeef6;
}

.principle-index {
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.14em;
  color: #6ccbd1;
}

.principles h3 {
  margin: 6px 0 5px;
  font-size: 14px;
  color: #f3fafc;
}

.principles p {
  margin: 0;
  font-size: 11.5px;
  line-height: 1.8;
  color: #abc7d8;
}

@media (max-width: 1020px) {
  .module-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .facts {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 720px) {
  .hero-art {
    display: none;
  }

  .module-grid,
  .principles {
    grid-template-columns: 1fr;
  }
}
</style>

