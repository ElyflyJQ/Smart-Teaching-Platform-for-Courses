<!--
  作用：登录后的整体页面框架（侧边导航 + 顶栏 + 内容区）。
  成员 A 已接入真实登录态：按角色隐藏无权入口，顶部显示当前用户，退出登录会清空 JWT。
-->
<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { moduleCatalog, type ModuleCard } from '@/config/moduleCatalog'
import { useAuthStore } from '@/stores/auth'

interface NavGroup {
  ownerLabel: string
  items: ModuleCard[]
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const visibleModules = computed<ModuleCard[]>(() =>
  moduleCatalog.filter((item) => !item.allowedRoles || item.allowedRoles.includes(auth.role)),
)

const groups = computed<NavGroup[]>(() => {
  const result: NavGroup[] = []
  for (const item of visibleModules.value) {
    const existing = result.find((group) => group.ownerLabel === item.ownerLabel)
    if (existing) {
      existing.items.push(item)
    } else {
      result.push({ ownerLabel: item.ownerLabel, items: [item] })
    }
  }
  return result
})

const currentTitle = computed(() => {
  const title = route.meta.title
  return typeof title === 'string' ? title : '项目外壳总览'
})

const activeMenu = computed(() => {
  const configured = route.meta.activeMenu
  return typeof configured === 'string' ? configured : route.path
})

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <div class="app-frame">
    <aside class="sidebar">
      <RouterLink to="/dashboard" class="brand">
        <span class="brand-mark">CP</span>
        <span>
          <strong>课程智慧教学平台</strong>
          <small>SMART TEACHING PLATFORM</small>
        </span>
      </RouterLink>

      <nav class="nav" aria-label="项目模块导航">
        <RouterLink
          to="/dashboard"
          class="nav-link nav-home"
          :class="{ 'is-active': route.path === '/dashboard' }"
        >
          <span class="nav-dot"></span>
          工作台
        </RouterLink>

        <section v-if="auth.role === 'ADMIN'" class="nav-group">
          <p class="group-label">管理员控制台</p>
          <RouterLink
            to="/admin/users"
            class="nav-link"
            :class="{ 'is-active': activeMenu === '/admin/users' }"
          >
            <span class="nav-dot"></span>
            用户管理
          </RouterLink>
        </section>

        <section v-for="group in groups" :key="group.ownerLabel" class="nav-group">
          <p class="group-label">{{ group.ownerLabel }}</p>
          <RouterLink
            v-for="item in group.items"
            :key="item.key"
            :to="item.path"
            class="nav-link"
            :class="{ 'is-active': activeMenu === item.path }"
          >
            <span class="nav-dot"></span>
            {{ item.title }}
          </RouterLink>
        </section>
      </nav>

      <div class="sidebar-foot">
        <span class="status-light"></span>
        <div>
          <strong>v0.3.0 · A/B/C 线可用</strong>
          <small>账号班级 · 教学作业 · 题库考试</small>
        </div>
      </div>
    </aside>

    <div class="workspace">
      <header class="topbar">
        <div>
          <p class="topbar-kicker">2026 专业实践 / 模块化单体</p>
          <h1>{{ currentTitle }}</h1>
        </div>
        <div class="topbar-actions">
          <span class="preview-chip">{{ auth.roleLabel }} · {{ auth.displayName }}</span>
          <button type="button" class="text-button" @click="logout">退出登录</button>
        </div>
      </header>

      <main class="content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-frame {
  display: grid;
  grid-template-columns: 268px minmax(0, 1fr);
  min-height: 100vh;
}

