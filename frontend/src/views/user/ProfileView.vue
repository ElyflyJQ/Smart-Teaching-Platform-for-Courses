<!--
  作用：真实个人中心（成员 A）。
  通过 /api/users/me 加载并更新姓名/邮箱/手机号；修改密码成功后清空本地 token 并回到登录页。
-->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElButton, ElInput, ElMessage } from 'element-plus'
import { getMe, updateMe, changePassword } from '@/api/user'
import { getErrorMessage } from '@/api/http'
import type { UserProfile } from '@/api/auth'
import { roleLabels, useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()
const profile = ref<UserProfile | null>(auth.user)
const loading = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileForm = reactive({ realName: '', email: '', phone: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const roleLabel = computed(() => (profile.value ? roleLabels[profile.value.role] : '—'))

function fillProfile(user: UserProfile) {
  profile.value = user
  profileForm.realName = user.realName
  profileForm.email = user.email ?? ''
  profileForm.phone = user.phone ?? ''
}

async function loadProfile() {
  loading.value = true
  try {
    const user = await getMe()
    fillProfile(user)
    auth.updateUser(user)
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (!profileForm.realName.trim()) {
    ElMessage.warning('真实姓名不能为空')
    return
  }
  savingProfile.value = true
  try {
    const user = await updateMe({
      realName: profileForm.realName.trim(),
      email: profileForm.email.trim() || undefined,
      phone: profileForm.phone.trim() || undefined,
    })
    fillProfile(user)
    auth.updateUser(user)
    ElMessage.success('个人资料已保存')
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    savingProfile.value = false
  }
}

async function submitPassword() {
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  if (passwordForm.newPassword.length < 6 || passwordForm.newPassword.length > 64) {
    ElMessage.warning('新密码长度须为6-64位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    const username = profile.value?.username
    auth.logout()
    await router.replace({ name: 'login', query: username ? { username } : {} })
  } catch (error) {
    ElMessage.error(getErrorMessage(error))
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>

<template>
  <section v-loading="loading" class="profile-page">
    <header class="profile-head">
      <div class="avatar">{{ (profile?.realName || '用').slice(0, 1) }}</div>
      <div>
        <p class="kicker">MY ACCOUNT / 成员 A · 用户与认证</p>
        <h2>{{ profile?.realName || '个人中心' }}</h2>
        <div class="meta">
          <span class="role-pill">{{ roleLabel }}</span>
          <span>@{{ profile?.username }}</span>
          <span v-if="profile?.studentNo">学号 {{ profile.studentNo }}</span>
          <span class="status" :class="{ off: profile?.status !== 1 }">{{ profile?.status === 1 ? '账号启用中' : '账号已停用' }}</span>
        </div>
      </div>
    </header>

    <div class="info-strip">
      <div><span>最近登录</span><strong>{{ formatDateTime(profile?.lastLoginAt) }}</strong></div>
      <div><span>注册时间</span><strong>{{ formatDateTime(profile?.createdAt) }}</strong></div>
      <div><span>账号角色</span><strong>{{ roleLabel }}</strong></div>
      <div><span>登录方式</span><strong>JWT 访问令牌</strong></div>
    </div>

    <div class="panels">
      <article class="panel-card">
        <div class="card-title"><span>01</span><div><h3>个人资料</h3><p>用户名、学号和角色不可自行修改。</p></div></div>
        <form @submit.prevent="saveProfile">
          <label class="field"><span>登录用户名</span><ElInput :model-value="profile?.username || ''" size="large" disabled /></label>
          <label v-if="profile?.studentNo" class="field"><span>学号</span><ElInput :model-value="profile.studentNo" size="large" disabled /></label>
          <div class="two-cols">
            <label class="field"><span>真实姓名 <i>*</i></span><ElInput v-model="profileForm.realName" size="large" maxlength="50" /></label>
            <label class="field"><span>手机号</span><ElInput v-model="profileForm.phone" size="large" maxlength="20" placeholder="选填" /></label>
          </div>
          <label class="field"><span>邮箱</span><ElInput v-model="profileForm.email" size="large" maxlength="100" placeholder="选填；清空后保存可移除邮箱" /></label>
          <ElButton type="primary" native-type="submit" :loading="savingProfile">保存个人资料</ElButton>
        </form>
      </article>

      <article class="panel-card warm">
        <div class="card-title"><span>02</span><div><h3>修改登录密码</h3><p>修改成功后会退出当前会话，请使用新密码重新登录。</p></div></div>
        <form @submit.prevent="submitPassword">
          <label class="field"><span>原密码 <i>*</i></span><ElInput v-model="passwordForm.oldPassword" type="password" show-password size="large" autocomplete="current-password" /></label>
          <label class="field"><span>新密码 <i>*</i></span><ElInput v-model="passwordForm.newPassword" type="password" show-password size="large" maxlength="64" placeholder="6-64位" autocomplete="new-password" /></label>
          <label class="field"><span>确认新密码 <i>*</i></span><ElInput v-model="passwordForm.confirmPassword" type="password" show-password size="large" maxlength="64" placeholder="再次输入新密码" autocomplete="new-password" /></label>
          <ElButton type="warning" plain native-type="submit" :loading="savingPassword">修改密码并重新登录</ElButton>
        </form>
      </article>
    </div>
  </section>
</template>

<style scoped>
.profile-page { min-height: 320px; }
.profile-head { display: flex; gap: 20px; align-items: center; margin-bottom: 24px; }
.avatar {
  display: grid; flex: 0 0 72px; width: 72px; height: 72px; place-items: center;
  font-size: 28px; font-weight: 800; color: #fff; background: linear-gradient(145deg, #1c718f, #153d59);
  border-radius: 20px 6px 20px 6px; box-shadow: 0 12px 24px rgba(23, 59, 87, .2);
}
.kicker { margin: 0 0 4px; font-size: 10px; font-weight: 700; letter-spacing: .13em; color: #2c8aa2; }
h2 { margin: 0; font-size: 29px; color: var(--navy); line-height: 1.3; }
.meta { display: flex; flex-wrap: wrap; gap: 9px; align-items: center; margin-top: 7px; font-size: 12px; color: var(--muted); }
.role-pill { padding: 2px 9px; font-weight: 700; color: #17647c; background: #e6f4f8; border-radius: 999px; }
.status { color: #1e7e61; }
.status::before { display: inline-block; width: 6px; height: 6px; margin-right: 4px; content: ""; background: #2fb58b; border-radius: 50%; }
.status.off { color: #b45645; }
.status.off::before { background: #c96553; }
.info-strip { display: grid; grid-template-columns: repeat(4, 1fr); gap: 1px; margin-bottom: 22px; overflow: hidden; background: #d7e3ec; border: 1px solid #d7e3ec; border-radius: 12px; }
.info-strip div { padding: 14px 17px; background: rgba(255,255,255,.9); }
.info-strip span { display: block; margin-bottom: 4px; font-size: 10px; color: #7a8c99; }
.info-strip strong { font-size: 13px; font-weight: 700; color: #29485e; }
.panels { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(0, .92fr); gap: 19px; }
.panel-card { padding: 25px 27px; background: rgba(255,255,255,.93); border: 1px solid var(--line); border-radius: 15px; box-shadow: 0 10px 30px rgba(31,66,92,.045); }
.panel-card.warm { background: linear-gradient(145deg, #fffdf8, #fffaf1); border-color: #eedfc6; }
.card-title { display: flex; gap: 11px; align-items: flex-start; margin-bottom: 19px; }
.card-title > span { padding-top: 3px; font-size: 10px; font-weight: 800; letter-spacing: .08em; color: #1c8ca1; }
.card-title h3 { margin: 0; font-size: 17px; color: var(--navy); }
.card-title p { margin: 4px 0 0; font-size: 11px; line-height: 1.65; color: #738693; }
.field { display: block; margin-bottom: 15px; }
.field > span { display: block; margin-bottom: 6px; font-size: 12px; font-weight: 700; color: #3b5264; }
.field i { font-style: normal; color: #c25c4a; }
.two-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
@media (max-width: 960px) { .panels { grid-template-columns: 1fr; } .info-strip { grid-template-columns: 1fr 1fr; } }
@media (max-width: 560px) { .profile-head { align-items: flex-start; } .two-cols { grid-template-columns: 1fr; } }
</style>

