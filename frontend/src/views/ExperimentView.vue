<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">实验对比</span>
        <span class="hint" style="margin: 0">80% 训练 / 20% 测试，seed=42；测试评分 ≥4 视为用户喜欢</span>
      </div>
    </template>

    <div class="toolbar">
      <el-button type="primary" :loading="loading" @click="handleRunAll">一键运行三组对照实验</el-button>
      <span class="hint" style="margin: 0">首次运行需构建相似度矩阵，请稍候几秒</span>
    </div>
    <p class="hint">指标说明：RMSE（均方根误差）、MAE（平均绝对误差）越小越好；Precision@10（精确率）、Recall@10（召回率）越大越好；覆盖率为推荐电影覆盖训练集的比例。</p>

    <template v-if="loaded">
      <div class="table-title">实验一：算法对比（余弦相似度，K=20）</div>
      <el-table :data="data.algorithmCompare" stripe>
        <el-table-column label="算法" width="200">
          <template #default="scope">{{ algorithmLabel(scope.row.algorithm) }}</template>
        </el-table-column>
        <el-table-column prop="rmse" label="RMSE（均方根误差）" width="160" />
        <el-table-column prop="mae" label="MAE（平均绝对误差）" width="160" />
        <el-table-column prop="precisionAtK" label="Precision@10（精确率）" width="160" />
        <el-table-column prop="recallAtK" label="Recall@10（召回率）" width="150" />
        <el-table-column label="覆盖率" width="110">
          <template #default="scope">{{ (scope.row.coverage * 100).toFixed(1) }}%</template>
        </el-table-column>
        <el-table-column prop="runtimeMs" label="耗时(ms)" width="110" />
      </el-table>

      <div class="table-title">实验二：ItemCF 相似度度量对比（K=20）</div>
      <el-table :data="data.metricCompare" stripe>
        <el-table-column label="相似度" width="200">
          <template #default="scope">{{ metricLabel(scope.row.metric) }}</template>
        </el-table-column>
        <el-table-column prop="rmse" label="RMSE（均方根误差）" width="160" />
        <el-table-column prop="mae" label="MAE（平均绝对误差）" width="160" />
        <el-table-column prop="precisionAtK" label="Precision@10（精确率）" width="160" />
        <el-table-column prop="recallAtK" label="Recall@10（召回率）" width="150" />
        <el-table-column label="覆盖率" width="110">
          <template #default="scope">{{ (scope.row.coverage * 100).toFixed(1) }}%</template>
        </el-table-column>
        <el-table-column prop="runtimeMs" label="耗时(ms)" width="110" />
      </el-table>

      <div class="table-title">实验三：ItemCF 邻居数 K 对比（余弦相似度）</div>
      <el-table :data="data.kCompare" stripe>
        <el-table-column prop="k" label="K" width="100" />
        <el-table-column prop="rmse" label="RMSE（均方根误差）" width="160" />
        <el-table-column prop="mae" label="MAE（平均绝对误差）" width="160" />
        <el-table-column prop="precisionAtK" label="Precision@10（精确率）" width="160" />
        <el-table-column prop="recallAtK" label="Recall@10（召回率）" width="150" />
        <el-table-column label="覆盖率" width="110">
          <template #default="scope">{{ (scope.row.coverage * 100).toFixed(1) }}%</template>
        </el-table-column>
        <el-table-column prop="runtimeMs" label="耗时(ms)" width="110" />
      </el-table>

      <div class="table-title">指标对比图</div>
      <el-row :gutter="16">
        <el-col :xs="24" :md="12">
          <div class="chart-card">
            <div class="chart-title">算法对比（RMSE / MAE）</div>
            <div ref="algChartRef" class="chart"></div>
          </div>
        </el-col>
        <el-col :xs="24" :md="12">
          <div class="chart-card">
            <div class="chart-title">相似度度量对比（RMSE / MAE）</div>
            <div ref="metricChartRef" class="chart"></div>
          </div>
        </el-col>
      </el-row>
      <div class="chart-card" style="margin-top: 16px">
        <div class="chart-title">邻居数 K 对比（RMSE / MAE / Precision@10）</div>
        <div ref="kChartRef" class="chart chart-wide"></div>
      </div>
    </template>

    <el-empty v-else description="点击按钮生成报告所需的三组实验表格与指标对比图" />
  </el-card>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { runAllExperiments } from '@/api'