.sidebar {
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  height: 100vh;
  padding: 24px 16px 18px;
  overflow-y: auto;
  color: #e6eff6;
  background:
    radial-gradient(circle at 10% 0%, rgba(58, 155, 183, 0.34), transparent 18rem),
    linear-gradient(180deg, #153a55 0%, #102b40 74%, #0b2234 100%);
  box-shadow: 8px 0 28px rgba(16, 43, 64, 0.12);
}

.brand {
  display: flex;
  gap: 11px;
  align-items: center;
  padding: 0 8px 22px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
}

.brand-mark {
  display: grid;
  flex: 0 0 39px;
  width: 39px;
  height: 39px;
  place-items: center;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: #143852;
  background: linear-gradient(135deg, #9ee7e2, #5bbdd1);
  border-radius: 11px 3px 11px 3px;
}

.brand strong,
.brand small {
  display: block;
}

.brand strong {
  font-size: 14px;
  letter-spacing: 0.03em;
}

.brand small {
  margin-top: 2px;
  font-size: 8px;
  letter-spacing: 0.11em;
  color: #9bb9cc;
}

.nav {
  margin-top: 14px;
}

.nav-group {
  margin-top: 18px;
}

.group-label {
  margin: 0 10px 6px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: #7fa6bd;
}

.nav-link {
  display: flex;
  gap: 9px;
  align-items: center;
  padding: 8px 10px;
  margin-top: 2px;
  font-size: 13px;
  color: #c5d7e4;
  border-radius: 8px;
  transition: color 0.16s ease, background 0.16s ease;
}

.nav-link:hover {
  color: #ffffff;
  background: rgba(255, 255, 255, 0.08);
}

.nav-link.is-active {
  color: #ffffff;
  background: linear-gradient(90deg, rgba(46, 153, 181, 0.53), rgba(46, 153, 181, 0.13));
  box-shadow: inset 2px 0 0 #72d7dd;
}

.nav-dot {
  flex: 0 0 5px;
  width: 5px;
  height: 5px;
  background: #6e9bb5;
  border-radius: 50%;
}

.nav-home {
  font-weight: 700;
  color: #ffffff;
}

.is-active .nav-dot {
  background: #82e3df;
  box-shadow: 0 0 0 3px rgba(130, 227, 223, 0.14);
}

.sidebar-foot {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 13px 10px 0;
  margin-top: auto;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.status-light {
  flex: 0 0 8px;
  width: 8px;
  height: 8px;
  background: #6ad5c1;
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(106, 213, 193, 0.13);
}

.sidebar-foot strong,
.sidebar-foot small {
  display: block;
}

.sidebar-foot strong {
  font-size: 11px;
  font-weight: 600;
}

.sidebar-foot small {
  font-size: 9px;
  color: #87a9bd;
}

.workspace {
  min-width: 0;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 21px clamp(22px, 4vw, 52px) 18px;
  background: rgba(255, 255, 255, 0.78);
  border-bottom: 1px solid rgba(204, 218, 229, 0.8);
  backdrop-filter: blur(10px);
}

.topbar-kicker {
  margin: 0 0 2px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: #2e869f;
}

.topbar h1 {
  margin: 0;
  font-size: 20px;
  line-height: 1.35;
  color: var(--navy);
}

.topbar-actions {
  display: flex;
  gap: 11px;
  align-items: center;
  white-space: nowrap;
}

.preview-chip {
  padding: 5px 10px;
  font-size: 11px;
  color: #805715;
  background: #fff6e5;
  border: 1px solid #f1dfbb;
  border-radius: 999px;
}

.text-button {
  padding: 5px 8px;
  font-size: 12px;
  color: #365d77;
  cursor: pointer;
  background: transparent;
  border: 0;
  border-radius: 6px;
}

.text-button:hover {
  color: #173b57;
  background: #e6f0f7;
}

.content {
  width: 100%;
  max-width: 1220px;
  padding: 34px clamp(22px, 4vw, 52px) 58px;
  margin: 0 auto;
}

@media (max-width: 900px) {
  .app-frame {
    display: block;
  }

  .sidebar {
    position: static;
    height: auto;
    padding: 14px 16px;
  }

  .brand {
    padding-bottom: 12px;
  }

  .nav {
    display: flex;
    gap: 6px;
    margin-top: 10px;
    overflow-x: auto;
    white-space: nowrap;
  }

  .nav-group {
    display: flex;
    gap: 4px;
    margin-top: 0;
  }

  .group-label,
  .sidebar-foot {
    display: none;
  }

  .nav-link {
    margin-top: 0;
  }

  .topbar {
    padding-top: 15px;
    padding-bottom: 13px;
  }

  .content {
    padding-top: 24px;
  }
}

@media (max-width: 600px) {
  .topbar {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }
}
</style>
