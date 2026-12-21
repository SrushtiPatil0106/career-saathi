import axios from 'axios'

const api = axios.create({ baseURL: '/api/v1', timeout: 5000 })

export async function checkHealth(signal) {
  const { data } = await api.get('/health', { signal })
  // A proxy can accidentally reply with the HTML entry point and HTTP 200.
  if (data?.status !== 'UP' || data?.service !== 'preptoplaced') {
    throw new Error('Unexpected response from the PrepToPlaced API')
  }
}
