import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
    {
        path: '/login',
        name: 'login',
        component: () => import('@/views/LoginView.vue'),
        meta: { public: true }
    },
    {
        path: '/',
        component: () => import('@/layouts/MainLayout.vue'),
        redirect: '/recommend',
        children: [
            {
                path: 'recommend',
                name: 'recommend',
                component: () => import('@/views/RecommendView.vue'),
                meta: { title: '智能推荐' }
            },
            {
                path: 'predict',
                name: 'predict',
                component: () => import('@/views/PredictView.vue'),
                meta: { title: '评分预测' }
            },
            {
                path: 'movies',
                name: 'movies',
                component: () => import('@/views/MoviesView.vue'),
                meta: { title: '电影浏览' }
            },
            {
                path: 'rate',
                name: 'rate',
                component: () => import('@/views/RateView.vue'),
                meta: { title: '评分录入' }
            },
            {
                path: 'profile',
                name: 'profile',
                component: () => import('@/views/ProfileView.vue'),
                meta: { title: '我的画像' }
            },
            {
                path: 'experiment',
                name: 'experiment',
                component: () => import('@/views/ExperimentView.vue'),
                meta: { title: '实验对比' }
            }
        ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/recommend' }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

router.beforeEach((to) => {
    const userStore = useUserStore()
    if (!to.meta.public && !userStore.isLoggedIn) {
        return { path: '/login', query: { redirect: to.fullPath } }
    }
    if (to.path === '/login' && userStore.isLoggedIn) {
        return { path: '/recommend' }
    }
    return true
})

export default router
