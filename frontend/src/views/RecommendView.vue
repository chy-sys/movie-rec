<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">智能推荐</span>
        <span class="hint" style="margin: 0">当前用户：{{ userStore.user?.username }}（ID: {{ userStore.user?.id }}）</span>
      </div>
    </template>

    <div class="toolbar">
      <span class="field-label">推荐数量</span>
      <el-input-number v-model="form.n" :min="1" :max="50" />
      <span class="field-label">邻居数 K</span>
      <el-input-number v-model="form.k" :min="1" :max="100" />
      <span class="field-label">相似度</span>
      <el-select v-model="form.metric" style="width: 220px">
        <el-option label="余弦相似度（Cosine）" value="COSINE" />
        <el-option label="皮尔逊相关系数（Pearson）" value="PEARSON" />
        <el-option label="修正余弦（Adjusted Cosine）" value="ADJUSTED_COSINE" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="handleRecommend">生成推荐</el-button>
    </div>
    <p class="hint">相似度度量：余弦相似度直接用原始评分；皮尔逊相关系数先减去物品均值；修正余弦先减去用户均值，能缓解打分尺度差异，通常效果最好。</p>
    <p class="hint">系统基于用户看过的相似电影做加权评分预测，过滤已看电影后输出 Top-N 推荐结果。</p>

    <el-table v-if="list.length" v-loading="loading" :data="list" stripe style="margin-top: 16px">
      <el-table-column type="index" label="排名" width="70" />
      <el-table-column prop="movieId" label="电影 ID" width="100" />
      <el-table-column prop="title" label="片名" min-width="260" />
      <el-table-column prop="genres" label="类型" min-width="200" />
      <el-table-column label="预测评分" width="120">
        <template #default="scope">
          <span class="score-text">{{ scope.row.predictedRating }}</span>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-else v-loading="loading" description="设置参数后点击「生成推荐」" />
  </el-card>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { recommend } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const form = reactive({ n: 10, k: 20, metric: 'COSINE' })
const loading = ref(false)
const list = ref([])

const handleRecommend = async () => {
  loading.value = true
  try {
    const data = await recommend(userStore.user.id, form)
    list.value = data || []
    if (!list.value.length) {
      ElMessage.warning('没有可推荐的电影，请确认已导入 MovieLens 数据')
    }
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.score-text {
  color: #2b5c9e;
  font-weight: 600;
}
</style>
