<template>
  <div class="layout">
    <header class="layout-header">
      <div class="brand">
        <div class="brand-title">电影评分预测与个性化推荐系统</div>
        <div class="brand-sub">MovieLens 100K · 协同过滤（ItemCF）· SpringBoot + Vue3</div>
      </div>
      <el-menu
        :default-active="route.path"
        mode="horizontal"
        router
        class="nav-menu"
        :ellipsis="false"
      >
        <el-menu-item index="/recommend">智能推荐</el-menu-item>
        <el-menu-item index="/predict">评分预测</el-menu-item>
        <el-menu-item index="/movies">电影浏览</el-menu-item>
        <el-menu-item index="/rate">评分录入</el-menu-item>
        <el-menu-item index="/profile">我的画像</el-menu-item>
        <el-menu-item index="/experiment">实验对比</el-menu-item>
      </el-menu>
      <div class="user-box">
        <span class="user-name">{{ userStore.user?.username }}（ID: {{ userStore.user?.id }}）</span>
        <el-button link @click="handleLogout">退出登录</el-button>
      </div>
    </header>

    <main class="layout-main">
      <router-view />
    </main>

    <footer class="layout-footer">基于 SpringBoot 的电影评分预测与个性化推荐系统 · 算法层纯 Java 实现</footer>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.layout-header {
  background: linear-gradient(120deg, #1f3a5f 0%, #3b6ea5 60%, #6a9bd1 100%);
  color: #fff;
  padding: 16px 32px;
  display: flex;
  align-items: center;
  gap: 36px;
  flex-wrap: wrap;
}

.brand-title {
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-sub {
  font-size: 12px;
  opacity: 0.8;
  margin-top: 3px;
}

.nav-menu {
  background: transparent;
  border-bottom: none;
  flex: 1;
}

.nav-menu :deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.82);
  border-bottom-color: transparent;
}

.nav-menu :deep(.el-menu-item:hover),
.nav-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: rgba(255, 255, 255, 0.08);
  border-bottom-color: #fff;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
}

.user-box :deep(.el-button) {
  color: #fff;
}

.user-box :deep(.el-button:hover) {
  color: #e6efff;
}

.layout-main {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 24px auto 12px;
  padding: 0 20px;
}

.layout-footer {
  text-align: center;
  color: #9aa7ba;
  font-size: 12px;
  padding: 18px 0 28px;
}
</style>
