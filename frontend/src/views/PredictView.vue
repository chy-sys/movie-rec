<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">评分预测</span>
        <span class="hint" style="margin: 0">当前用户：{{ userStore.user?.username }}（ID: {{ userStore.user?.id }}）</span>
      </div>
    </template>

    <div class="toolbar">
      <span class="field-label">电影 ID</span>
      <el-input-number v-model="form.movieId" :min="1" :step="1" />
      <span class="field-label">邻居数 K</span>
      <el-input-number v-model="form.k" :min="1" :max="100" />
      <span class="field-label">相似度</span>
      <el-select v-model="form.metric" style="width: 220px">
        <el-option label="余弦相似度（Cosine）" value="COSINE" />
        <el-option label="皮尔逊相关系数（Pearson）" value="PEARSON" />
        <el-option label="修正余弦（Adjusted Cosine）" value="ADJUSTED_COSINE" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="handlePredict">预测评分</el-button>
    </div>
    <p class="hint">相似度度量：余弦相似度直接用原始评分；皮尔逊相关系数先减去物品均值，衡量评分的线性相关程度；修正余弦先减去每个用户的平均评分，能缓解不同用户打分尺度差异，通常效果最好。</p>
    <p class="hint">预测公式为目标电影与用户已看电影中 Top-K 相似邻居的加权平均；没有可用邻居时按用户均分、物品均分、全局均分逐级兜底。</p>

    <template v-if="result">
      <el-descriptions :column="2" border style="margin-top: 20px">
        <el-descriptions-item label="电影">{{ result.movieTitle }}（ID: {{ result.movieId }}）</el-descriptions-item>
        <el-descriptions-item label="预测评分">
          <span class="score-text">{{ result.predictedRating }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="用户真实评分">
          {{ result.actualRating == null ? '未评分（测试集外）' : result.actualRating }}
        </el-descriptions-item>
        <el-descriptions-item label="是否兜底">
          {{ result.fallback ? '是（无可用相似邻居）' : '否（基于相似邻居加权）' }}
        </el-descriptions-item>
      </el-descriptions>

      <div class="table-title">相似邻居贡献明细（Top {{ result.neighbors.length }}）</div>
      <el-table v-if="result.neighbors.length" :data="result.neighbors" stripe>
        <el-table-column prop="movieId" label="邻居电影 ID" width="130" />
        <el-table-column prop="title" label="邻居电影" min-width="260" />
        <el-table-column prop="similarity" label="相似度" width="130" />
        <el-table-column prop="rating" label="用户对邻居的评分" width="180" />
      </el-table>
      <el-empty v-else description="没有可用的相似邻居，本次结果来自兜底策略" :image-size="80" />
    </template>
  </el-card>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { predict } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const form = reactive({ movieId: 1, k: 20, metric: 'COSINE' })
const loading = ref(false)
const result = ref(null)

const handlePredict = async () => {
  loading.value = true
  try {
    result.value = await predict({
      userId: userStore.user.id,
      movieId: form.movieId,
      k: form.k,
      metric: form.metric
    })
  } catch (e) {
    result.value = null
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.score-text {
  color: #2b5c9e;
  font-size: 20px;
  font-weight: 700;
}
</style>
