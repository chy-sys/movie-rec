import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi } from '@/api'

const STORAGE_KEY = 'movie-rec-user'

export const useUserStore = defineStore('user', () => {
    const user = ref(JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null'))

    const isLoggedIn = computed(() => !!user.value)

    async function login(form) {
        const data = await loginApi(form)
        user.value = data
        localStorage.setItem(STORAGE_KEY, JSON.stringify(data))
        return data
    }

    function logout() {
        user.value = null
        localStorage.removeItem(STORAGE_KEY)
    }

    return { user, isLoggedIn, login, logout }
})
