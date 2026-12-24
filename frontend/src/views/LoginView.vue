<template>
  <div class="login-page">
    <el-card class="login-card" shadow="always">
      <div class="login-title">电影评分预测与个性化推荐系统</div>
      <div class="login-sub">基于 SpringBoot + 协同过滤（ItemCF）的电影推荐 · Vue3 前后端分离</div>

      <el-form :model="form" label-width="0" @submit.prevent>
        <el-form-item>
          <el-input
            v-model="form.userId"
            placeholder="用户 ID（1 ~ 943）"
            size="large"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="密码（默认 123456）"
            size="large"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>

      <p class="login-hint">演示账号：MovieLens 用户 ID 1~943，默认密码 123456（需先导入 MovieLens 100K 数据）</p>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  userId: '1',
  password: '123456'
})
const loading = ref(false)

const handleLogin = async () => {
  const userId = Number(form.userId)
  if (!Number.isInteger(userId) || userId < 1) {
    ElMessage.warning('请输入正确的用户 ID')
    return
  }
  loading.value = true
  try {
    await userStore.login({ userId, password: form.password })
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/recommend')
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: linear-gradient(135deg, #1f3a5f 0%, #3b6ea5 55%, #7aa7d8 100%);
}

.login-card {
  width: 100%;
  max-width: 440px;
  border-radius: 14px;
  border: none;
  padding: 12px 10px 6px;
  box-shadow: 0 18px 50px rgba(15, 32, 54, 0.35);
}

.login-title {
  text-align: center;
  font-size: 21px;
  font-weight: 600;
  color: #1f3a5f;
}

.login-sub {
  text-align: center;
  font-size: 13px;
  color: #7d8ba1;
  margin: 8px 0 26px;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
}

.login-hint {
  margin: 18px 0 6px;
  font-size: 12px;
  color: #95a2b5;
  line-height: 1.7;
  text-align: center;
}
</style>