const loading = ref(false)
const loaded = ref(false)
const data = reactive({
  algorithmCompare: [],
  metricCompare: [],
  kCompare: []
})

const algChartRef = ref(null)
const metricChartRef = ref(null)
const kChartRef = ref(null)
let algChart = null
let metricChart = null
let kChart = null

const algorithmLabel = (value) => ({
  BASELINE: '全局均分基线',
  USER_CF: '基于用户的协同过滤（UserCF）',
  ITEM_CF: '基于物品的协同过滤（ItemCF）'
}[value] || value)

const metricLabel = (value) => ({
  COSINE: '余弦相似度（Cosine）',
  PEARSON: '皮尔逊相关系数（Pearson）',
  ADJUSTED_COSINE: '修正余弦（Adjusted Cosine）'
}[value] || value)

const ensureChart = (el, instance) => {
  if (!el) return null
  return instance || echarts.init(el)
}

const barOption = (categories, rows) => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['RMSE', 'MAE'], top: 0 },
  grid: { left: 48, right: 20, top: 44, bottom: 28 },
  xAxis: { type: 'category', data: categories },
  yAxis: { type: 'value', name: '误差' },
  series: [
    { name: 'RMSE', type: 'bar', barMaxWidth: 28, data: rows.map((r) => r.rmse), itemStyle: { color: '#3b6ea5' } },
    { name: 'MAE', type: 'bar', barMaxWidth: 28, data: rows.map((r) => r.mae), itemStyle: { color: '#8fb8e0' } }
  ]
})

const renderCharts = () => {
  if (!loaded.value) return
  algChart = ensureChart(algChartRef.value, algChart)
  metricChart = ensureChart(metricChartRef.value, metricChart)
  kChart = ensureChart(kChartRef.value, kChart)

  if (algChart) {
    algChart.setOption(barOption(
      data.algorithmCompare.map((r) => algorithmLabel(r.algorithm)),
      data.algorithmCompare
    ))
  }
  if (metricChart) {
    metricChart.setOption(barOption(
      data.metricCompare.map((r) => metricLabel(r.metric)),
      data.metricCompare
    ))
  }
  if (kChart) {
    kChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['RMSE', 'MAE', 'Precision@10'], top: 0 },
      grid: { left: 48, right: 56, top: 44, bottom: 28 },
      xAxis: { type: 'category', name: 'K', data: data.kCompare.map((r) => String(r.k)) },
      yAxis: [
        { type: 'value', name: '误差', min: 0 },
        { type: 'value', name: 'Precision@10', min: 0 }
      ],
      series: [
        { name: 'RMSE', type: 'line', smooth: true, data: data.kCompare.map((r) => r.rmse), itemStyle: { color: '#3b6ea5' } },
        { name: 'MAE', type: 'line', smooth: true, data: data.kCompare.map((r) => r.mae), itemStyle: { color: '#8fb8e0' } },
        { name: 'Precision@10', type: 'line', smooth: true, yAxisIndex: 1, data: data.kCompare.map((r) => r.precisionAtK), itemStyle: { color: '#e6a23c' } }
      ]
    })
  }
}

const handleRunAll = async () => {
  loading.value = true
  try {
    const result = await runAllExperiments()
    data.algorithmCompare = result.algorithmCompare || []
    data.metricCompare = result.metricCompare || []
    data.kCompare = result.kCompare || []
    loaded.value = true
    ElMessage.success('三组对照实验运行完成')
    await nextTick()
    renderCharts()
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    loading.value = false
  }
}

const handleResize = () => {
  algChart?.resize()
  metricChart?.resize()
  kChart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  algChart?.dispose()
  metricChart?.dispose()
  kChart?.dispose()
})
</script>

<style scoped>
.chart-card {
  background: #fafcff;
  border: 1px solid #e8eef7;
  border-radius: 8px;
  padding: 12px 12px 4px;
}

.chart-title {
  font-size: 13px;
  color: #5a6b82;
  margin-bottom: 4px;
}

.chart {
  width: 100%;
  height: 280px;
}

.chart-wide {
  height: 300px;
}
</style>
