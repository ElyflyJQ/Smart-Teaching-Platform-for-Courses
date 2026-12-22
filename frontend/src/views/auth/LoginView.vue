<!--
  作用：登录/注册入口的视觉外壳（成员 A 负责替换为真实认证页面）。
  当前不校验账号密码、不申请 token；按钮只进入纯前端预览，不是登录实现。
-->
<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElButton, ElRadioButton, ElRadioGroup } from 'element-plus'
import { roleLabels, useAuthStore, type Role } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const selectedRole = ref<Role>('STUDENT')

function enterShell() {
  auth.enterPreview(selectedRole.value)
  router.push('/dashboard')
}
</script>

<template>
  <div class="login-page">
    <section class="intro">
      <div class="intro-badge">2026 专业实践 / SCAFFOLD</div>
      <h1>课程智慧<br />教学平台</h1>
      <p class="intro-text">
        一份源码、一个可执行 jar、一台电脑。四位成员在统一骨架上，各自完成属于自己的纵向业务模块。
      </p>
      <div class="stack-list">
        <span>Java 17</span>
        <span>Spring Boot 3</span>
        <span>Vue 3</span>
        <span>TypeScript</span>
        <span>MySQL 8</span>
      </div>
      <p class="version">SCAFFOLD / v0.1.0</p>
    </section>

    <section class="panel">
      <div class="panel-inner">
        <p class="eyebrow">PREVIEW ENTRY</p>
        <h2>进入项目外壳</h2>
        <p class="description">
          这里只是前端界面预览。真实的教师/学生登录、JWT 与角色权限由成员 A 在用户模块中实现。
        </p>

        <div class="role-block">
          <span class="role-label">选择一个预览角色</span>
          <ElRadioGroup v-model="selectedRole" size="large">
            <ElRadioButton v-for="(label, key) in roleLabels" :key="key" :value="key">
              {{ label }}
            </ElRadioButton>
          </ElRadioGroup>
        </div>

        <ElButton class="enter-button" type="primary" size="large" @click="enterShell">
          进入外壳预览
        </ElButton>

        <p class="footnote">
          当前不连接后端、不需要密码。所有业务页面均为占位，并明确标注“仅外壳 · 待实现”。
        </p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(380px, 0.95fr);
  min-height: 100vh;
  background: #f2f7fa;
}

.intro {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: clamp(40px, 7vw, 110px);
  overflow: hidden;
  color: #e9f3fa;
  background:
    radial-gradient(circle at 84% 16%, rgba(72, 183, 194, 0.36), transparent 23rem),
    radial-gradient(circle at 7% 88%, rgba(51, 139, 166, 0.27), transparent 24rem),
    linear-gradient(145deg, #123852 0%, #0e2b41 65%, #0c2538 100%);
}

.intro::after {
  position: absolute;
  right: -80px;
  bottom: -110px;
  width: 330px;
  height: 330px;
  content: "";
  border: 1px solid rgba(124, 222, 222, 0.22);
  border-radius: 50%;
  box-shadow:
    0 0 0 35px rgba(124, 222, 222, 0.035),
    0 0 0 70px rgba(124, 222, 222, 0.028);
}

.intro-badge {
  align-self: flex-start;
  padding: 5px 12px;
  margin-bottom: 28px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.15em;
  color: #a4e7e5;
  border: 1px solid rgba(137, 224, 223, 0.32);
  border-radius: 999px;
}

.intro h1 {
  margin: 0;
  font-size: clamp(43px, 6vw, 76px);
  font-weight: 800;
  line-height: 1.22;
  letter-spacing: 0.015em;
}

.intro-text {
  max-width: 510px;
  margin: 28px 0 0;
  font-size: 15px;
  line-height: 1.9;
  color: #bbd1df;
}

.stack-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  max-width: 500px;
  margin-top: 32px;
}

.stack-list span {
  padding: 4px 10px;
  font-size: 10px;
  color: #c1dbe8;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 5px;
}

.version {
  margin-top: 48px;
  font-size: 9px;
  letter-spacing: 0.17em;
  color: #6e9bb4;
}

.panel {
  display: grid;
  place-items: center;
  padding: 40px;
  background:
    linear-gradient(90deg, rgba(210, 225, 235, 0.35) 1px, transparent 1px) 0 0 / 42px 42px,
    linear-gradient(rgba(210, 225, 235, 0.35) 1px, transparent 1px) 0 0 / 42px 42px,
    #f5f9fb;
}

.panel-inner {
  width: min(100%, 415px);
  padding: 37px 36px 32px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid #d9e4ec;
  border-radius: 17px;
  box-shadow: 0 22px 70px rgba(26, 65, 92, 0.11);
}

.eyebrow {
  margin: 0 0 7px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.15em;
  color: #2b859c;
}

.panel h2 {
  margin: 0;
  font-size: 27px;
  color: var(--navy);
}

.description {
  margin: 11px 0 25px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--muted);
}

.role-block {
  margin-bottom: 21px;
}

.role-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #3b5264;
}

.enter-button {
  width: 100%;
  font-weight: 700;
  letter-spacing: 0.03em;
}

.footnote {
  margin: 18px 0 0;
  font-size: 11px;
  line-height: 1.75;
  color: #7a8b99;
}

@media (max-width: 820px) {
  .login-page {
    display: block;
  }

  .intro {
    min-height: auto;
    padding: 42px 30px;
  }

  .intro h1 {
    font-size: 40px;
  }

  .version {
    margin-top: 25px;
  }

  .panel {
    padding: 30px 18px 45px;
  }
}
</style>

