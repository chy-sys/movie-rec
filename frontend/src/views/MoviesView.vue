<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">电影信息浏览</span>
        <span class="hint" style="margin: 0">MovieLens 电影库，支持关键字搜索与详情查看</span>
      </div>
    </template>

    <div class="toolbar">
      <el-input
        v-model="keyword"
        placeholder="输入片名关键字搜索"
        clearable
        style="width: 280px"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
    </div>

    <el-table v-loading="loading" :data="list" stripe @row-click="openDetail">
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column prop="title" label="片名" min-width="300" />
      <el-table-column prop="genres" label="类型" min-width="180" />
      <el-table-column prop="releaseDate" label="上映日期" width="130" />
      <el-table-column label="IMDb" width="90">
        <template #default="scope">
          <a v-if="scope.row.imdbUrl" :href="scope.row.imdbUrl" target="_blank" @click.stop>链接</a>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 16px; justify-content: flex-end"
      @current-change="load"
      @size-change="handleSearch"
    />

    <el-dialog v-model="detailVisible" title="电影详情" width="560px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="ID">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="片名">{{ detail.title }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ detail.genres || '未知' }}</el-descriptions-item>
        <el-descriptions-item label="上映日期">{{ detail.releaseDate || '未知' }}</el-descriptions-item>
        <el-descriptions-item label="IMDb">
          <a v-if="detail.imdbUrl" :href="detail.imdbUrl" target="_blank">{{ detail.imdbUrl }}</a>
          <span v-else>未知</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { fetchMovies, fetchMovieDetail } from '@/api'

const keyword = ref('')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const detailVisible = ref(false)
const detail = ref(null)

const load = async () => {
  loading.value = true
  try {
    const data = await fetchMovies({ keyword: keyword.value, page: page.value, size: size.value })
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  page.value = 1
  load()
}

const openDetail = async (row) => {
  detail.value = row
  detailVisible.value = true
  try {
    detail.value = await fetchMovieDetail(row.id)
  } catch (e) {
    // 忽略，回退为列表行数据
  }
}

onMounted(load)
</script>
