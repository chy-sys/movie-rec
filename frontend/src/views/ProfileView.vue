<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">我的画像</span>
        <span class="hint" style="margin: 0">当前用户：{{ userStore.user?.username }}（ID: {{ userStore.user?.id }}）</span>
      </div>
    </template>

    <div v-loading="loading">
      <el-row :gutter="16">
        <el-col :xs="24" :md="8">
          <div class="stat-card">
            <div class="stat-value">{{ stats.totalCount }}</div>
            <div class="stat-label">已评分数</div>
          </div>
        </el-col>
        <el-col :xs="24" :md="8">
          <div class="stat-card">
            <div class="stat-value">{{ stats.avgRating }}</div>
            <div class="stat-label">平均评分</div>
          </div>
        </el-col>
        <el-col :xs="24" :md="8">
          <div class="stat-card">
            <div class="stat-value">{{ stats.genrePreferences?.length ?? 0 }}</div>
            <div class="stat-label">偏好类型数</div>
          </div>
        </el-col>
      </el-row>

      <template v-if="stats.genrePreferences?.length">
        <div class="table-title">偏好类型分布</div>
        <div class="chart-card">
          <div ref="genreChartRef" class="chart"></div>
        </div>

        <div class="table-title">类型偏好明细</div>
        <el-table :data="stats.genrePreferences" stripe>
          <el-table-column prop="genre" label="类型" min-width="180" />
          <el-table-column prop="count" label="评分次数" width="140" />
          <el-table-column prop="avgRating" label="平均评分" width="140" />
        </el-table>
      </template>
      <el-empty v-else-if="!loading" description="暂无评分记录，先到「评分录入」页为电影打分" />
    </div>
  </el-card>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { fetchUserRatingStats } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const stats = ref({ totalCount: 0, avgRating: 0, genrePreferences: [] })
const genreChartRef = ref(null)
let genreChart = null

const renderChart = () => {
  const prefs = stats.value.genrePreferences || []
  if (!prefs.length || !genreChartRef.value) return
  genreChart = genreChart || echarts.init(genreChartRef.value)
  genreChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['评分次数', '平均评分'], top: 0 },
    grid: { left: 48, right: 56, top: 44, bottom: 28 },
    xAxis: { type: 'category', data: prefs.map((p) => p.genre) },
    yAxis: [
      { type: 'value', name: '次数', minInterval: 1 },
      { type: 'value', name: '均分', min: 0, max: 5 }
    ],
    series: [
      { name: '评分次数', type: 'bar', barMaxWidth: 32, data: prefs.map((p) => p.count), itemStyle: { color: '#3b6ea5' } },
      { name: '平均评分', type: 'line', smooth: true, yAxisIndex: 1, data: prefs.map((p) => p.avgRating), itemStyle: { color: '#e6a23c' } }
    ]
  })
}

const load = async () => {
  loading.value = true
  try {
    stats.value = await fetchUserRatingStats(userStore.user.id)
    await nextTick()
    renderChart()
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    loading.value = false
  }
}

const handleResize = () => genreChart?.resize()

onMounted(() => {
  load()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  genreChart?.dispose()
})
</script>

<style scoped>
.stat-card {
  background: linear-gradient(135deg, #f0f5ff 0%, #e8f0fb 100%);
  border: 1px solid #e2ecf7;
  border-radius: 10px;
  padding: 20px;
  text-align: center;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #1f3a5f;
}

.stat-label {
  font-size: 13px;
  color: #7d8ba1;
  margin-top: 4px;
}

.chart-card {
  background: #fafcff;
  border: 1px solid #e8eef7;
  border-radius: 8px;
  padding: 12px 12px 4px;
}

.chart {
  width: 100%;
  height: 300px;
}
</style>
