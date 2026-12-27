<!--
  作用：教师自助注册页（成员 A）。
  校验两次密码一致后调用 /api/auth/register/teacher；注册成功返回登录页并预填用户名。
-->
<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElButton, ElInput, ElMessage } from 'element-plus'
import { registerTeacher } from '@/api/auth'
import { getErrorMessage } from '@/api/http'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const form = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: '',
})

async function submit() {
  const username = form.username.trim()
  const realName = form.realName.trim()
  if (!/^[A-Za-z0-9_]{4,50}$/.test(username)) {
    ElMessage.warning('用户名须为4-50位字母、数字或下划线')
    return
  }
  if (!realName) {
    ElMessage.warning('请输入真实姓名')
    return
  }
  if (form.password.length < 6 || form.password.length > 64) {
    ElMessage.warning('密码长度须为6-64位')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  loading.value = true
  try {
    await registerTeacher({
      username,
      realName,
      password: form.password,
      email: form.email.trim() || undefined,
      phone: form.phone.trim() || undefined,
    })
    ElMessage.success('教师账号注册成功，请登录')
    await router.push({
      name: 'login',
      query: {
        username,
        redirect: typeof route.query.redirect === 'string' ? route.query.redirect : undefined,
      },
    })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="register-page">
    <div class="register-card">
      <div class="top">
        <span class="mark">CP</span>
        <div>
          <p class="eyebrow">TEACHER REGISTRATION</p>
          <h1>注册教师账号</h1>
        </div>
      </div>
      <p class="description">教师可自助注册；学生账号由教师在班级名单中批量创建，管理员由系统引导配置。</p>

      <form @submit.prevent="submit">
        <div class="grid">
          <label class="field">
            <span>用户名 <i>*</i></span>
            <ElInput v-model="form.username" size="large" maxlength="50" placeholder="4-50位字母、数字或下划线" autocomplete="username" />
          </label>
          <label class="field">
            <span>真实姓名 <i>*</i></span>
            <ElInput v-model="form.realName" size="large" maxlength="50" placeholder="请输入姓名" autocomplete="name" />
          </label>
          <label class="field">
            <span>邮箱</span>
            <ElInput v-model="form.email" size="large" maxlength="100" placeholder="选填，用于个人资料" autocomplete="email" />
          </label>
          <label class="field">
            <span>手机号</span>
            <ElInput v-model="form.phone" size="large" maxlength="20" placeholder="选填" autocomplete="tel" />
          </label>
          <label class="field">
            <span>密码 <i>*</i></span>
            <ElInput v-model="form.password" type="password" show-password size="large" maxlength="64" placeholder="6-64位" autocomplete="new-password" />
          </label>
          <label class="field">
            <span>确认密码 <i>*</i></span>
            <ElInput v-model="form.confirmPassword" type="password" show-password size="large" maxlength="64" placeholder="再次输入密码" autocomplete="new-password" />
          </label>
        </div>
        <ElButton class="submit-button" type="primary" size="large" native-type="submit" :loading="loading">注册教师账号</ElButton>
      </form>
      <p class="back"><RouterLink to="/login">← 已有账号，返回登录</RouterLink></p>
    </div>
  </div>
</template>

<style scoped>
.register-page {
  display: grid;
  min-height: 100vh;
  padding: 36px 20px;
  place-items: center;
  background:
    radial-gradient(circle at 88% 8%, rgba(68, 173, 187, 0.22), transparent 29rem),
    radial-gradient(circle at 7% 91%, rgba(23, 107, 145, 0.16), transparent 28rem),
    #eef4f8;
}

.register-card {
  width: min(100%, 760px);
  padding: 36px 42px 30px;
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid #d7e3ec;
  border-radius: 19px;
  box-shadow: 0 24px 75px rgba(25, 65, 92, 0.13);
}

.top { display: flex; gap: 15px; align-items: center; }
.mark {
  display: grid;
  width: 48px;
  height: 48px;
  font-size: 15px;
  font-weight: 800;
  color: #123852;
  place-items: center;
  background: linear-gradient(135deg, #9ee7e2, #5bbdd1);
  border-radius: 14px 4px 14px 4px;
}
.eyebrow { margin: 0 0 3px; font-size: 9px; font-weight: 700; letter-spacing: 0.15em; color: #2b859c; }
h1 { margin: 0; font-size: 25px; color: var(--navy); }
.description { margin: 15px 0 24px; font-size: 13px; line-height: 1.8; color: var(--muted); }
.grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 2px 20px; }
.field { display: block; margin-bottom: 16px; }
.field > span { display: block; margin-bottom: 6px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { margin-left: 2px; font-style: normal; color: #c25c4a; }
.submit-button { width: 100%; margin-top: 5px; font-weight: 700; letter-spacing: 0.04em; }
.back { margin: 20px 0 0; font-size: 13px; text-align: center; }
.back a { color: var(--blue); }
@media (max-width: 640px) {
  .register-card { padding: 28px 22px 24px; }
  .grid { grid-template-columns: 1fr; }
}
</style>
