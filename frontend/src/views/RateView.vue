<template>
  <el-card class="page-card" shadow="never">
    <template #header>
      <div class="card-header">
        <span class="card-title">评分录入</span>
        <span class="hint" style="margin: 0">当前用户：{{ userStore.user?.username }}（ID: {{ userStore.user?.id }}）</span>
      </div>
    </template>

    <div class="table-title" style="margin-top: 0">选择电影并评分</div>
    <div class="toolbar">
      <el-select
        v-model="selectedMovieId"
        filterable
        remote
        clearable
        :remote-method="searchMovies"
        :loading="searching"
        placeholder="输入片名搜索电影"
        style="width: 320px"
      >
        <el-option
          v-for="m in movieOptions"
          :key="m.id"
          :label="`#${m.id} ${m.title}`"
          :value="m.id"
        />
      </el-select>
      <span class="field-label">评分</span>
      <el-rate v-model="form.rating" :colors="colors" />
      <el-button type="primary" :loading="submitting" @click="submit">提交评分</el-button>
    </div>
    <p class="hint">对选中的电影打 1~5 星并提交，系统会写入或更新你对该电影的评分，并立即刷新推荐缓存。</p>

    <div class="table-title">我的评分记录（{{ myRatings.length }}）</div>
    <el-table v-loading="ratingLoading" :data="myRatings" stripe>
      <el-table-column prop="movieId" label="电影 ID" width="110" />
      <el-table-column prop="title" label="片名" min-width="280" />
      <el-table-column label="我的评分" width="200">
        <template #default="scope">
          <el-rate v-model="scope.row.rating" disabled />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="scope">
          <el-button link type="primary" @click="edit(scope.row)">修改</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!myRatings.length && !ratingLoading" description="暂无评分记录，先在上方选择电影打分" />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchMovies, fetchUserRatings, rate } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const selectedMovieId = ref(null)
const movieOptions = ref([])
const searching = ref(false)
const submitting = ref(false)
const ratingLoading = ref(false)
const form = reactive({ rating: 0 })
const myRatings = ref([])
const colors = ['#99A9BF', '#F7BA2A', '#FF9900']

const searchMovies = async (query) => {
  if (!query) {
    movieOptions.value = []
    return
  }
  searching.value = true
  try {
    const data = await fetchMovies({ keyword: query, page: 1, size: 50 })
    movieOptions.value = data.records || []
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    searching.value = false
  }
}

const submit = async () => {
  if (!selectedMovieId.value) {
    ElMessage.warning('请先选择电影')
    return
  }
  if (!form.rating) {
    ElMessage.warning('请打分（1~5 星）')
    return
  }
  submitting.value = true
  try {
    await rate({ userId: userStore.user.id, movieId: selectedMovieId.value, rating: form.rating })
    ElMessage.success('评分已保存')
    form.rating = 0
    selectedMovieId.value = null
    movieOptions.value = []
    loadMyRatings()
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    submitting.value = false
  }
}

const edit = (row) => {
  if (!movieOptions.value.some((m) => m.id === row.movieId)) {
    movieOptions.value.push({ id: row.movieId, title: row.title })
  }
  selectedMovieId.value = row.movieId
  form.rating = row.rating
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const loadMyRatings = async () => {
  ratingLoading.value = true
  try {
    myRatings.value = await fetchUserRatings(userStore.user.id)
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    ratingLoading.value = false
  }
}

onMounted(loadMyRatings)
</script>
