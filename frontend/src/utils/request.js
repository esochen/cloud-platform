import axios from 'axios'

export const API_BASE_URL = `${import.meta.env.BASE_URL}api`

const request = axios.create({
    baseURL: API_BASE_URL,
    timeout: 10000
})

request.interceptors.request.use(
    config => config,
    error => Promise.reject(error)
)

request.interceptors.response.use(
    response => response.data,
    error => {
        console.error('API Error:', error)
        return Promise.reject(error)
    }
)

export default request
