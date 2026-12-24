import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
    baseURL: '/api',
    timeout: 120000
})

request.interceptors.response.use(
    (response) => {
        const res = response.data
        if (res && typeof res === 'object' && 'code' in res) {
            if (res.code === 200) {
                return res.data
            }
            ElMessage.error(res.message || '请求失败')
            return Promise.reject(new Error(res.message || '请求失败'))
        }
        return res
    },
    (error) => {
        ElMessage.error(error.message || '网络错误，请确认后端服务已启动')
        return Promise.reject(error)
    }
)

export default request
