import { expect, it, vi } from 'vitest'

const { get } = vi.hoisted(() => ({ get: vi.fn() }))
vi.mock('axios', () => ({ default: { create: () => ({ get }) } }))
import { checkHealth } from '../api/health'

it('rejects a successful response from the wrong service', async () => {
  get.mockResolvedValueOnce({ data: { status: 'UP', service: 'some-other-app' } })
  await expect(checkHealth()).rejects.toThrow('Unexpected response')
})

it('passes the cancellation signal and accepts the Java DTO', async () => {
  const { signal } = new AbortController()
  get.mockResolvedValueOnce({ data: { status: 'UP', service: 'preptoplaced' } })
  await checkHealth(signal)
  expect(get).toHaveBeenCalledWith('/health', { signal })
})
