<!--
  作用：真实登录页（成员 A）。
  调用 POST /api/auth/login，成功后保存 JWT 与用户资料到 Pinia/localStorage，并跳转原目标页。
-->
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElButton, ElInput, ElMessage } from 'element-plus'
import { login } from '@/api/auth'
import { getErrorMessage } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({
  username: typeof route.query.username === 'string' ? route.query.username : '',
  password: '',
})

async function submit() {
  if (!form.username.trim() || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const result = await login({ username: form.username.trim(), password: form.password })
    auth.setSession(result)
    ElMessage.success(`欢迎，${result.user.realName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.push(redirect)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="intro">
      <div class="intro-badge">2026 专业实践 / SMART TEACHING</div>
      <h1>课程智慧<br />教学平台</h1>
      <p class="intro-text">
        统一账号，让教师、学生与管理员安全进入各自的业务空间。A 线已接入真实 JWT 认证、个人中心与班级学生管理。
      </p>
      <div class="flow">
        <span><b>01</b> 注册或使用教师账号登录</span>
        <span><b>02</b> 创建班级并导入学生名单</span>
        <span><b>03</b> 学生使用学号与初始密码登录</span>
      </div>
      <p class="version">ACCOUNT &amp; CLASS / READY</p>
    </section>

    <section class="panel">
      <div class="panel-inner">
        <p class="eyebrow">SIGN IN</p>
        <h2>登录你的账号</h2>
        <p class="description">教师、学生和管理员使用同一入口，后端根据账号角色返回权限。</p>

        <form @submit.prevent="submit">
          <label class="field">
            <span>用户名</span>
            <ElInput
              v-model="form.username"
              size="large"
              placeholder="请输入用户名"
              autocomplete="username"
              maxlength="50"
              clearable
            />
          </label>
          <label class="field">
            <span>密码</span>
            <ElInput
              v-model="form.password"
              type="password"
              show-password
              size="large"
              placeholder="请输入密码"
              autocomplete="current-password"
              maxlength="64"
            />
          </label>
          <ElButton class="enter-button" type="primary" size="large" native-type="submit" :loading="loading">
            登录
          </ElButton>
        </form>

        <div class="switch-line">
          还没有教师账号？
          <RouterLink :to="{ name: 'register', query: { redirect: route.query.redirect } }">教师注册</RouterLink>
        </div>
        <p class="footnote">学生账号由教师导入班级名单时批量建立，默认初始密码为 123456，首次登录后请尽快修改。</p>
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
  box-shadow: 0 0 0 35px rgba(124, 222, 222, 0.035), 0 0 0 70px rgba(124, 222, 222, 0.028);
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
  max-width: 540px;
  margin: 28px 0 0;
  font-size: 15px;
  line-height: 1.9;
  color: #bbd1df;
}

.flow {
  display: flex;
  flex-direction: column;
  gap: 11px;
  margin-top: 30px;
  font-size: 13px;
  color: #c9dce8;
}

.flow b {
  margin-right: 11px;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: #7ed9db;
}

.version {
  margin-top: 46px;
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
  width: min(100%, 425px);
  padding: 38px 37px 32px;
  background: rgba(255, 255, 255, 0.95);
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

.field {
  display: block;
  margin-bottom: 19px;
}

.field > span {
  display: block;
  margin-bottom: 7px;
  font-size: 12px;
  font-weight: 700;
  color: #3b5264;
}

.enter-button {
  width: 100%;
  margin-top: 5px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.switch-line {
  margin-top: 22px;
  font-size: 13px;
  color: #708391;
  text-align: center;
}

.switch-line a {
  margin-left: 4px;
  font-weight: 700;
  color: var(--blue);
}

.footnote {
  margin: 16px 0 0;
  font-size: 11px;
  line-height: 1.75;
  color: #7a8b99;
}

@media (max-width: 820px) {
  .login-page { display: block; }
  .intro { min-height: auto; padding: 42px 30px; }
  .intro h1 { font-size: 40px; }
  .version { margin-top: 25px; }
  .panel { padding: 30px 18px 45px; }
}
</style>
