import request from './request'

export const login = (data) => request.post('/auth/login', data)

export const fetchUsers = () => request.get('/auth/users')

export const fetchMovies = (params) => request.get('/movies', { params })

export const fetchMovieDetail = (id) => request.get(`/movies/${id}`)

export const rate = (data) => request.post('/ratings', data)

export const fetchUserRatings = (userId) => request.get(`/ratings/user/${userId}`)

export const fetchUserRatingStats = (userId) => request.get(`/ratings/user/${userId}/stats`)

export const recommend = (userId, params) => request.get(`/recommend/${userId}`, { params })

export const predict = (params) => request.get('/predict', { params })

export const runAllExperiments = () => request.post('/experiment/all')
